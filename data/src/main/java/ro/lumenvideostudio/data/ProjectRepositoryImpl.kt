package ro.lumenvideostudio.data

import androidx.room.withTransaction
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ro.lumenvideostudio.core.database.ClipEntity
import ro.lumenvideostudio.core.database.LumenDatabase
import ro.lumenvideostudio.core.database.MediaAssetEntity
import ro.lumenvideostudio.core.database.ProjectEntity
import ro.lumenvideostudio.core.database.ProjectWithClips
import ro.lumenvideostudio.core.database.TextOverlayEntity
import ro.lumenvideostudio.core.database.AudioTrackEntity
import ro.lumenvideostudio.domain.model.AudioTrack
import ro.lumenvideostudio.domain.model.MediaAsset
import ro.lumenvideostudio.domain.model.MediaAssetType
import ro.lumenvideostudio.domain.model.ColorFilter
import ro.lumenvideostudio.domain.model.ClipMediaType
import ro.lumenvideostudio.domain.model.ExportProfile
import ro.lumenvideostudio.domain.model.TextOverlayElement
import ro.lumenvideostudio.domain.model.TransitionType
import ro.lumenvideostudio.domain.model.VideoClip
import ro.lumenvideostudio.domain.model.VideoProject
import ro.lumenvideostudio.domain.repository.ProjectRepository

class ProjectRepositoryImpl @Inject constructor(
    private val database: LumenDatabase
) : ProjectRepository {
    private val dao = database.projectDao()

    override fun observeProjects(): Flow<List<VideoProject>> =
        dao.observeProjects().map { projects -> projects.map { it.toDomain() } }

    override fun observeProject(id: String): Flow<VideoProject?> =
        dao.observeProject(id).map { project -> project?.toDomain() }

    override suspend fun createProject(name: String): String {
        val normalizedName = name.trim()
        require(normalizedName.isNotEmpty()) { "Project name cannot be empty." }
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        dao.insertProject(
            ProjectEntity(
                id = id,
                name = normalizedName,
                createdAtMs = now,
                updatedAtMs = now
            )
        )
        return id
    }

    override suspend fun renameProject(id: String, name: String) {
        val normalizedName = name.trim()
        require(normalizedName.isNotEmpty()) { "Project name cannot be empty." }
        val project = requireNotNull(dao.getProject(id)) { "Project no longer exists." }.project
        dao.updateProject(project.copy(name = normalizedName, updatedAtMs = System.currentTimeMillis()))
    }

    override suspend fun deleteProject(id: String) {
        dao.deleteProject(id)
    }

    override suspend fun addMediaAsset(asset: MediaAsset) {
        require(asset.sourceUri.isNotBlank()) { "A media source is required." }
        require(asset.displayName.isNotBlank()) { "A media name is required." }
        require(asset.mimeType.isNotBlank()) { "A media MIME type is required." }
        require(asset.sizeBytes >= 0L) { "Media size cannot be negative." }
        database.withTransaction {
            val project = requireNotNull(dao.getProject(asset.projectId)) { "Project no longer exists." }
            dao.insertMediaAsset(
                MediaAssetEntity(
                    id = asset.id,
                    projectId = asset.projectId,
                    sourceUri = asset.sourceUri,
                    displayName = asset.displayName,
                    mimeType = asset.mimeType,
                    mediaType = asset.mediaType.name,
                    sizeBytes = asset.sizeBytes,
                    durationMs = asset.durationMs,
                    width = asset.width,
                    height = asset.height,
                    importedAtMs = asset.importedAtMs
                )
            )
            dao.updateProject(project.project.copy(updatedAtMs = System.currentTimeMillis()))
        }
    }

    override suspend fun deleteMediaAsset(id: String) {
        dao.deleteMediaAsset(id)
    }

    override suspend fun addClip(
        projectId: String,
        sourceUri: String,
        displayName: String,
        durationMs: Long,
        mediaType: ClipMediaType
    ) {
        require(sourceUri.isNotBlank()) { "A source media file is required." }
        require(displayName.isNotBlank()) { "A media clip name is required." }
        require(durationMs > 0L) { "The selected media clip has no playable duration." }
        database.withTransaction {
            val project = requireNotNull(dao.getProject(projectId)) { "Project no longer exists." }
            dao.insertClip(
                ClipEntity(
                    id = UUID.randomUUID().toString(),
                    projectId = projectId,
                    sourceUri = sourceUri,
                    displayName = displayName,
                    durationMs = durationMs,
                    trimStartMs = 0L,
                    trimEndMs = durationMs,
                    order = project.clips.size,
                    mediaType = mediaType.name
                )
            )
            dao.updateProject(project.project.copy(updatedAtMs = System.currentTimeMillis()))
        }
    }

    override suspend fun updateClip(clip: VideoClip) {
        clip.withTrim(clip.trimStartMs, clip.trimEndMs)
        database.withTransaction {
            val current = requireNotNull(dao.getClip(clip.id)) { "Clip no longer exists." }
            require(current.projectId == clip.projectId) { "Clip belongs to a different project." }
            dao.updateClip(clip.toEntity())
            val project = requireNotNull(dao.getProject(clip.projectId)) { "Project no longer exists." }
            dao.updateProject(project.project.copy(updatedAtMs = System.currentTimeMillis()))
        }
    }

    override suspend fun moveClip(projectId: String, clipId: String, offset: Int) {
        database.withTransaction {
            val project = requireNotNull(dao.getProject(projectId)) { "Project no longer exists." }
            val reordered = project.toDomain().moveClip(clipId, offset)
            dao.updateClips(reordered.clips.map { it.toEntity() })
            dao.updateProject(project.project.copy(updatedAtMs = System.currentTimeMillis()))
        }
    }

    override suspend fun deleteClip(id: String) {
        database.withTransaction {
            val clip = dao.getClip(id) ?: return@withTransaction
            dao.deleteClipById(id)
            val project = dao.getProject(clip.projectId) ?: return@withTransaction
            dao.updateClips(
                project.clips.sortedBy(ClipEntity::order)
                    .mapIndexed { index, remaining -> remaining.copy(order = index) }
            )
            dao.updateProject(project.project.copy(updatedAtMs = System.currentTimeMillis()))
        }
    }

    override suspend fun updateClipEffects(
        clipId: String,
        transitionType: TransitionType,
        transitionDurationMs: Long,
        colorFilter: ColorFilter,
        brightnessStart: Float,
        brightnessEnd: Float,
        volumePercent: Int
    ) {
        val current = requireNotNull(dao.getClip(clipId)) { "Clip no longer exists." }
        require(transitionDurationMs >= 0L) { "Transition duration cannot be negative." }
        require(volumePercent in 0..100) { "Volume must be between 0 and 100 percent." }
        dao.updateClip(
            current.copy(
                transitionType = transitionType.name,
                transitionDurationMs = transitionDurationMs,
                colorFilter = colorFilter.name,
                brightnessStart = brightnessStart.coerceIn(-1f, 1f),
                brightnessEnd = brightnessEnd.coerceIn(-1f, 1f),
                volumePercent = volumePercent
            )
        )
        val project = requireNotNull(dao.getProject(current.projectId)) { "Project no longer exists." }
        dao.updateProject(project.project.copy(updatedAtMs = System.currentTimeMillis()))
    }

    override suspend fun addOverlay(
        projectId: String,
        text: String,
        startMs: Long,
        endMs: Long,
        positionX: Float,
        positionY: Float
    ) {
        require(text.isNotBlank()) { "Overlay text cannot be empty." }
        require(startMs >= 0L && startMs < endMs) { "Overlay timing is invalid." }
        require(positionX in 0f..1f && positionY in 0f..1f) { "Overlay position is invalid." }
        dao.insertOverlay(
            TextOverlayEntity(
                id = UUID.randomUUID().toString(),
                projectId = projectId,
                text = text.trim(),
                startMs = startMs,
                endMs = endMs,
                positionX = positionX,
                positionY = positionY
            )
        )
    }

    override suspend fun deleteOverlay(id: String) {
        dao.deleteOverlay(id)
    }

    override suspend fun addAudioTrack(
        projectId: String,
        sourceUri: String,
        displayName: String,
        durationMs: Long,
        volumePercent: Int,
        fadeInMs: Long,
        fadeOutMs: Long
    ) {
        require(sourceUri.isNotBlank()) { "A source audio file is required." }
        require(durationMs > 0L) { "The selected audio has no duration." }
        require(volumePercent in 0..100) { "Volume must be between 0 and 100 percent." }
        dao.insertAudioTrack(
            AudioTrackEntity(
                id = UUID.randomUUID().toString(),
                projectId = projectId,
                sourceUri = sourceUri,
                displayName = displayName,
                durationMs = durationMs,
                volumePercent = volumePercent,
                fadeInMs = fadeInMs.coerceAtLeast(0L),
                fadeOutMs = fadeOutMs.coerceAtLeast(0L)
            )
        )
    }

    override suspend fun updateAudioTrack(track: AudioTrack) {
        require(track.volumePercent in 0..100) { "Volume must be between 0 and 100 percent." }
        require(track.fadeInMs >= 0L && track.fadeOutMs >= 0L) {
            "Audio fade durations cannot be negative."
        }
        database.withTransaction {
            dao.updateAudioTrack(
                AudioTrackEntity(
                    id = track.id,
                    projectId = track.projectId,
                    sourceUri = track.sourceUri,
                    displayName = track.displayName,
                    durationMs = track.durationMs,
                    volumePercent = track.volumePercent,
                    fadeInMs = track.fadeInMs,
                    fadeOutMs = track.fadeOutMs
                )
            )
            val project = requireNotNull(dao.getProject(track.projectId)) { "Project no longer exists." }
            dao.updateProject(project.project.copy(updatedAtMs = System.currentTimeMillis()))
        }
    }

    override suspend fun deleteAudioTrack(id: String) {
        dao.deleteAudioTrack(id)
    }

    override suspend fun updateExportProfile(projectId: String, profile: ExportProfile) {
        val project = requireNotNull(dao.getProject(projectId)) { "Project no longer exists." }
        dao.updateProject(project.project.copy(exportProfile = profile.name, updatedAtMs = System.currentTimeMillis()))
    }
}

private fun ProjectWithClips.toDomain() = VideoProject(
    id = project.id,
    name = project.name,
    createdAtMs = project.createdAtMs,
    updatedAtMs = project.updatedAtMs,
    clips = clips.sortedBy(ClipEntity::order).map(ClipEntity::toDomain),
    overlays = overlays.map(TextOverlayEntity::toDomain),
    audioTracks = audioTracks.map(AudioTrackEntity::toDomain),
    exportProfile = runCatching { ExportProfile.valueOf(project.exportProfile) }.getOrDefault(ExportProfile.BALANCED_1080P),
    mediaAssets = mediaAssets.sortedByDescending(MediaAssetEntity::importedAtMs).map(MediaAssetEntity::toDomain)
)

private fun ClipEntity.toDomain() = VideoClip(
    id = id,
    projectId = projectId,
    sourceUri = sourceUri,
    displayName = displayName,
    durationMs = durationMs,
    trimStartMs = trimStartMs,
    trimEndMs = trimEndMs,
    order = order,
    transitionType = runCatching { TransitionType.valueOf(transitionType) }.getOrDefault(TransitionType.NONE),
    transitionDurationMs = transitionDurationMs,
    colorFilter = runCatching { ColorFilter.valueOf(colorFilter) }.getOrDefault(ColorFilter.NORMAL),
    brightnessStart = brightnessStart,
    brightnessEnd = brightnessEnd,
    volumePercent = volumePercent,
    mediaType = runCatching { ClipMediaType.valueOf(mediaType) }.getOrDefault(ClipMediaType.VIDEO)
)

private fun VideoClip.toEntity() = ClipEntity(
    id = id,
    projectId = projectId,
    sourceUri = sourceUri,
    displayName = displayName,
    durationMs = durationMs,
    trimStartMs = trimStartMs,
    trimEndMs = trimEndMs,
    order = order,
    transitionType = transitionType.name,
    transitionDurationMs = transitionDurationMs,
    colorFilter = colorFilter.name,
    brightnessStart = brightnessStart,
    brightnessEnd = brightnessEnd,
    volumePercent = volumePercent,
    mediaType = mediaType.name
)

private fun TextOverlayEntity.toDomain() = TextOverlayElement(
    id = id,
    projectId = projectId,
    text = text,
    startMs = startMs,
    endMs = endMs,
    positionX = positionX,
    positionY = positionY
)

private fun AudioTrackEntity.toDomain() = AudioTrack(
    id = id,
    projectId = projectId,
    sourceUri = sourceUri,
    displayName = displayName,
    durationMs = durationMs,
    volumePercent = volumePercent,
    fadeInMs = fadeInMs,
    fadeOutMs = fadeOutMs
)

private fun MediaAssetEntity.toDomain() = MediaAsset(
    id = id,
    projectId = projectId,
    sourceUri = sourceUri,
    displayName = displayName,
    mimeType = mimeType,
    mediaType = runCatching { MediaAssetType.valueOf(mediaType) }.getOrDefault(MediaAssetType.IMAGE),
    sizeBytes = sizeBytes,
    durationMs = durationMs,
    width = width,
    height = height,
    importedAtMs = importedAtMs
)
