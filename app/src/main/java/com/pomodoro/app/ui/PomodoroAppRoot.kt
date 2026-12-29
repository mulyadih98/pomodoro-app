package com.pomodoro.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pomodoro.app.model.ThemeMode
import com.pomodoro.app.ui.screens.ReportScreen
import com.pomodoro.app.ui.screens.SettingsScreen
import com.pomodoro.app.ui.screens.TasksScreen
import com.pomodoro.app.ui.screens.TimerScreen
import com.pomodoro.app.ui.theme.PomodoroTheme

private enum class AppTab(val label: String, val icon: ImageVector) {
    TIMER("Timer", Icons.Rounded.Timer),
    TASKS("Project", Icons.Rounded.Checklist),
    REPORT("Laporan", Icons.Rounded.Assessment),
    SETTINGS("Pengaturan", Icons.Rounded.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PomodoroAppRoot(viewModel: PomodoroViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playingPreviewSound by viewModel.playingPreviewSound.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(AppTab.TIMER) }

    PomodoroTheme(themeMode = uiState.settings.themeMode) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = when (currentTab) {
                                AppTab.TIMER -> "Pomodoro Focus"
                                AppTab.TASKS -> "Project & Step"
                                AppTab.REPORT -> "Laporan Fokus"
                                AppTab.SETTINGS -> "Pengaturan"
                            },
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    actions = {
                        val themeIcon = when (uiState.settings.themeMode) {
                            ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                            ThemeMode.LIGHT -> Icons.Rounded.LightMode
                            ThemeMode.DARK -> Icons.Rounded.DarkMode
                        }
                        IconButton(onClick = viewModel::cycleThemeMode) {
                            Icon(
                                imageVector = themeIcon,
                                contentDescription = "Ganti Tema (${uiState.settings.themeMode.label})"
                            )
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    AppTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = currentTab == tab,
                            onClick = { currentTab = tab },
                            icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            val contentModifier = Modifier.padding(innerPadding)
            when (currentTab) {
                AppTab.TIMER -> TimerScreen(
                    uiState = uiState,
                    onStart = viewModel::startTimer,
                    onPause = viewModel::pauseTimer,
                    onReset = viewModel::resetTimer,
                    onSkip = viewModel::skipPhase,
                    onSwitchMode = viewModel::switchMode,
                    onOpenTasks = { currentTab = AppTab.TASKS },
                    onSwitchToAdHoc = viewModel::switchToAdHoc,
                    onResumeInterrupted = viewModel::resumeInterruptedContext,
                    onDismissInterrupted = viewModel::dismissInterruptedContext,
                    modifier = contentModifier
                )

                AppTab.TASKS -> TasksScreen(
                    projects = uiState.projects,
                    templates = uiState.templates,
                    tasks = uiState.tasks,
                    sessionLogs = uiState.sessionLogs,
                    activeTaskId = uiState.activeTaskId,
                    onAddProject = viewModel::addProject,
                    onUpdateProject = viewModel::updateProject,
                    onDeleteProject = viewModel::deleteProject,
                    onAddTemplate = viewModel::addTemplate,
                    onDeleteTemplate = viewModel::deleteTemplate,
                    onAddTask = viewModel::addTask,
                    onUpdateTask = viewModel::updateTask,
                    onMoveStep = viewModel::moveProjectStep,
                    onSelectTask = viewModel::selectActiveTask,
                    onToggleCompleted = viewModel::toggleTaskCompleted,
                    onDeleteTask = viewModel::deleteTask,
                    onClearCompleted = viewModel::clearCompletedTasks,
                    modifier = contentModifier
                )

                AppTab.REPORT -> ReportScreen(
                    projects = uiState.projects,
                    tasks = uiState.tasks,
                    sessionLogs = uiState.sessionLogs,
                    modifier = contentModifier
                )

                AppTab.SETTINGS -> SettingsScreen(
                    settings = uiState.settings,
                    playingPreviewSound = playingPreviewSound,
                    updateState = updateState,
                    onUpdateSettings = viewModel::updateSettings,
                    onPreviewSound = viewModel::previewAlarmSound,
                    onStopPreview = viewModel::stopAlarmPreview,
                    onCheckUpdates = { viewModel.checkForUpdates(silent = false) },
                    onInstallUpdate = viewModel::downloadAndInstallUpdate,
                    modifier = contentModifier
                )
            }
        }

        val release = updateState.availableRelease
        if (updateState.showUpdateDialog && release != null) {
            AlertDialog(
                onDismissRequest = viewModel::dismissUpdateDialog,
                title = { Text("Pembaruan Tersedia (${release.tagName})") },
                text = {
                    Column {
                        Text(
                            text = release.releaseNotes,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        val statusMsg = updateState.statusMessage
                        if (updateState.isDownloading) {
                            Spacer(modifier = Modifier.height(14.dp))
                            LinearProgressIndicator(
                                progress = { updateState.downloadProgress },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Mengunduh... ${(updateState.downloadProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else if (!statusMsg.isNullOrBlank() && updateState.downloadedApk != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = statusMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = viewModel::downloadAndInstallUpdate,
                        enabled = !updateState.isDownloading
                    ) {
                        Text(
                            if (updateState.downloadedApk != null) "Pasang Sekarang" else "Unduh & Update"
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = viewModel::dismissUpdateDialog,
                        enabled = !updateState.isDownloading
                    ) {
                        Text("Nanti")
                    }
                }
            )
        }
    }
}
