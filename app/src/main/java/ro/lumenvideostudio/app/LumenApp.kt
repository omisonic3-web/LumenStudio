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
import ro.lumenvideostudio.domain.model.ExportProfile
import ro.lumenvideostudio.domain.model.TextOverlayElement

@Composable
fun LumenApp(
    viewModel: LumenViewModel,
    onImportMedia: () -> Unit,
    onImportAudio: () -> Unit,
    onImportImages: () -> Unit
) {
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val exportProgress by viewModel.exportProgress.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showCreateProjectDialog by remember { mutableStateOf(false) }
    var projectName by remember { mutableStateOf("") }
    var projectToRename by remember { mutableStateOf<DashboardProject?>(null) }
    var renameProjectName by remember { mutableStateOf("") }
    var projectToDelete by remember { mutableStateOf<DashboardProject?>(null) }
    var pendingExportProject by remember { mutableStateOf<VideoProject?>(null) }
    var showOverlayDialog by remember { mutableStateOf(false) }
    var overlayText by remember { mutableStateOf("") }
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
                            clipCount = project.clips.size,
                            mediaCount = project.mediaAssets.size
                        )
                    },
                    onCreateProject = {
                        projectName = ""
                        showCreateProjectDialog = true
                    },
                    onOpenMedia = onImportMedia,
                    onOpenProject = viewModel::openProject,
                    onRenameProject = { project ->
                        projectToRename = project
                        renameProjectName = project.name
                    },
                    onDeleteProject = { project -> projectToDelete = project }
                )
            } else {
                LumenEditorScreen(
                    project = activeProject!!,
                    isBusy = isBusy,
                    exportProgress = exportProgress,
                    onBack = viewModel::closeProject,
                    onImportMedia = onImportMedia,
                    onImportAudio = onImportAudio,
                    onImportImages = onImportImages,
                    onTrimClip = viewModel::trimClip,
                    onMoveClip = viewModel::moveClip,
                    onRemoveClip = viewModel::removeClip,
                    onUpdateClipEffects = viewModel::updateClipEffects,
                    onAddOverlay = {
                        overlayText = ""
                        showOverlayDialog = true
                    },
                    onDeleteOverlay = viewModel::deleteOverlay,
                    onDeleteAudioTrack = viewModel::deleteAudioTrack,
                    onUpdateAudioTrack = viewModel::updateAudioTrack,
                    onDeleteMediaAsset = viewModel::deleteMediaAsset,
                    onAddImageToTimeline = viewModel::addImageToTimeline,
                    onUpdateExportProfile = viewModel::updateExportProfile,
                    onCancelExport = viewModel::cancelExport,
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

    if (projectToRename != null) {
        val project = projectToRename!!
        AlertDialog(
            onDismissRequest = { projectToRename = null },
            title = { Text("Redenumește proiectul") },
            text = {
                TextField(
                    value = renameProjectName,
                    onValueChange = { renameProjectName = it },
                    label = { Text("Numele proiectului") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.renameProject(project.id, renameProjectName)
                        projectToRename = null
                    },
                    enabled = renameProjectName.isNotBlank() && !isBusy
                ) { Text("Salvează") }
            },
            dismissButton = {
                TextButton(onClick = { projectToRename = null }) { Text("Anulează") }
            }
        )
    }

    if (projectToDelete != null) {
        val project = projectToDelete!!
        AlertDialog(
            onDismissRequest = { projectToDelete = null },
            title = { Text("Ștergi proiectul?") },
            text = {
                Text("Proiectul „${project.name}” și datele lui de editare vor fi șterse. Fișierele video, audio și fotografiile originale nu vor fi șterse.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteProject(project.id)
                        projectToDelete = null
                    },
                    enabled = !isBusy
                ) { Text("Șterge proiectul") }
            },
            dismissButton = {
                TextButton(onClick = { projectToDelete = null }) { Text("Anulează") }
            }
        )
    }

    if (showOverlayDialog) {
        val projectId = activeProject?.id
        AlertDialog(
            onDismissRequest = { showOverlayDialog = false },
            title = { Text("Text pe video") },
            text = {
                TextField(
                    value = overlayText,
                    onValueChange = { overlayText = it },
                    label = { Text("Textul suprapus") },
                    maxLines = 3
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (projectId != null) {
                            val duration = activeProject?.clips?.sumOf { it.trimmedDurationMs } ?: 0L
                            viewModel.addOverlay(projectId, overlayText, 0L, duration)
                        }
                        showOverlayDialog = false
                    },
                    enabled = overlayText.isNotBlank()
                ) { Text("Adaugă") }
            },
            dismissButton = {
                TextButton(onClick = { showOverlayDialog = false }) { Text("Anulează") }
            }
        )
    }
}
