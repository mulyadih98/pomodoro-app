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

enum class ProjectStatus(val label: String) {
    ACTIVE("Aktif"),
    ON_HOLD("On Hold"),
    COMPLETED("Selesai")
}

enum class ProjectPriority(val label: String, val sortRank: Int) {
    HIGH("Tinggi", 0),
    MEDIUM("Sedang", 1),
    LOW("Rendah", 2)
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
data class ProjectItem(
    val id: String,
    val name: String,
    val colorHex: Long = 0xFFD84339,
    val status: ProjectStatus = ProjectStatus.ACTIVE,
    val priority: ProjectPriority = ProjectPriority.MEDIUM,
    val description: String = "",
    val deadlineMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Serializable
data class ProjectTemplate(
    val id: String,
    val name: String,
    val steps: List<String> = emptyList()
)

@Serializable
data class TaskItem(
    val id: String,
    val title: String,
    val projectId: String? = null,
    val stepOrder: Int = 0,
    val isAdHoc: Boolean = false,
    val isBlocked: Boolean = false,
    val blockedReason: String = "",
    val contextNote: String = "",
    val estimatedPomodoros: Int = 1,
    val completedPomodoros: Int = 0,
    val isCompleted: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Serializable
data class InterruptedContext(
    val previousTaskId: String,
    val previousTaskTitle: String,
    val previousProjectName: String? = null,
    val previousStepOrder: Int = 0,
    val bookmarkNote: String = "",
    val interruptedAtMillis: Long = System.currentTimeMillis()
)

@Serializable
data class SessionLog(
    val id: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val durationMinutes: Int,
    val projectId: String? = null,
    val projectName: String = "Umum",
    val taskTitle: String = "Fokus Umum",
    val isAdHoc: Boolean = false
)

enum class ReportPeriod(val label: String) {
    TODAY("Hari Ini"),
    WEEK("7 Hari"),
    ALL("Semua")
}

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
