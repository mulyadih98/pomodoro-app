package com.pomodoro.app.logic

import com.pomodoro.app.model.PomodoroMode
import com.pomodoro.app.model.PomodoroSettings
import com.pomodoro.app.model.TimerState

object PomodoroLogic {

    data class PhaseTransition(
        val nextMode: PomodoroMode,
        val completedFocusSessions: Int,
        val totalFocusSessionsToday: Int,
        val focusSessionCompleted: Boolean
    )

    /**
     * Computes the next Pomodoro phase when the current phase finishes or is skipped.
     */
    fun computeNextPhase(
        currentMode: PomodoroMode,
        completedFocusSessions: Int,
        totalFocusSessionsToday: Int,
        settings: PomodoroSettings,
        countsAsCompleted: Boolean
    ): PhaseTransition {
        val interval = settings.longBreakInterval.coerceAtLeast(1)
        return when (currentMode) {
            PomodoroMode.FOCUS -> {
                val newCompleted = if (countsAsCompleted) completedFocusSessions + 1 else completedFocusSessions
                val newTotalToday = if (countsAsCompleted) totalFocusSessionsToday + 1 else totalFocusSessionsToday
                val shouldTakeLongBreak = countsAsCompleted && newCompleted > 0 && (newCompleted % interval == 0)
                PhaseTransition(
                    nextMode = if (shouldTakeLongBreak) PomodoroMode.LONG_BREAK else PomodoroMode.SHORT_BREAK,
                    completedFocusSessions = newCompleted,
                    totalFocusSessionsToday = newTotalToday,
                    focusSessionCompleted = countsAsCompleted
                )
            }

            PomodoroMode.SHORT_BREAK -> {
                PhaseTransition(
                    nextMode = PomodoroMode.FOCUS,
                    completedFocusSessions = completedFocusSessions,
                    totalFocusSessionsToday = totalFocusSessionsToday,
                    focusSessionCompleted = false
                )
            }

            PomodoroMode.LONG_BREAK -> {
                PhaseTransition(
                    nextMode = PomodoroMode.FOCUS,
                    completedFocusSessions = 0,
                    totalFocusSessionsToday = totalFocusSessionsToday,
                    focusSessionCompleted = false
                )
            }
        }
    }

    fun buildStateForMode(
        mode: PomodoroMode,
        settings: PomodoroSettings,
        completedFocusSessions: Int,
        totalFocusSessionsToday: Int,
        isRunning: Boolean = false
    ): TimerState {
        val duration = settings.durationMillisFor(mode)
        return TimerState(
            mode = mode,
            remainingMillis = duration,
            totalMillis = duration,
            isRunning = isRunning,
            completedFocusSessions = completedFocusSessions,
            totalFocusSessionsToday = totalFocusSessionsToday
        )
    }

    /**
     * Formats milliseconds as MM:SS (rounding up partial seconds so 00:00 only shows when truly finished).
     */
    fun formatMillis(millis: Long): String {
        val clamped = millis.coerceAtLeast(0L)
        val totalSeconds = (clamped + 999L) / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format("%02d:%02d", minutes, seconds)
    }
}
