package ro.lumenvideostudio.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import dagger.hilt.android.AndroidEntryPoint
import ro.lumenvideostudio.design.LumenTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: LumenViewModel by viewModels()
    private val mediaPicker = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        val readableUris = uris.filter { uri ->
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                true
            } catch (exception: SecurityException) {
                viewModel.showMessage(
                    exception.message ?: "Accesul persistent la un videoclip a fost refuzat."
                )
                false
            }
        }
        viewModel.importVideos(readableUris)
    }
    private val audioPicker = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        val readableUris = uris.filter { uri ->
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                true
            } catch (exception: SecurityException) {
                viewModel.showMessage(
                    exception.message ?: "Accesul persistent la un fișier audio a fost refuzat."
                )
                false
            }
        }
        viewModel.importAudios(readableUris)
    }

    private val imagePicker = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        val readableUris = uris.filter { uri ->
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                true
            } catch (exception: SecurityException) {
                viewModel.showMessage(
                    exception.message ?: "Accesul persistent la imagine a fost refuzat."
                )
                false
            }
        }
        viewModel.importImages(readableUris)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LumenTheme {
                LumenApp(
                    viewModel = viewModel,
                    onImportMedia = { mediaPicker.launch(arrayOf("video/*")) },
                    onImportAudio = { audioPicker.launch(arrayOf("audio/*")) },
                    onImportImages = { imagePicker.launch(arrayOf("image/*")) }
                )
            }
        }
    }
}
