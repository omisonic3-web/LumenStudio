package ro.lumenvideostudio.data

import android.content.Context
import androidx.room.Room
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
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): LumenDatabase =
        Room.databaseBuilder(context, LumenDatabase::class.java, "lumen-projects.db").build()
}
