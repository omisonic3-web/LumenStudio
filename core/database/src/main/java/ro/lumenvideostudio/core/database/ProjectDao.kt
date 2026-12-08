package ro.lumenvideostudio.core.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Transaction
    @Query("SELECT * FROM projects ORDER BY updatedAtMs DESC")
    fun observeProjects(): Flow<List<ProjectWithClips>>

    @Transaction
    @Query("SELECT * FROM projects WHERE id = :id")
    fun observeProject(id: String): Flow<ProjectWithClips?>

    @Transaction
    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getProject(id: String): ProjectWithClips?

    @Query("SELECT * FROM clips WHERE id = :id")
    suspend fun getClip(id: String): ClipEntity?

    @Query("SELECT * FROM media_assets WHERE projectId = :projectId ORDER BY importedAtMs DESC")
    fun observeMediaAssets(projectId: String): Flow<List<MediaAssetEntity>>

    @Insert
    suspend fun insertMediaAsset(asset: MediaAssetEntity)

    @Query("DELETE FROM media_assets WHERE id = :id")
    suspend fun deleteMediaAsset(id: String)

    @Insert
    suspend fun insertProject(project: ProjectEntity)

    @Insert
    suspend fun insertClip(clip: ClipEntity)

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Update
    suspend fun updateClip(clip: ClipEntity)

    @Insert
    suspend fun insertOverlay(overlay: TextOverlayEntity)

    @Query("DELETE FROM text_overlays WHERE id = :id")
    suspend fun deleteOverlay(id: String)

    @Insert
    suspend fun insertAudioTrack(track: AudioTrackEntity)

    @Update
    suspend fun updateAudioTrack(track: AudioTrackEntity)

    @Query("DELETE FROM audio_tracks WHERE id = :id")
    suspend fun deleteAudioTrack(id: String)

    @Update
    suspend fun updateClips(clips: List<ClipEntity>)

    @Delete
    suspend fun deleteClip(clip: ClipEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProject(id: String)

    @Query("DELETE FROM clips WHERE id = :id")
    suspend fun deleteClipById(id: String)
}
