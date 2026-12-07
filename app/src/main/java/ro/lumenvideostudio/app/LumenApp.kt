package ro.lumenvideostudio.app

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ro.lumenvideostudio.design.dashboard.DashboardProject
import ro.lumenvideostudio.design.dashboard.LumenDashboard
import ro.lumenvideostudio.domain.model.VideoProject

@Composable
fun LumenApp(
    viewModel: LumenViewModel,
    onImportMedia: () -> Unit
) {
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showCreateProjectDialog by remember { mutableStateOf(false) }
    var projectName by remember { mutableStateOf("") }
    var pendingExportProject by remember { mutableStateOf<VideoProject?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("video/mp4")
    ) { destination ->
        val project = pendingExportProject
        pendingExportProject = null
        if (destination != null && project != null) {
            viewModel.exportProject(project, destination)
        } else if (project != null) {
            viewModel.showMessage("Exportul a fost anulat.")
        }
    }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.dismissMessage()
        }
    }

    BackHandler(enabled = activeProject != null) {
        viewModel.closeProject()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) { Snackbar(it) } }
    ) { contentPadding ->
        Box(Modifier.fillMaxSize().padding(contentPadding)) {
            if (activeProject == null) {
                LumenDashboard(
                    projects = projects.map { project ->
                        DashboardProject(
                            id = project.id,
                            name = project.name,
                            clipCount = project.clips.size
                        )
                    },
                    onCreateProject = {
                        projectName = ""
                        showCreateProjectDialog = true
                    },
                    onOpenMedia = onImportMedia,
                    onOpenProject = viewModel::openProject
                )
            } else {
                LumenEditorScreen(
                    project = activeProject!!,
                    isBusy = isBusy,
                    onBack = viewModel::closeProject,
                    onImportMedia = onImportMedia,
                    onTrimClip = viewModel::trimClip,
                    onMoveClip = viewModel::moveClip,
                    onRemoveClip = viewModel::removeClip,
                    onExportProject = { project ->
                        pendingExportProject = project
                        val fileName = project.name
                            .replace(Regex("""[\\/:*?"<>|]"""), "_")
                            .trim()
                            .ifBlank { "lumen-video" } + ".mp4"
                        exportLauncher.launch(fileName)
                    }
                )
            }
        }
    }

    if (showCreateProjectDialog) {
        AlertDialog(
            onDismissRequest = { showCreateProjectDialog = false },
            title = { Text("Proiect nou") },
            text = {
                TextField(
                    value = projectName,
                    onValueChange = { projectName = it },
                    label = { Text("Numele proiectului") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.createProject(projectName)
                        showCreateProjectDialog = false
                    },
                    enabled = projectName.isNotBlank() && !isBusy
                ) {
                    Text("Creează")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateProjectDialog = false }) {
                    Text("Anulează", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}
