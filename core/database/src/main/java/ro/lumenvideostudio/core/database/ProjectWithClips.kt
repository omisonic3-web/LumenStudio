package ro.lumenvideostudio.core.database

import androidx.room.Embedded
import androidx.room.Relation

data class ProjectWithClips(
    @Embedded val project: ProjectEntity,
    @Relation(parentColumn = "id", entityColumn = "projectId")
    val clips: List<ClipEntity>
)
