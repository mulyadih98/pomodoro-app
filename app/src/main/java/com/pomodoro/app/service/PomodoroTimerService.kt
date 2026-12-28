package com.pomodoro.app.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.pomodoro.app.PomodoroApplication
import com.pomodoro.app.logic.PomodoroLogic
import com.pomodoro.app.model.PomodoroMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PomodoroTimerService : Service() {

    companion object {
        const val ACTION_START = "com.pomodoro.app.action.START"
        const val ACTION_PAUSE = "com.pomodoro.app.action.PAUSE"
        const val ACTION_RESET = "com.pomodoro.app.action.RESET"
        const val ACTION_SKIP = "com.pomodoro.app.action.SKIP"
        const val ACTION_SWITCH_MODE = "com.pomodoro.app.action.SWITCH_MODE"
        const val ACTION_SYNC_SETTINGS = "com.pomodoro.app.action.SYNC_SETTINGS"
        const val ACTION_STOP_ALARM = "com.pomodoro.app.action.STOP_ALARM"
        const val EXTRA_MODE = "extra_mode"

        fun sendAction(context: Context, action: String, mode: PomodoroMode? = null) {
            val intent = Intent(context, PomodoroTimerService::class.java).apply {
                this.action = action
                if (mode != null) {
                    putExtra(EXTRA_MODE, mode.name)
                }
            }
            if (action == ACTION_START) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.startService(intent)
            }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var notificationHelper: NotificationHelper
    private var timerJob: Job? = null
    private var endElapsedRealtime: Long = 0L

    private val repository by lazy {
        (application as PomodoroApplication).repository
    }

    override fun onCreate() {
        super.onCreate()
        notificationHelper = NotificationHelper(this)
        notificationHelper.ensureChannels()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startOrResumeTimer()
            ACTION_PAUSE -> pauseTimer()
            ACTION_RESET -> resetTimer()
            ACTION_SKIP -> skipPhase()
            ACTION_SWITCH_MODE -> {
                val modeName = intent.getStringExtra(EXTRA_MODE)
                val targetMode = PomodoroMode.entries.firstOrNull { it.name == modeName }
                if (targetMode != null) {
                    switchMode(targetMode)
                }
            }

            ACTION_SYNC_SETTINGS -> syncWithSettings()
            ACTION_STOP_ALARM -> AlarmPlayer.stop()
        }
        return START_NOT_STICKY
    }

    private fun startOrResumeTimer() {
        val current = TimerStateHolder.state.value
        if (current.isRunning && timerJob?.isActive == true) return

        val remaining = if (current.remainingMillis <= 0L) current.totalMillis else current.remainingMillis
        endElapsedRealtime = SystemClock.elapsedRealtime() + remaining

        TimerStateHolder.updateState {
            it.copy(remainingMillis = remaining, isRunning = true)
        }

        serviceScope.launch {
            val activeTaskTitle = repository.getActiveTask()?.title
            startAsForeground(
                mode = TimerStateHolder.state.value.mode,
                remainingMillis = remaining,
                isRunning = true,
                activeTaskTitle = activeTaskTitle
            )
            startCountdownLoop()
        }
    }

    private fun startCountdownLoop() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            var lastNotificationSecond = -1L
            while (isActive) {
                val remaining = (endElapsedRealtime - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                TimerStateHolder.updateState {
                    it.copy(remainingMillis = remaining, isRunning = remaining > 0L)
                }

                val displaySecond = (remaining + 999L) / 1000L
                if (displaySecond != lastNotificationSecond) {
                    lastNotificationSecond = displaySecond
                    val activeTaskTitle = repository.getActiveTask()?.title
                    val state = TimerStateHolder.state.value
                    val notification = notificationHelper.buildOngoingNotification(
                        mode = state.mode,
                        remainingMillis = remaining,
                        isRunning = true,
                        activeTaskTitle = activeTaskTitle
                    )
                    runCatching {
                        NotificationManagerCompat.from(this@PomodoroTimerService)
                            .notify(NotificationHelper.NOTIFICATION_ONGOING_ID, notification)
                    }
                }

                if (remaining <= 0L) {
                    onTimerCompleted()
                    break
                }

                delay(200L)
            }
        }
    }

    private suspend fun onTimerCompleted() {
        val current = TimerStateHolder.state.value
        val settings = repository.getSettings()
        val activeTask = repository.getActiveTask()

        val transition = PomodoroLogic.computeNextPhase(
            currentMode = current.mode,
            completedFocusSessions = current.completedFocusSessions,
            totalFocusSessionsToday = current.totalFocusSessionsToday,
            settings = settings,
            countsAsCompleted = true
        )

        if (transition.focusSessionCompleted) {
            repository.recordCompletedFocusSession(settings.focusMinutes)
        }

        notificationHelper.notifySessionComplete(
            finishedMode = current.mode,
            nextMode = transition.nextMode,
            activeTaskTitle = activeTask?.title,
            settings = settings
        )

        val nextState = PomodoroLogic.buildStateForMode(
            mode = transition.nextMode,
            settings = settings,
            completedFocusSessions = transition.completedFocusSessions,
            totalFocusSessionsToday = transition.totalFocusSessionsToday,
            isRunning = false
        )
        TimerStateHolder.setState(nextState)

        val shouldAutoStart = when (transition.nextMode) {
            PomodoroMode.FOCUS -> settings.autoStartFocus
            PomodoroMode.SHORT_BREAK, PomodoroMode.LONG_BREAK -> settings.autoStartBreaks
        }

        if (shouldAutoStart) {
            startOrResumeTimer()
        } else {
            stopForegroundAndSelf()
        }
    }

    private fun pauseTimer() {
        timerJob?.cancel()
        val remaining = if (endElapsedRealtime > 0L && TimerStateHolder.state.value.isRunning) {
            (endElapsedRealtime - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        } else {
            TimerStateHolder.state.value.remainingMillis
        }

        TimerStateHolder.updateState {
            it.copy(remainingMillis = remaining, isRunning = false)
        }
        stopForegroundAndSelf()
    }

    private fun resetTimer() {
        timerJob?.cancel()
        serviceScope.launch {
            val settings = repository.getSettings()
            val current = TimerStateHolder.state.value
            val duration = settings.durationMillisFor(current.mode)
            TimerStateHolder.updateState {
                it.copy(
                    remainingMillis = duration,
                    totalMillis = duration,
                    isRunning = false
                )
            }
            stopForegroundAndSelf()
        }
    }

    private fun skipPhase() {
        timerJob?.cancel()
        serviceScope.launch {
            val settings = repository.getSettings()
            val current = TimerStateHolder.state.value
            val transition = PomodoroLogic.computeNextPhase(
                currentMode = current.mode,
                completedFocusSessions = current.completedFocusSessions,
                totalFocusSessionsToday = current.totalFocusSessionsToday,
                settings = settings,
                countsAsCompleted = false
            )
            TimerStateHolder.setState(
                PomodoroLogic.buildStateForMode(
                    mode = transition.nextMode,
                    settings = settings,
                    completedFocusSessions = transition.completedFocusSessions,
                    totalFocusSessionsToday = transition.totalFocusSessionsToday,
                    isRunning = false
                )
            )
            stopForegroundAndSelf()
        }
    }

    private fun switchMode(mode: PomodoroMode) {
        timerJob?.cancel()
        serviceScope.launch {
            val settings = repository.getSettings()
            val current = TimerStateHolder.state.value
            TimerStateHolder.setState(
                PomodoroLogic.buildStateForMode(
                    mode = mode,
                    settings = settings,
                    completedFocusSessions = current.completedFocusSessions,
                    totalFocusSessionsToday = current.totalFocusSessionsToday,
                    isRunning = false
                )
            )
            stopForegroundAndSelf()
        }
    }

    private fun syncWithSettings() {
        serviceScope.launch {
            val settings = repository.getSettings()
            val current = TimerStateHolder.state.value
            if (current.isPristine) {
                val duration = settings.durationMillisFor(current.mode)
                TimerStateHolder.updateState {
                    it.copy(remainingMillis = duration, totalMillis = duration)
                }
            }
        }
    }

    private fun startAsForeground(
        mode: PomodoroMode,
        remainingMillis: Long,
        isRunning: Boolean,
        activeTaskTitle: String?
    ) {
        val notification = notificationHelper.buildOngoingNotification(
            mode = mode,
            remainingMillis = remainingMillis,
            isRunning = isRunning,
            activeTaskTitle = activeTaskTitle
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NotificationHelper.NOTIFICATION_ONGOING_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NotificationHelper.NOTIFICATION_ONGOING_ID, notification)
        }
    }

    private fun stopForegroundAndSelf() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        timerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }
}
