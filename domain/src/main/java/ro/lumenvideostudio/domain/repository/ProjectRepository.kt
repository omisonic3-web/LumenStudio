package ro.lumenvideostudio.domain.repository

import kotlinx.coroutines.flow.Flow
import ro.lumenvideostudio.domain.model.VideoClip
import ro.lumenvideostudio.domain.model.ClipMediaType
import ro.lumenvideostudio.domain.model.VideoProject
import ro.lumenvideostudio.domain.model.MediaAsset
import ro.lumenvideostudio.domain.model.AudioTrack
import ro.lumenvideostudio.domain.model.ColorFilter
import ro.lumenvideostudio.domain.model.ExportProfile
import ro.lumenvideostudio.domain.model.TransitionType

interface ProjectRepository {
    fun observeProjects(): Flow<List<VideoProject>>

    fun observeProject(id: String): Flow<VideoProject?>

    suspend fun createProject(name: String): String

    suspend fun renameProject(id: String, name: String)

    suspend fun deleteProject(id: String)

    suspend fun addMediaAsset(asset: MediaAsset)

    suspend fun deleteMediaAsset(id: String)

    suspend fun addClip(
        projectId: String,
        sourceUri: String,
        displayName: String,
        durationMs: Long,
        mediaType: ClipMediaType = ClipMediaType.VIDEO
    )

    suspend fun updateClip(clip: VideoClip)

    suspend fun moveClip(projectId: String, clipId: String, offset: Int)

    suspend fun deleteClip(id: String)

    suspend fun updateClipEffects(
        clipId: String,
        transitionType: TransitionType,
        transitionDurationMs: Long,
        colorFilter: ColorFilter,
        brightnessStart: Float,
        brightnessEnd: Float,
        volumePercent: Int
    )

    suspend fun addOverlay(
        projectId: String,
        text: String,
        startMs: Long,
        endMs: Long,
        positionX: Float,
        positionY: Float
    )

    suspend fun deleteOverlay(id: String)

    suspend fun addAudioTrack(
        projectId: String,
        sourceUri: String,
        displayName: String,
        durationMs: Long,
        volumePercent: Int,
        fadeInMs: Long,
        fadeOutMs: Long
    )

    suspend fun updateAudioTrack(track: AudioTrack)

    suspend fun deleteAudioTrack(id: String)

    suspend fun updateExportProfile(projectId: String, profile: ExportProfile)
}
