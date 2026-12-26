package com.pomodoro.app

import android.app.Application
import com.pomodoro.app.data.PomodoroRepository
import com.pomodoro.app.logic.PomodoroLogic
import com.pomodoro.app.model.PomodoroMode
import com.pomodoro.app.service.NotificationHelper
import com.pomodoro.app.service.TimerStateHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PomodoroApplication : Application() {

    val repository: PomodoroRepository by lazy { PomodoroRepository(this) }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        NotificationHelper(this).ensureChannels()

        appScope.launch {
            val settings = repository.getSettings()
            if (TimerStateHolder.state.value.isPristine) {
                TimerStateHolder.setState(
                    PomodoroLogic.buildStateForMode(
                        mode = PomodoroMode.FOCUS,
                        settings = settings,
                        completedFocusSessions = 0,
                        totalFocusSessionsToday = 0,
                        isRunning = false
                    )
                )
            }
        }
    }
}
