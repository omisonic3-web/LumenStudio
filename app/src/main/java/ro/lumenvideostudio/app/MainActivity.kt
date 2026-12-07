package ro.lumenvideostudio.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import dagger.hilt.android.AndroidEntryPoint
import org.json.JSONArray
import ro.lumenvideostudio.design.LumenTheme
import ro.lumenvideostudio.design.dashboard.LumenDashboard

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val preferences by lazy {
        getSharedPreferences("lumen_studio_library", MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val projects = remember {
                mutableStateListOf<String>().apply {
                    addAll(readStringList("projects"))
                }
            }
            val mediaUris = remember {
                mutableStateListOf<String>().apply {
                    addAll(readStringList("media_uris"))
                }
            }
            val mediaPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenMultipleDocuments()
            ) { selectedUris ->
                selectedUris.forEach { uri ->
                    try {
                        contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (_: SecurityException) {
                        // Some document providers do not offer persistable permissions.
                    }
                    val value = uri.toString()
                    if (value !in mediaUris) mediaUris.add(value)
                }
                saveStringList("media_uris", mediaUris)
            }

            LumenTheme {
                LumenDashboard(
                    projectNames = projects,
                    mediaCount = mediaUris.size,
                    onCreateProject = { name ->
                        if (name !in projects) {
                            projects.add(0, name)
                            saveStringList("projects", projects)
                        }
                    },
                    onOpenMedia = {
                        mediaPicker.launch(arrayOf("video/*", "audio/*", "image/*"))
                    }
                )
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
        values.forEach(json::put)
        preferences.edit().putString(key, json.toString()).apply()
    }
}
