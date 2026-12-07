package ro.lumenvideostudio.domain.repository

import kotlinx.coroutines.flow.Flow
import ro.lumenvideostudio.domain.model.VideoClip
import ro.lumenvideostudio.domain.model.VideoProject

interface ProjectRepository {
    fun observeProjects(): Flow<List<VideoProject>>

    fun observeProject(id: String): Flow<VideoProject?>

    suspend fun createProject(name: String): String

    suspend fun renameProject(id: String, name: String)

    suspend fun deleteProject(id: String)

    suspend fun addClip(
        projectId: String,
        sourceUri: String,
        displayName: String,
        durationMs: Long
    )

    suspend fun updateClip(clip: VideoClip)

    suspend fun moveClip(projectId: String, clipId: String, offset: Int)

    suspend fun deleteClip(id: String)
}
