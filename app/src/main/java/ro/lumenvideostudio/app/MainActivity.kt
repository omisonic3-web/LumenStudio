package ro.lumenvideostudio.app

import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import java.io.File
import java.io.FileInputStream
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import dagger.hilt.android.AndroidEntryPoint
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import org.json.JSONArray
import org.json.JSONObject
import ro.lumenvideostudio.design.LumenTheme
import ro.lumenvideostudio.design.dashboard.LumenDashboard
import ro.lumenvideostudio.design.editor.EditorTimelineClip
import ro.lumenvideostudio.design.editor.LumenEditor

private data class StoredTimelineClip(
    val uri: String,
    val mediaType: String,
    val durationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = durationMs,
    val rotationDegrees: Int = 0,
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val volume: Float = 1f
)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private var activeTransformer: Transformer? = null

    private val preferences by lazy {
        getSharedPreferences("lumen_studio_library", MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val projects = remember {
                mutableStateListOf<String>().apply { addAll(readStringList("projects")) }
            }
            val libraryUris = remember {
                mutableStateListOf<String>().apply { addAll(readStringList("media_uris")) }
            }
            val projectMedia = remember {
                mutableStateMapOf<String, MutableList<String>>().apply {
                    readProjectMedia().forEach { (name, uris) ->
                        put(name, mutableStateListOf<String>().apply { addAll(uris) })
                    }
                }
            }
            val projectTimelines = remember {
                mutableStateMapOf<String, SnapshotStateList<StoredTimelineClip>>().apply {
                    readProjectTimelines().forEach { (name, clips) ->
                        put(name, mutableStateListOf<StoredTimelineClip>().apply { addAll(clips) })
                    }
                }
            }
            var activeProject by remember { mutableStateOf<String?>(null) }
            var selectedVideoUri by remember { mutableStateOf<String?>(null) }
            var pendingExportClips by remember { mutableStateOf<List<StoredTimelineClip>>(emptyList()) }
            var exportStatus by remember { mutableStateOf("") }
            var exporting by remember { mutableStateOf(false) }

            val exportPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("video/mp4")
            ) { destination ->
                if (destination != null) {
                    exporting = true
                    exportStatus = "Export în curs..."
                    exportTimeline(
                        clips = pendingExportClips,
                        destination = destination,
                        onComplete = {
                            exporting = false
                            exportStatus = "Export finalizat. Videoclipul a fost salvat."
                        },
                        onError = { message ->
                            exporting = false
                            exportStatus = "Export eșuat: $message"
                        }
                    )
                } else {
                    exporting = false
                    exportStatus = ""
                }
            }

            val mediaPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenMultipleDocuments()
            ) { selectedUris ->
                selectedUris.forEach { uri ->
                    try {
                        contentResolver.takePersistableUriPermission(
                            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (_: SecurityException) {
                        // Some providers do not support persistable URI permissions.
                    }
                    val value = uri.toString()
                    if (value !in libraryUris) libraryUris.add(value)
                    if (isVideoUri(value)) selectedVideoUri = value
                    activeProject?.let { name ->
                        val items = projectMedia[name]
                            ?: mutableStateListOf<String>().also { projectMedia[name] = it }
                        if (value !in items) items.add(value)
                    }
                }
                saveStringList("media_uris", libraryUris)
                saveProjectMedia(projectMedia)
            }

            LumenTheme {
                val currentProject = activeProject
                if (currentProject == null) {
                    LumenDashboard(
                        projectNames = projects,
                        mediaCount = libraryUris.size,
                        onCreateProject = { name ->
                            if (name !in projects) {
                                projects.add(0, name)
                                projectMedia[name] = mutableStateListOf()
                                projectTimelines[name] = mutableStateListOf()
                                saveStringList("projects", projects)
                                saveProjectMedia(projectMedia)
                                saveProjectTimelines(projectTimelines)
                            }
                        },
                        onOpenMedia = {
                            mediaPicker.launch(arrayOf("video/*", "audio/*", "image/*"))
                        },
                        onOpenProject = { name ->
                            activeProject = name
                            selectedVideoUri = projectMedia[name]?.firstOrNull(::isVideoUri)
                        },
                        onDeleteProject = { name ->
                            projects.remove(name)
                            projectMedia.remove(name)
                            projectTimelines.remove(name)
                            saveStringList("projects", projects)
                            saveProjectMedia(projectMedia)
                            saveProjectTimelines(projectTimelines)
                        }
                    )
                } else {
                    val timeline = projectTimelines[currentProject]
                        ?: mutableStateListOf<StoredTimelineClip>().also {
                            projectTimelines[currentProject] = it
                        }
                    LumenEditor(
                        projectName = currentProject,
                        mediaUris = projectMedia[currentProject].orEmpty(),
                        videoUris = projectMedia[currentProject].orEmpty().filter(::isVideoUri),
                        selectedVideoUri = selectedVideoUri,
                        videoPreview = {
                            val previewClip = timeline.firstOrNull { it.uri == selectedVideoUri }
                            LumenVideoPreview(
                                videoUri = selectedVideoUri,
                                trimStartMs = previewClip?.trimStartMs ?: 0L,
                                trimEndMs = previewClip?.trimEndMs ?: 0L,
                                timelineClips = timeline.map {
                                    EditorTimelineClip(
                                        uri = it.uri,
                                        mediaType = it.mediaType,
                                        durationMs = it.durationMs,
                                        trimStartMs = it.trimStartMs,
                                        trimEndMs = it.trimEndMs,
                                        rotationDegrees = it.rotationDegrees,
                                        brightness = it.brightness,
                                        contrast = it.contrast,
                                        volume = it.volume
                                    )
                                }
                            )
                        },
                        timelineClips = timeline.map {
                            EditorTimelineClip(
                                uri = it.uri,
                                mediaType = it.mediaType,
                                durationMs = it.durationMs,
                                trimStartMs = it.trimStartMs,
                                trimEndMs = it.trimEndMs,
                    rotationDegrees = it.rotationDegrees,
                    brightness = it.brightness,
                    contrast = it.contrast,
                                        volume = it.volume
                )
                        },
                        onSelectVideo = { selectedVideoUri = it },
                        onSelectTimelineClip = { uri ->
                            if (isVideoUri(uri)) selectedVideoUri = uri
                        },
                        onExportTimeline = {
                            pendingExportClips = timeline.toList()
                            exportStatus = "Alege locația pentru fișierul MP4..."
                            val safeName = currentProject.replace(Regex("[^A-Za-z0-9_-]"), "_")
                            exportPicker.launch("${safeName}_montaj.mp4")
                        },
                        exportStatus = exportStatus,
                        exporting = exporting,
                        onAddToTimeline = { uri ->
                            if (timeline.none { it.uri == uri }) {
                                val type = mediaType(uri)
                                val duration = mediaDurationMs(uri, type)
                                timeline.add(
                                    StoredTimelineClip(
                                        uri = uri,
                                        mediaType = type,
                                        durationMs = duration,
                                        trimEndMs = duration
                                    )
                                )
                                saveProjectTimelines(projectTimelines)
                            }
                        },
                        onTrimTimelineClip = { uri, startMs, endMs ->
                            val index = timeline.indexOfFirst { it.uri == uri }
                            if (index >= 0) {
                                val clip = timeline[index]
                                if (clip.durationMs > 0L) {
                                    val safeStart = startMs.coerceIn(0L, clip.durationMs - 1L)
                                    val safeEnd = endMs.coerceIn(safeStart + 1L, clip.durationMs)
                                    timeline[index] = clip.copy(
                                        trimStartMs = safeStart,
                                        trimEndMs = safeEnd
                                    )
                                    saveProjectTimelines(projectTimelines)
                                }
                            }
                        },
                        onRotateTimelineClip = { uri ->
                            val index = timeline.indexOfFirst { it.uri == uri }
                            if (index >= 0 && timeline[index].mediaType != "AUDIO") {
                                val clip = timeline[index]
                                timeline[index] = clip.copy(rotationDegrees = (clip.rotationDegrees + 90) % 360)
                                saveProjectTimelines(projectTimelines)
                            }
                        },
                        onAdjustTimelineClip = { uri, brightness, contrast ->
                            val index = timeline.indexOfFirst { it.uri == uri }
                            if (index >= 0 && timeline[index].mediaType != "AUDIO") {
                                timeline[index] = timeline[index].copy(
                                    brightness = brightness.coerceIn(-1f, 1f),
                                    contrast = contrast.coerceIn(-1f, 1f)
                                )
                                saveProjectTimelines(projectTimelines)
                            }
                        },
                        onVolumeTimelineClip = { uri, volume ->
                            val index = timeline.indexOfFirst { it.uri == uri }
                            if (index >= 0) {
                                timeline[index] = timeline[index].copy(volume = volume.coerceIn(0f, 1f))
                                saveProjectTimelines(projectTimelines)
                            }
                        },
                        onRemoveTimelineClip = { uri ->
                            timeline.removeAll { it.uri == uri }
                            saveProjectTimelines(projectTimelines)
                        },
                        onMoveTimelineClip = { uri, direction ->
                            val currentIndex = timeline.indexOfFirst { it.uri == uri }
                            if (currentIndex >= 0) {
                                val sameTrackIndices = timeline.indices.filter {
                                    timeline[it].mediaType == timeline[currentIndex].mediaType
                                }
                                val position = sameTrackIndices.indexOf(currentIndex)
                                val targetPosition = position + direction
                                if (targetPosition in sameTrackIndices.indices) {
                                    val targetIndex = sameTrackIndices[targetPosition]
                                    val item = timeline.removeAt(currentIndex)
                                    timeline.add(targetIndex, item)
                                    saveProjectTimelines(projectTimelines)
                                }
                            }
                        },
                        onBack = { activeProject = null; selectedVideoUri = null },
                        onImportMedia = {
                            mediaPicker.launch(arrayOf("video/*", "audio/*", "image/*"))
                        },
                        onRemoveMedia = { uri ->
                            projectMedia[currentProject]?.remove(uri)
                            if (selectedVideoUri == uri) {
                                selectedVideoUri = projectMedia[currentProject]?.firstOrNull(::isVideoUri)
                            }
                            timeline.removeAll { it.uri == uri }
                            saveProjectMedia(projectMedia)
                            saveProjectTimelines(projectTimelines)
                        }
                    )
                }
            }
        }
    }


    @OptIn(UnstableApi::class)
    private fun exportTimeline(
        clips: List<StoredTimelineClip>,
        destination: Uri,
        onComplete: () -> Unit,
        onError: (String) -> Unit
    ) {
        val composition = buildTimelineComposition(
            clips = clips.map {
                TimelineCompositionClip(
                    uri = it.uri,
                    mediaType = it.mediaType,
                    durationMs = it.durationMs,
                    trimStartMs = it.trimStartMs,
                    trimEndMs = it.trimEndMs,
                    rotationDegrees = it.rotationDegrees,
                    volume = it.volume
                )
            }
        )
        if (composition == null) {
            onError("Adaugă cel puțin un videoclip sau o imagine pe pista VIDEO.")
            return
        }

        val outputFile = File(cacheDir, "lumen_export_${System.currentTimeMillis()}.mp4")
        val transformer = Transformer.Builder(this)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    activeTransformer = null
                    Thread {
                        try {
                            val output = contentResolver.openOutputStream(destination)
                                ?: throw IllegalStateException("Nu s-a putut deschide fișierul ales.")
                            output.use { stream ->
                                FileInputStream(outputFile).use { input -> input.copyTo(stream) }
                            }
                            outputFile.delete()
                            runOnUiThread { onComplete() }
                        } catch (exception: Exception) {
                            outputFile.delete()
                            runOnUiThread {
                                onError(exception.localizedMessage ?: "Nu s-a putut salva fișierul.")
                            }
                        }
                    }.start()
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: androidx.media3.transformer.ExportException
                ) {
                    activeTransformer = null
                    outputFile.delete()
                    onError(exportException.localizedMessage ?: "Eroare la procesarea media.")
                }
            })
            .build()

        activeTransformer = transformer
        try {
            transformer.start(composition, outputFile.absolutePath)
        } catch (exception: Exception) {
            activeTransformer = null
            outputFile.delete()
            onError(exception.localizedMessage ?: "Nu s-a putut porni exportul.")
        }
    }

    private fun mediaType(value: String): String {
        val mimeType = contentResolver.getType(Uri.parse(value)).orEmpty()
        return when {
            mimeType.startsWith("video/") -> "VIDEO"
            mimeType.startsWith("audio/") -> "AUDIO"
            mimeType.startsWith("image/") -> "IMAGE"
            else -> "OTHER"
        }
    }

    private fun isVideoUri(value: String): Boolean = mediaType(value) == "VIDEO"

    private fun mediaDurationMs(value: String, type: String): Long {
        if (type == "IMAGE") return 5_000L
        if (type != "VIDEO" && type != "AUDIO") return 0L

        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(this, Uri.parse(value))
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            try {
                retriever.release()
            } catch (_: RuntimeException) {
                // Ignore provider cleanup errors.
            }
        }
    }

    private fun readStringList(key: String): List<String> {
        val raw = preferences.getString(key, null) ?: return emptyList()
        return try {
            val json = JSONArray(raw)
            List(json.length()) { index -> json.getString(index) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveStringList(key: String, values: List<String>) {
        val json = JSONArray()
        values.forEach { json.put(it) }
        preferences.edit().putString(key, json.toString()).apply()
    }

    private fun readProjectMedia(): Map<String, List<String>> {
        val raw = preferences.getString("project_media", null) ?: return emptyMap()
        return try {
            val json = JSONObject(raw)
            buildMap {
                val keys = json.keys()
                while (keys.hasNext()) {
                    val name = keys.next()
                    val array = json.optJSONArray(name) ?: JSONArray()
                    put(name, List(array.length()) { index -> array.getString(index) })
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun saveProjectMedia(values: Map<String, List<String>>) {
        val json = JSONObject()
        values.forEach { (name, uris) ->
            val array = JSONArray()
            uris.forEach { array.put(it) }
            json.put(name, array)
        }
        preferences.edit().putString("project_media", json.toString()).apply()
    }

    private fun readProjectTimelines(): Map<String, List<StoredTimelineClip>> {
        val raw = preferences.getString("project_timelines", null) ?: return emptyMap()
        return try {
            val json = JSONObject(raw)
            buildMap {
                val keys = json.keys()
                while (keys.hasNext()) {
                    val project = keys.next()
                    val array = json.optJSONArray(project) ?: JSONArray()
                    put(project, List(array.length()) { index ->
                        val item = array.getJSONObject(index)
                        val uri = item.getString("uri")
                        val detectedType = mediaType(uri)
                        val legacyType = if (detectedType != "OTHER") {
                            detectedType
                        } else if (item.optBoolean("isVideo")) {
                            "VIDEO"
                        } else {
                            "AUDIO"
                        }
                        val type = item.optString("mediaType", legacyType)
                        val fallbackDuration = if (type == "IMAGE") 5_000L else mediaDurationMs(uri, type)
                        val duration = item.optLong("durationMs", fallbackDuration)
                            .coerceAtLeast(0L)
                        val start = if (duration > 0L) {
                            item.optLong("trimStartMs", 0L).coerceIn(0L, duration - 1L)
                        } else {
                            0L
                        }
                        val end = if (duration > 0L) {
                            item.optLong("trimEndMs", duration).coerceIn(start + 1L, duration)
                        } else {
                            0L
                        }
                        val rotation = item.optInt("rotationDegrees", 0).let { ((it % 360) + 360) % 360 }
                        val brightness = item.optDouble("brightness", 0.0).toFloat().coerceIn(-1f, 1f)
                        val contrast = item.optDouble("contrast", 0.0).toFloat().coerceIn(-1f, 1f)
                        val volume = item.optDouble("volume", 1.0).toFloat().coerceIn(0f, 1f)
                        StoredTimelineClip(uri, type, duration, start, end, rotation, brightness, contrast, volume)
                    })
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun saveProjectTimelines(
        values: Map<String, SnapshotStateList<StoredTimelineClip>>
    ) {
        val json = JSONObject()
        values.forEach { (project, clips) ->
            val array = JSONArray()
            clips.forEach { clip ->
                array.put(
                    JSONObject()
                        .put("uri", clip.uri)
                        .put("mediaType", clip.mediaType)
                        .put("durationMs", clip.durationMs)
                        .put("trimStartMs", clip.trimStartMs)
                        .put("trimEndMs", clip.trimEndMs)
                        .put("rotationDegrees", clip.rotationDegrees)
                        .put("brightness", clip.brightness)
                        .put("contrast", clip.contrast)
                        .put("volume", clip.volume)
                )
            }
            json.put(project, array)
        }
        preferences.edit().putString("project_timelines", json.toString()).apply()
    }
}
