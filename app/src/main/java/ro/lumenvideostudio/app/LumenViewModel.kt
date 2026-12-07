package ro.lumenvideostudio.app

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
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
import ro.lumenvideostudio.domain.model.VideoProject
import ro.lumenvideostudio.domain.repository.ProjectRepository

@HiltViewModel
class LumenViewModel @Inject constructor(
    private val projectRepository: ProjectRepository,
    private val videoExporter: VideoExporter,
    @param:ApplicationContext private val context: Context
) : ViewModel() {
    private val activeProjectId = MutableStateFlow<String?>(null)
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

    init {
        viewModelScope.launch {
            projectRepository.observeProjects().collect { _projects.value = it }
        }
    }

    fun openProject(id: String) {
        activeProjectId.value = id
    }

    fun closeProject() {
        activeProjectId.value = null
    }

    fun createProject(name: String) {
        viewModelScope.launch {
            performOperation {
                activeProjectId.value = projectRepository.createProject(name)
            }
        }
    }

    fun importVideos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            performOperation {
                val projectId = activeProjectId.value
                    ?: projectRepository.createProject("Proiect nou").also { activeProjectId.value = it }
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
                videoExporter.export(project.clips, destination)
                _message.value = "Montaj exportat cu ${project.clips.size} clipuri."
            }
        }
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
}
