package ro.lumenvideostudio.data

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import ro.lumenvideostudio.core.database.LumenDatabase
import ro.lumenvideostudio.domain.repository.ProjectRepository

@Module
@InstallIn(SingletonComponent::class)
abstract class ProjectRepositoryBindingModule {
    @Binds
    @Singleton
    abstract fun bindProjectRepository(implementation: ProjectRepositoryImpl): ProjectRepository
}

@Module
@InstallIn(SingletonComponent::class)
object ProjectDatabaseModule {
    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE projects ADD COLUMN exportProfile TEXT NOT NULL DEFAULT 'BALANCED_1080P'")
            db.execSQL("ALTER TABLE clips ADD COLUMN transitionType TEXT NOT NULL DEFAULT 'NONE'")
            db.execSQL("ALTER TABLE clips ADD COLUMN transitionDurationMs INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE clips ADD COLUMN colorFilter TEXT NOT NULL DEFAULT 'NORMAL'")
            db.execSQL("ALTER TABLE clips ADD COLUMN brightnessStart REAL NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE clips ADD COLUMN brightnessEnd REAL NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE clips ADD COLUMN volumePercent INTEGER NOT NULL DEFAULT 100")
            db.execSQL("CREATE TABLE IF NOT EXISTS text_overlays (id TEXT NOT NULL PRIMARY KEY, projectId TEXT NOT NULL, text TEXT NOT NULL, startMs INTEGER NOT NULL, endMs INTEGER NOT NULL, positionX REAL NOT NULL, positionY REAL NOT NULL, FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE CASCADE)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_text_overlays_projectId ON text_overlays(projectId)")
            db.execSQL("CREATE TABLE IF NOT EXISTS audio_tracks (id TEXT NOT NULL PRIMARY KEY, projectId TEXT NOT NULL, sourceUri TEXT NOT NULL, displayName TEXT NOT NULL, durationMs INTEGER NOT NULL, volumePercent INTEGER NOT NULL, fadeInMs INTEGER NOT NULL, fadeOutMs INTEGER NOT NULL, FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE CASCADE)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_audio_tracks_projectId ON audio_tracks(projectId)")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS media_assets (
                    id TEXT NOT NULL,
                    projectId TEXT NOT NULL,
                    sourceUri TEXT NOT NULL,
                    displayName TEXT NOT NULL,
                    mimeType TEXT NOT NULL,
                    mediaType TEXT NOT NULL,
                    sizeBytes INTEGER NOT NULL,
                    durationMs INTEGER,
                    width INTEGER,
                    height INTEGER,
                    importedAtMs INTEGER NOT NULL,
                    PRIMARY KEY(id),
                    FOREIGN KEY(projectId) REFERENCES projects(id)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_media_assets_projectId ON media_assets(projectId)")
        }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE clips ADD COLUMN mediaType TEXT NOT NULL DEFAULT 'VIDEO'")
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): LumenDatabase =
        Room.databaseBuilder(context, LumenDatabase::class.java, "lumen-projects.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            .build()
}
