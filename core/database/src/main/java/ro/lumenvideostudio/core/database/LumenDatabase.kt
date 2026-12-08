package ro.lumenvideostudio.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProjectEntity::class,
        ClipEntity::class,
        TextOverlayEntity::class,
        AudioTrackEntity::class,
        MediaAssetEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class LumenDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
}
