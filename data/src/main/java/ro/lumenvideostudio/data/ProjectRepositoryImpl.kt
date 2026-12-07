package ro.lumenvideostudio.data

import androidx.room.withTransaction
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ro.lumenvideostudio.core.database.ClipEntity
import ro.lumenvideostudio.core.database.LumenDatabase
import ro.lumenvideostudio.core.database.ProjectEntity
import ro.lumenvideostudio.core.database.ProjectWithClips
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

    override suspend fun addClip(
        projectId: String,
        sourceUri: String,
        displayName: String,
        durationMs: Long
    ) {
        require(sourceUri.isNotBlank()) { "A source video is required." }
        require(displayName.isNotBlank()) { "A video name is required." }
        require(durationMs > 0L) { "The selected video has no playable duration." }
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
                    order = project.clips.size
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
}

private fun ProjectWithClips.toDomain() = VideoProject(
    id = project.id,
    name = project.name,
    createdAtMs = project.createdAtMs,
    updatedAtMs = project.updatedAtMs,
    clips = clips.sortedBy(ClipEntity::order).map(ClipEntity::toDomain)
)

private fun ClipEntity.toDomain() = VideoClip(
    id = id,
    projectId = projectId,
    sourceUri = sourceUri,
    displayName = displayName,
    durationMs = durationMs,
    trimStartMs = trimStartMs,
    trimEndMs = trimEndMs,
    order = order
)

private fun VideoClip.toEntity() = ClipEntity(
    id = id,
    projectId = projectId,
    sourceUri = sourceUri,
    displayName = displayName,
    durationMs = durationMs,
    trimStartMs = trimStartMs,
    trimEndMs = trimEndMs,
    order = order
)
