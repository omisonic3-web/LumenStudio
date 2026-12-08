package ro.lumenvideostudio.app

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ro.lumenvideostudio.domain.model.VideoClip
import ro.lumenvideostudio.domain.model.MediaAsset
import ro.lumenvideostudio.domain.model.MediaAssetType
import ro.lumenvideostudio.domain.model.ClipMediaType
import ro.lumenvideostudio.domain.model.AudioTrack
import ro.lumenvideostudio.domain.model.VideoProject
import ro.lumenvideostudio.domain.model.ColorFilter
import ro.lumenvideostudio.domain.model.ExportProfile
import ro.lumenvideostudio.domain.model.TransitionType
import ro.lumenvideostudio.domain.repository.ProjectRepository

@HiltViewModel
class LumenViewModel @Inject constructor(
    private val projectRepository: ProjectRepository,
    private val videoExporter: VideoExporter,
    private val savedStateHandle: SavedStateHandle,
    @param:ApplicationContext private val context: Context
) : ViewModel() {
    private val activeProjectId = MutableStateFlow<String?>(
        savedStateHandle.get<String>("activeProjectId")
    )
    private val _projects = MutableStateFlow<List<VideoProject>>(emptyList())
    val projects: StateFlow<List<VideoProject>> = _projects.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeProject: StateFlow<VideoProject?> = activeProjectId
        .flatMapLatest { id -> id?.let(projectRepository::observeProject) ?: flowOf(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val exportProgress: StateFlow<Int?> = videoExporter.progress

    init {
        viewModelScope.launch {
            projectRepository.observeProjects().collect { _projects.value = it }
        }
    }

    fun openProject(id: String) {
        activeProjectId.value = id
        savedStateHandle["activeProjectId"] = id
    }

    fun closeProject() {
        activeProjectId.value = null
        savedStateHandle.remove<String>("activeProjectId")
    }

    fun createProject(name: String) {
        viewModelScope.launch {
            performOperation {
                activeProjectId.value = projectRepository.createProject(name)
                savedStateHandle["activeProjectId"] = activeProjectId.value
            }
        }
    }

    fun renameProject(id: String, name: String) {
        viewModelScope.launch {
            performOperation {
                projectRepository.renameProject(id, name)
                _message.value = "Proiect redenumit."
            }
        }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch {
            performOperation {
                projectRepository.deleteProject(id)
                if (activeProjectId.value == id) closeProject()
                _message.value = "Proiect șters. Fișierele originale au rămas pe dispozitiv."
            }
        }
    }

    fun importVideos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            performOperation {
                val projectId = activeProjectId.value
                    ?: projectRepository.createProject("Proiect nou").also {
                        activeProjectId.value = it
                        savedStateHandle["activeProjectId"] = it
                    }
                var importedCount = 0
                val failures = mutableListOf<String>()
                uris.forEach { uri ->
                    try {
                        val metadata = withContext(Dispatchers.IO) { readVideoMetadata(uri) }
                        projectRepository.addClip(
                            projectId = projectId,
                            sourceUri = uri.toString(),
                            displayName = metadata.first,
                            durationMs = metadata.second
                        )
                        importedCount++
                    } catch (exception: CancellationException) {
                        throw exception
                    } catch (exception: Exception) {
                        failures += exception.message ?: "Un fișier video nu a putut fi citit."
                    }
                }
                if (importedCount == 0 && failures.isNotEmpty()) {
                    error(failures.distinct().joinToString(separator = "\n"))
                }
                val importedMessage = if (importedCount == 1) {
                    "Clip adăugat în proiect."
                } else {
                    "$importedCount clipuri adăugate în proiect."
                }
                _message.value = if (failures.isEmpty()) importedMessage else {
                    "$importedMessage Unele fișiere au fost omise: ${failures.distinct().joinToString()}"
                }
            }
        }
    }

    fun trimClip(clip: VideoClip, startMs: Long, endMs: Long) {
        viewModelScope.launch {
            performOperation {
                projectRepository.updateClip(clip.withTrim(startMs, endMs))
            }
        }
    }

    fun removeClip(clip: VideoClip) {
        viewModelScope.launch {
            performOperation {
                projectRepository.deleteClip(clip.id)
                _message.value = "Clipul a fost eliminat din proiect. Fișierul original nu a fost șters."
            }
        }
    }

    fun moveClip(clip: VideoClip, offset: Int) {
        viewModelScope.launch {
            performOperation {
                projectRepository.moveClip(clip.projectId, clip.id, offset)
            }
        }
    }

    fun exportProject(project: VideoProject, destination: Uri) {
        viewModelScope.launch {
            performOperation {
                videoExporter.export(project, destination)
                _message.value = "Montaj exportat cu ${project.clips.size} clipuri."
            }
        }
    }

    fun cancelExport() {
        videoExporter.cancel()
    }

    fun updateClipEffects(
        clip: VideoClip,
        transitionType: TransitionType,
        transitionDurationMs: Long,
        colorFilter: ColorFilter,
        brightnessStart: Float,
        brightnessEnd: Float,
        volumePercent: Int
    ) {
        viewModelScope.launch {
            performOperation {
                projectRepository.updateClipEffects(
                    clip.id,
                    transitionType,
                    transitionDurationMs,
                    colorFilter,
                    brightnessStart,
                    brightnessEnd,
                    volumePercent
                )
            }
        }
    }

    fun addOverlay(projectId: String, text: String, startMs: Long, endMs: Long) {
        viewModelScope.launch {
            performOperation {
                projectRepository.addOverlay(projectId, text, startMs, endMs, 0.5f, 0.82f)
            }
        }
    }

    fun deleteOverlay(id: String) {
        viewModelScope.launch { performOperation { projectRepository.deleteOverlay(id) } }
    }

    fun importAudios(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            performOperation {
                val projectId = activeProjectId.value
                    ?: projectRepository.createProject("Proiect nou").also {
                        activeProjectId.value = it
                        savedStateHandle["activeProjectId"] = it
                    }
                var importedCount = 0
                val failures = mutableListOf<String>()
                uris.forEach { uri ->
                    try {
                        val metadata = withContext(Dispatchers.IO) { readAudioMetadata(uri) }
                        projectRepository.addAudioTrack(
                            projectId,
                            uri.toString(),
                            metadata.first,
                            metadata.second,
                            80,
                            500L,
                            500L
                        )
                        importedCount++
                    } catch (exception: CancellationException) {
                        throw exception
                    } catch (exception: Exception) {
                        failures += exception.message ?: "Un fișier audio nu a putut fi importat."
                    }
                }
                if (importedCount == 0 && failures.isNotEmpty()) {
                    error(failures.distinct().joinToString(separator = "\n"))
                }
                val result = if (importedCount == 1) "Piesă audio adăugată."
                    else "$importedCount piese audio adăugate."
                _message.value = if (failures.isEmpty()) result else {
                    "$result Unele fișiere au fost omise: ${failures.distinct().joinToString()}"
                }
            }
        }
    }

    fun importImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            performOperation {
                val projectId = activeProjectId.value
                    ?: projectRepository.createProject("Proiect nou").also {
                        activeProjectId.value = it
                        savedStateHandle["activeProjectId"] = it
                    }
                var importedCount = 0
                val failures = mutableListOf<String>()
                uris.forEach { uri ->
                    try {
                        val asset = withContext(Dispatchers.IO) {
                            val mimeType = context.contentResolver.getType(uri)
                                ?: error("Tipul imaginii nu a putut fi identificat.")
                            require(mimeType.startsWith("image/")) {
                                "Fișierul selectat nu este o imagine."
                            }
                            val metadata = context.contentResolver.query(
                                uri,
                                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                                null,
                                null,
                                null
                            )?.use { cursor ->
                                if (!cursor.moveToFirst()) null else {
                                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                                    val name = if (nameIndex >= 0) cursor.getString(nameIndex) else null
                                    val size = if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                                        cursor.getLong(sizeIndex)
                                    } else {
                                        0L
                                    }
                                    name to size
                                }
                            }
                            MediaAsset(
                                id = UUID.randomUUID().toString(),
                                projectId = projectId,
                                sourceUri = uri.toString(),
                                displayName = metadata?.first?.takeIf(String::isNotBlank) ?: "Imagine",
                                mimeType = mimeType,
                                mediaType = MediaAssetType.IMAGE,
                                sizeBytes = metadata?.second?.coerceAtLeast(0L) ?: 0L,
                                importedAtMs = System.currentTimeMillis()
                            )
                        }
                        projectRepository.addMediaAsset(asset)
                        importedCount++
                    } catch (exception: CancellationException) {
                        throw exception
                    } catch (exception: Exception) {
                        failures += exception.message ?: "O imagine nu a putut fi importată."
                    }
                }
                if (importedCount == 0 && failures.isNotEmpty()) {
                    error(failures.distinct().joinToString(separator = "\\n"))
                }
                val result = if (importedCount == 1) "Imagine importată în bibliotecă."
                    else "$importedCount imagini importate în bibliotecă."
                _message.value = if (failures.isEmpty()) result else {
                    "$result Unele fișiere au fost omise: ${failures.distinct().joinToString()}"
                }
            }
        }
    }

    fun addImageToTimeline(asset: MediaAsset) {
        viewModelScope.launch {
            performOperation {
                projectRepository.addClip(
                    projectId = asset.projectId,
                    sourceUri = asset.sourceUri,
                    displayName = asset.displayName,
                    durationMs = 5_000L,
                    mediaType = ClipMediaType.IMAGE
                )
                _message.value = "Fotografia a fost adăugată în montaj pentru 5 secunde."
            }
        }
    }

    fun deleteMediaAsset(id: String) {
        viewModelScope.launch {
            performOperation {
                projectRepository.deleteMediaAsset(id)
                _message.value = "Imaginea a fost eliminată din bibliotecă. Fișierul original nu a fost șters."
            }
        }
    }

    fun updateAudioTrack(track: AudioTrack) {
        viewModelScope.launch {
            performOperation {
                projectRepository.updateAudioTrack(track)
            }
        }
    }

    fun deleteAudioTrack(id: String) {
        viewModelScope.launch { performOperation { projectRepository.deleteAudioTrack(id) } }
    }

    fun updateExportProfile(projectId: String, profile: ExportProfile) {
        viewModelScope.launch { performOperation { projectRepository.updateExportProfile(projectId, profile) } }
    }

    fun dismissMessage() {
        _message.value = null
    }

    fun showMessage(message: String) {
        _message.value = message
    }

    private suspend fun performOperation(operation: suspend () -> Unit) {
        if (_isBusy.value) return
        _isBusy.value = true
        try {
            operation()
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            _message.value = exception.message?.takeIf(String::isNotBlank)
                ?: "Operația nu a putut fi finalizată."
        } finally {
            _isBusy.value = false
        }
    }

    private fun readVideoMetadata(uri: Uri): Pair<String, Long> {
        val displayName = context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            val nameColumn = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameColumn >= 0 && cursor.moveToFirst()) cursor.getString(nameColumn) else null
        } ?: "Clip video"

        val retriever = MediaMetadataRetriever()
        val durationMs = try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?: error("Durata videoclipului nu a putut fi citită.")
        } finally {
            retriever.release()
        }
        require(durationMs > 0L) { "Fișierul selectat nu conține un videoclip valid." }
        return displayName to durationMs
    }

    private fun readAudioMetadata(uri: Uri): Pair<String, Long> {
        val displayName = context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            val nameColumn = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameColumn >= 0 && cursor.moveToFirst()) cursor.getString(nameColumn) else null
        } ?: "Piesă audio"

        val retriever = MediaMetadataRetriever()
        val durationMs = try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                ?: error("Durata piesei audio nu a putut fi citită.")
        } finally {
            retriever.release()
        }
        require(durationMs > 0L) { "Fișierul audio nu conține date redabile." }
        return displayName to durationMs
    }
}
