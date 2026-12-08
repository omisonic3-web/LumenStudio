package ro.lumenvideostudio.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val exportProfile: String = "BALANCED_1080P"
)

@Entity(
    tableName = "clips",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class ClipEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val sourceUri: String,
    val displayName: String,
    val durationMs: Long,
    val trimStartMs: Long,
    val trimEndMs: Long,
    val order: Int,
    val transitionType: String = "NONE",
    val transitionDurationMs: Long = 0L,
    val colorFilter: String = "NORMAL",
    val brightnessStart: Float = 0f,
    val brightnessEnd: Float = 0f,
    val volumePercent: Int = 100,
    @ColumnInfo(defaultValue = "'VIDEO'") val mediaType: String = "VIDEO"
)

@Entity(
    tableName = "text_overlays",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class TextOverlayEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val positionX: Float,
    val positionY: Float
)

@Entity(
    tableName = "audio_tracks",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class AudioTrackEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val sourceUri: String,
    val displayName: String,
    val durationMs: Long,
    val volumePercent: Int,
    val fadeInMs: Long,
    val fadeOutMs: Long
)
