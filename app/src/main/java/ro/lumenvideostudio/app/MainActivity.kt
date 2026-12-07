package ro.lumenvideostudio.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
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
import dagger.hilt.android.AndroidEntryPoint
import org.json.JSONArray
import org.json.JSONObject
import ro.lumenvideostudio.design.LumenTheme
import ro.lumenvideostudio.design.dashboard.LumenDashboard
import ro.lumenvideostudio.design.editor.LumenEditor
import ro.lumenvideostudio.design.editor.TimelineClip

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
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
                mutableStateMapOf<String, MutableList<TimelineClip>>().apply {
                    readProjectTimelines().forEach { (name, clips) ->
                        put(name, mutableStateListOf<TimelineClip>().apply { addAll(clips) })
                    }
                }
            }
            var activeProject by remember { mutableStateOf<String?>(null) }
            var selectedVideoUri by remember { mutableStateOf<String?>(null) }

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
                    if (contentResolver.getType(uri)?.startsWith("video/") == true) {
                        selectedVideoUri = value
                    }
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
                                saveStringList("projects", projects)
                                saveProjectMedia(projectMedia)
                            }
                        },
                        onOpenMedia = {
                            mediaPicker.launch(arrayOf("video/*", "audio/*", "image/*"))
                        },
                        onOpenProject = { name ->
                            activeProject = name
                            selectedVideoUri = projectMedia[name]?.firstOrNull(::isVideoUri)
                        }
                    )
                } else {
                    LumenEditor(
                        projectName = currentProject,
                        mediaUris = projectMedia[currentProject].orEmpty(),
                        videoUris = projectMedia[currentProject].orEmpty().filter(::isVideoUri),
                        timelineClips = projectTimelines[currentProject].orEmpty(),
                        selectedVideoUri = selectedVideoUri,
                        videoPreview = { LumenVideoPreview(selectedVideoUri) },
                        onSelectVideo = { selectedVideoUri = it },
                        onAddToTimeline = { uri ->
                            val clips = projectTimelines[currentProject]
                                ?: mutableStateListOf<TimelineClip>().also { projectTimelines[currentProject] = it }
                            if (clips.none { clip -> clip.uri == uri }) {
                                clips.add(TimelineClip(uri))
                                saveProjectTimelines(projectTimelines)
                            }
                        },
                        onMoveTimelineClip = { uri, direction ->
                            val clips = projectTimelines[currentProject]
                            val index = clips?.indexOfFirst { it.uri == uri } ?: -1
                            val target = index + direction
                            if (clips != null && index >= 0 && target in clips.indices) {
                                val item = clips.removeAt(index)
                                clips.add(target, item)
                                saveProjectTimelines(projectTimelines)
                            }
                        },
                        onRemoveTimelineClip = { uri ->
                            projectTimelines[currentProject]?.removeAll { it.uri == uri }
                            saveProjectTimelines(projectTimelines)
                        },
                        onTrimTimelineClip = { uri, start, end ->
                            val clips = projectTimelines[currentProject]
                            val index = clips?.indexOfFirst { it.uri == uri } ?: -1
                            if (clips != null && index >= 0) {
                                clips[index] = clips[index].copy(
                                    trimStartPercent = start.coerceIn(0, 99),
                                    trimEndPercent = end.coerceIn(start + 1, 100)
                                )
                                saveProjectTimelines(projectTimelines)
                            }
                        },
                        onBack = { activeProject = null; selectedVideoUri = null },
                        onImportMedia = {
                            mediaPicker.launch(arrayOf("video/*", "audio/*", "image/*"))
                        },
                        onRemoveMedia = { uri ->
                            projectMedia[currentProject]?.remove(uri)
                            projectTimelines[currentProject]?.removeAll { it.uri == uri }
                            saveProjectTimelines(projectTimelines)
                            if (selectedVideoUri == uri) {
                                selectedVideoUri = projectMedia[currentProject]?.firstOrNull(::isVideoUri)
                            }
                            saveProjectMedia(projectMedia)
                        }
                    )
                }
            }
        }
    }

    private fun isVideoUri(value: String): Boolean =
        contentResolver.getType(Uri.parse(value))?.startsWith("video/") == true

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

    private fun readProjectTimelines(): Map<String, List<TimelineClip>> {
        val raw = preferences.getString("project_timelines", null) ?: return emptyMap()
        return try {
            val root = JSONObject(raw)
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val name = keys.next()
                    val array = root.optJSONArray(name) ?: JSONArray()
                    put(name, List(array.length()) { index ->
                        val item = array.getJSONObject(index)
                        TimelineClip(
                            uri = item.getString("uri"),
                            trimStartPercent = item.optInt("trim_start", 0).coerceIn(0, 99),
                            trimEndPercent = item.optInt("trim_end", 100).coerceIn(1, 100)
                        )
                    })
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun saveProjectTimelines(values: Map<String, List<TimelineClip>>) {
        val root = JSONObject()
        values.forEach { (name, clips) ->
            val array = JSONArray()
            clips.forEach { clip ->
                array.put(JSONObject().apply {
                    put("uri", clip.uri)
                    put("trim_start", clip.trimStartPercent)
                    put("trim_end", clip.trimEndPercent)
                })
            }
            root.put(name, array)
        }
        preferences.edit().putString("project_timelines", root.toString()).apply()
    }
}
