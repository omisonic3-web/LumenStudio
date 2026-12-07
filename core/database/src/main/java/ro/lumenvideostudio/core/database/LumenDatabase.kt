package ro.lumenvideostudio.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [ProjectEntity::class, ClipEntity::class],
    version = 1,
    exportSchema = false
)
abstract class LumenDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
}
