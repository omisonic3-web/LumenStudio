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

private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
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
        database.execSQL(
            "CREATE INDEX IF NOT EXISTS index_media_assets_projectId ON media_assets(projectId)"
        )
    }
}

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
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): LumenDatabase =
        Room.databaseBuilder(context, LumenDatabase::class.java, "lumen-projects.db")
            .addMigrations(MIGRATION_1_2)
            .build()
}
