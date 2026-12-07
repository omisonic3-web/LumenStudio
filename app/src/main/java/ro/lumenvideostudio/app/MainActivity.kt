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
                        selectedVideoUri = selectedVideoUri,
                        videoPreview = { LumenVideoPreview(selectedVideoUri) },
                        onSelectVideo = { selectedVideoUri = it },
                        onBack = { activeProject = null; selectedVideoUri = null },
                        onImportMedia = {
                            mediaPicker.launch(arrayOf("video/*", "audio/*", "image/*"))
                        },
                        onRemoveMedia = { uri ->
                            projectMedia[currentProject]?.remove(uri)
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
}
