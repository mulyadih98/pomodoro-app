package com.pomodoro.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pomodoro.app.PomodoroApplication
import com.pomodoro.app.model.AlarmSound
import com.pomodoro.app.model.InterruptedContext
import com.pomodoro.app.model.PomodoroMode
import com.pomodoro.app.model.PomodoroSettings
import com.pomodoro.app.model.ProjectItem
import com.pomodoro.app.model.SessionLog
import com.pomodoro.app.model.TaskItem
import com.pomodoro.app.model.ThemeMode
import com.pomodoro.app.model.TimerState
import com.pomodoro.app.service.AlarmPlayer
import com.pomodoro.app.service.PomodoroTimerService
import com.pomodoro.app.service.TimerStateHolder
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PomodoroUiState(
    val timer: TimerState = TimerState(),
    val settings: PomodoroSettings = PomodoroSettings(),
    val projects: List<ProjectItem> = emptyList(),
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

class PomodoroViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = (application as PomodoroApplication).repository

    private val coreFlow = combine(
        TimerStateHolder.state,
        repository.settingsFlow,
        repository.projectsFlow,
        repository.tasksFlow
    ) { timer, settings, projects, tasks ->
        Quad(timer, settings, projects, tasks)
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

    fun addProject(name: String, colorHex: Long) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addProject(name, colorHex)
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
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

    private data class Quad(
        val timer: TimerState,
        val settings: PomodoroSettings,
        val projects: List<ProjectItem>,
        val tasks: List<TaskItem>
    )
}
