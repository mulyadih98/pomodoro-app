package com.pomodoro.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pomodoro.app.PomodoroApplication
import com.pomodoro.app.model.AlarmSound
import com.pomodoro.app.model.PomodoroMode
import com.pomodoro.app.model.PomodoroSettings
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
    val tasks: List<TaskItem> = emptyList(),
    val activeTaskId: String? = null
) {
    val activeTask: TaskItem?
        get() = tasks.firstOrNull { it.id == activeTaskId && !it.isCompleted }
            ?: tasks.firstOrNull { it.id == activeTaskId }
}

class PomodoroViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = (application as PomodoroApplication).repository

    val uiState: StateFlow<PomodoroUiState> = combine(
        TimerStateHolder.state,
        repository.settingsFlow,
        repository.tasksFlow,
        repository.activeTaskIdFlow
    ) { timer, settings, tasks, activeTaskId ->
        PomodoroUiState(
            timer = timer,
            settings = settings,
            tasks = tasks,
            activeTaskId = activeTaskId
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

    fun addTask(title: String, estimatedPomodoros: Int) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addTask(title, estimatedPomodoros)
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
}
