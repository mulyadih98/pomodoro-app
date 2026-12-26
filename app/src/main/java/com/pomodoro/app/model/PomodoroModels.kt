package com.pomodoro.app.model

import kotlinx.serialization.Serializable

enum class PomodoroMode(val label: String) {
    FOCUS("Fokus"),
    SHORT_BREAK("Istirahat Pendek"),
    LONG_BREAK("Istirahat Panjang")
}

enum class ThemeMode(val label: String) {
    SYSTEM("Ikuti Sistem"),
    LIGHT("Terang"),
    DARK("Gelap")
}

enum class AlarmSound(val label: String, val durationLabel: String) {
    BELL_CLASSIC("Lonceng Klasik", "4,8 dtk"),
    MORNING_CHIME("Nada Pagi", "5,0 dtk"),
    DIGITAL("Alarm Digital", "4,6 dtk"),
    ZEN_GONG("Gong Zen", "5,5 dtk"),
    FOCUS_MELODY("Melodi Fokus", "5,2 dtk"),
    SYSTEM_ALARM("Alarm Sistem HP", "6,0 dtk")
}

@Serializable
data class PomodoroSettings(
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val longBreakInterval: Int = 4,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val autoStartBreaks: Boolean = false,
    val autoStartFocus: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val alarmSound: AlarmSound = AlarmSound.BELL_CLASSIC
) {
    fun durationMillisFor(mode: PomodoroMode): Long {
        val minutes = when (mode) {
            PomodoroMode.FOCUS -> focusMinutes
            PomodoroMode.SHORT_BREAK -> shortBreakMinutes
            PomodoroMode.LONG_BREAK -> longBreakMinutes
        }
        return minutes.coerceAtLeast(1) * 60_000L
    }
}

@Serializable
data class TaskItem(
    val id: String,
    val title: String,
    val estimatedPomodoros: Int = 1,
    val completedPomodoros: Int = 0,
    val isCompleted: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class TimerState(
    val mode: PomodoroMode = PomodoroMode.FOCUS,
    val remainingMillis: Long = 25 * 60_000L,
    val totalMillis: Long = 25 * 60_000L,
    val isRunning: Boolean = false,
    val completedFocusSessions: Int = 0,
    val totalFocusSessionsToday: Int = 0
) {
    val progress: Float
        get() = if (totalMillis <= 0L) 0f else {
            (remainingMillis.toFloat() / totalMillis.toFloat()).coerceIn(0f, 1f)
        }

    val isPristine: Boolean
        get() = !isRunning && remainingMillis == totalMillis
}
