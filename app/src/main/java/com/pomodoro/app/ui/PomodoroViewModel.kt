package com.pomodoro.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pomodoro.app.BuildConfig
import com.pomodoro.app.PomodoroApplication
import com.pomodoro.app.model.AlarmSound
import com.pomodoro.app.model.InterruptedContext
import com.pomodoro.app.model.PomodoroMode
import com.pomodoro.app.model.PomodoroSettings
import com.pomodoro.app.model.ProjectItem
import com.pomodoro.app.model.ProjectPriority
import com.pomodoro.app.model.ProjectTemplate
import com.pomodoro.app.model.SessionLog
import com.pomodoro.app.model.TaskItem
import com.pomodoro.app.model.ThemeMode
import com.pomodoro.app.model.TimerState
import com.pomodoro.app.service.AlarmPlayer
import com.pomodoro.app.service.PomodoroTimerService
import com.pomodoro.app.service.TimerStateHolder
import com.pomodoro.app.update.AppUpdater
import com.pomodoro.app.update.InstallLaunchResult
import com.pomodoro.app.update.ReleaseInfo
import com.pomodoro.app.update.UpdateCheckResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class PomodoroUiState(
    val timer: TimerState = TimerState(),
    val settings: PomodoroSettings = PomodoroSettings(),
    val projects: List<ProjectItem> = emptyList(),
    val templates: List<ProjectTemplate> = emptyList(),
    val tasks: List<TaskItem> = emptyList(),
    val activeTaskId: String? = null,
    val interruptedContext: InterruptedContext? = null,
    val sessionLogs: List<SessionLog> = emptyList()
) {
    val activeTask: TaskItem?
        get() = tasks.firstOrNull { it.id == activeTaskId && !it.isCompleted }
            ?: tasks.firstOrNull { it.id == activeTaskId }

    val activeProject: ProjectItem?
        get() = activeTask?.projectId?.let { pid -> projects.firstOrNull { it.id == pid } }
}

data class UpdateUiState(
    val isChecking: Boolean = false,
    val availableRelease: ReleaseInfo? = null,
    val downloadedApk: File? = null,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val statusMessage: String? = null,
    val showUpdateDialog: Boolean = false
)

class PomodoroViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = (application as PomodoroApplication).repository

    private val coreFlow = combine(
        TimerStateHolder.state,
        repository.settingsFlow,
        repository.projectsFlow,
        repository.templatesFlow,
        repository.tasksFlow
    ) { timer, settings, projects, templates, tasks ->
        CoreBundle(timer, settings, projects, templates, tasks)
    }

    val uiState: StateFlow<PomodoroUiState> = combine(
        coreFlow,
        repository.activeTaskIdFlow,
        repository.interruptedContextFlow,
        repository.sessionLogsFlow
    ) { core, activeTaskId, interruptedContext, sessionLogs ->
        PomodoroUiState(
            timer = core.timer,
            settings = core.settings,
            projects = core.projects,
            templates = core.templates,
            tasks = core.tasks,
            activeTaskId = activeTaskId,
            interruptedContext = interruptedContext,
            sessionLogs = sessionLogs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = PomodoroUiState()
    )

    val playingPreviewSound: StateFlow<AlarmSound?> = AlarmPlayer.playingSound

    private val _updateState = MutableStateFlow(UpdateUiState())
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    init {
        checkForUpdates(silent = true)
    }

    fun checkForUpdates(silent: Boolean = false) {
        if (_updateState.value.isChecking || _updateState.value.isDownloading) return
        viewModelScope.launch {
            _updateState.update {
                it.copy(
                    isChecking = true,
                    statusMessage = if (silent) it.statusMessage else "Memeriksa pembaruan..."
                )
            }
            when (val result = AppUpdater.checkForUpdate(BuildConfig.VERSION_NAME)) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            availableRelease = result.release,
                            downloadedApk = null,
                            statusMessage = "Tersedia versi baru: ${result.release.tagName}",
                            showUpdateDialog = true
                        )
                    }
                }

                UpdateCheckResult.UpToDate -> {
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            availableRelease = null,
                            statusMessage = if (silent) null else "Aplikasi sudah versi terbaru (v${BuildConfig.VERSION_NAME})"
                        )
                    }
                }

                UpdateCheckResult.NoReleasesYet -> {
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            statusMessage = if (silent) null else "Belum ada rilis di GitHub Releases"
                        )
                    }
                }

                is UpdateCheckResult.Error -> {
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            statusMessage = if (silent) null else "Gagal cek update: ${result.message}"
                        )
                    }
                }
            }
        }
    }

    fun downloadAndInstallUpdate() {
        val current = _updateState.value
        val existingFile = current.downloadedApk
        if (existingFile != null && existingFile.exists()) {
            launchUpdateInstaller(existingFile)
            return
        }

        val release = current.availableRelease ?: return
        if (current.isDownloading) return

        viewModelScope.launch {
            _updateState.update {
                it.copy(
                    isDownloading = true,
                    downloadProgress = 0f,
                    statusMessage = "Mengunduh ${release.tagName}..."
                )
            }
            val result = AppUpdater.downloadApk(appContext, release) { progress ->
                _updateState.update { it.copy(downloadProgress = progress) }
            }
            result.fold(
                onSuccess = { apkFile ->
                    _updateState.update {
                        it.copy(
                            isDownloading = false,
                            downloadProgress = 1f,
                            downloadedApk = apkFile,
                            statusMessage = "Unduhan selesai, membuka installer..."
                        )
                    }
                    launchUpdateInstaller(apkFile)
                },
                onFailure = { err ->
                    _updateState.update {
                        it.copy(
                            isDownloading = false,
                            statusMessage = "Gagal mengunduh: ${err.localizedMessage ?: "error"}"
                        )
                    }
                }
            )
        }
    }

    private fun launchUpdateInstaller(apkFile: File) {
        when (AppUpdater.launchInstaller(appContext, apkFile)) {
            InstallLaunchResult.LAUNCHED -> {
                _updateState.update { it.copy(showUpdateDialog = false) }
            }

            InstallLaunchResult.NEEDS_PERMISSION -> {
                _updateState.update {
                    it.copy(
                        statusMessage = "Aktifkan izin \"Install aplikasi tidak dikenal\", lalu ketuk Pasang Sekarang lagi."
                    )
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        if (_updateState.value.isDownloading) return
        _updateState.update { it.copy(showUpdateDialog = false) }
    }

    fun previewAlarmSound(sound: AlarmSound) {
        AlarmPlayer.togglePreview(appContext, sound)
    }

    fun stopAlarmPreview() {
        AlarmPlayer.stop()
    }

    fun startTimer() {
        PomodoroTimerService.sendAction(appContext, PomodoroTimerService.ACTION_START)
    }

    fun pauseTimer() {
        PomodoroTimerService.sendAction(appContext, PomodoroTimerService.ACTION_PAUSE)
    }

    fun resetTimer() {
        PomodoroTimerService.sendAction(appContext, PomodoroTimerService.ACTION_RESET)
    }

    fun skipPhase() {
        PomodoroTimerService.sendAction(appContext, PomodoroTimerService.ACTION_SKIP)
    }

    fun switchMode(mode: PomodoroMode) {
        PomodoroTimerService.sendAction(appContext, PomodoroTimerService.ACTION_SWITCH_MODE, mode)
    }

    fun addProject(
        name: String,
        colorHex: Long,
        priority: ProjectPriority = ProjectPriority.MEDIUM,
        description: String = "",
        deadlineMillis: Long? = null,
        templateSteps: List<String> = emptyList()
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addProject(
                name = name,
                colorHex = colorHex,
                priority = priority,
                description = description,
                deadlineMillis = deadlineMillis,
                templateSteps = templateSteps
            )
        }
    }

    fun updateProject(project: ProjectItem) {
        viewModelScope.launch {
            repository.updateProject(project)
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
        }
    }

    fun addTemplate(name: String, steps: List<String>) {
        viewModelScope.launch {
            repository.addTemplate(name, steps)
        }
    }

    fun deleteTemplate(templateId: String) {
        viewModelScope.launch {
            repository.deleteTemplate(templateId)
        }
    }

    fun updateTask(
        taskId: String,
        title: String,
        estimatedPomodoros: Int,
        isBlocked: Boolean,
        blockedReason: String,
        contextNote: String
    ) {
        viewModelScope.launch {
            repository.updateTask(
                taskId = taskId,
                title = title,
                estimatedPomodoros = estimatedPomodoros,
                isBlocked = isBlocked,
                blockedReason = blockedReason,
                contextNote = contextNote
            )
        }
    }

    fun moveProjectStep(taskId: String, moveUp: Boolean) {
        viewModelScope.launch {
            repository.moveProjectStep(taskId, moveUp)
        }
    }

    fun addTask(
        title: String,
        estimatedPomodoros: Int,
        projectId: String? = null,
        isAdHoc: Boolean = false
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addTask(
                title = title,
                estimatedPomodoros = estimatedPomodoros,
                projectId = projectId,
                isAdHoc = isAdHoc
            )
        }
    }

    fun switchToAdHoc(
        adHocTitle: String,
        adHocProjectId: String?,
        estimatedPomodoros: Int,
        bookmarkNote: String
    ) {
        if (adHocTitle.isBlank()) return
        viewModelScope.launch {
            repository.switchToAdHoc(
                adHocTitle = adHocTitle,
                adHocProjectId = adHocProjectId,
                estimatedPomodoros = estimatedPomodoros,
                bookmarkNote = bookmarkNote
            )
        }
    }

    fun resumeInterruptedContext() {
        viewModelScope.launch {
            repository.resumeInterruptedContext()
        }
    }

    fun dismissInterruptedContext() {
        viewModelScope.launch {
            repository.dismissInterruptedContext()
        }
    }

    fun updateTaskContextNote(taskId: String, note: String) {
        viewModelScope.launch {
            repository.updateTaskContextNote(taskId, note)
        }
    }

    fun selectActiveTask(taskId: String?) {
        viewModelScope.launch {
            repository.setActiveTask(taskId)
        }
    }

    fun toggleTaskCompleted(taskId: String) {
        viewModelScope.launch {
            repository.toggleTaskCompleted(taskId)
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
        }
    }

    fun clearCompletedTasks() {
        viewModelScope.launch {
            repository.clearCompletedTasks()
        }
    }

    fun updateSettings(transform: (PomodoroSettings) -> PomodoroSettings) {
        viewModelScope.launch {
            val updated = transform(uiState.value.settings)
            repository.updateSettings(updated)
            PomodoroTimerService.sendAction(appContext, PomodoroTimerService.ACTION_SYNC_SETTINGS)
        }
    }

    fun cycleThemeMode() {
        val next = when (uiState.value.settings.themeMode) {
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
        }
        updateSettings { it.copy(themeMode = next) }
    }

    private data class CoreBundle(
        val timer: TimerState,
        val settings: PomodoroSettings,
        val projects: List<ProjectItem>,
        val templates: List<ProjectTemplate>,
        val tasks: List<TaskItem>
    )
}
