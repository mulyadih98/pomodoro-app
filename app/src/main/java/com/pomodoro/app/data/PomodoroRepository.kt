package com.pomodoro.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pomodoro.app.model.AlarmSound
import com.pomodoro.app.model.PomodoroSettings
import com.pomodoro.app.model.TaskItem
import com.pomodoro.app.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pomodoro_prefs")

class PomodoroRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val FOCUS_MINUTES = intPreferencesKey("focus_minutes")
        val SHORT_BREAK_MINUTES = intPreferencesKey("short_break_minutes")
        val LONG_BREAK_MINUTES = intPreferencesKey("long_break_minutes")
        val LONG_BREAK_INTERVAL = intPreferencesKey("long_break_interval")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val AUTO_START_BREAKS = booleanPreferencesKey("auto_start_breaks")
        val AUTO_START_FOCUS = booleanPreferencesKey("auto_start_focus")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ALARM_SOUND = stringPreferencesKey("alarm_sound")
        val TASKS_JSON = stringPreferencesKey("tasks_json")
        val ACTIVE_TASK_ID = stringPreferencesKey("active_task_id")
    }

    val settingsFlow: Flow<PomodoroSettings> = context.dataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME_MODE]
        val themeMode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.SYSTEM
        val soundName = prefs[Keys.ALARM_SOUND]
        val alarmSound = AlarmSound.entries.firstOrNull { it.name == soundName } ?: AlarmSound.BELL_CLASSIC
        PomodoroSettings(
            focusMinutes = prefs[Keys.FOCUS_MINUTES] ?: 25,
            shortBreakMinutes = prefs[Keys.SHORT_BREAK_MINUTES] ?: 5,
            longBreakMinutes = prefs[Keys.LONG_BREAK_MINUTES] ?: 15,
            longBreakInterval = prefs[Keys.LONG_BREAK_INTERVAL] ?: 4,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            autoStartBreaks = prefs[Keys.AUTO_START_BREAKS] ?: false,
            autoStartFocus = prefs[Keys.AUTO_START_FOCUS] ?: false,
            themeMode = themeMode,
            alarmSound = alarmSound
        )
    }

    val tasksFlow: Flow<List<TaskItem>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.TASKS_JSON] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<TaskItem>>(raw) }.getOrDefault(emptyList())
    }

    val activeTaskIdFlow: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_TASK_ID]?.takeIf { it.isNotBlank() }
    }

    suspend fun getSettings(): PomodoroSettings = settingsFlow.first()

    suspend fun getActiveTask(): TaskItem? {
        val activeId = activeTaskIdFlow.first() ?: return null
        return tasksFlow.first().firstOrNull { it.id == activeId }
    }

    suspend fun updateSettings(settings: PomodoroSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.FOCUS_MINUTES] = settings.focusMinutes.coerceIn(1, 120)
            prefs[Keys.SHORT_BREAK_MINUTES] = settings.shortBreakMinutes.coerceIn(1, 30)
            prefs[Keys.LONG_BREAK_MINUTES] = settings.longBreakMinutes.coerceIn(5, 60)
            prefs[Keys.LONG_BREAK_INTERVAL] = settings.longBreakInterval.coerceIn(2, 8)
            prefs[Keys.SOUND_ENABLED] = settings.soundEnabled
            prefs[Keys.VIBRATION_ENABLED] = settings.vibrationEnabled
            prefs[Keys.NOTIFICATIONS_ENABLED] = settings.notificationsEnabled
            prefs[Keys.AUTO_START_BREAKS] = settings.autoStartBreaks
            prefs[Keys.AUTO_START_FOCUS] = settings.autoStartFocus
            prefs[Keys.THEME_MODE] = settings.themeMode.name
            prefs[Keys.ALARM_SOUND] = settings.alarmSound.name
        }
    }

    suspend fun addTask(title: String, estimatedPomodoros: Int): TaskItem {
        val trimmed = title.trim()
        val newTask = TaskItem(
            id = UUID.randomUUID().toString(),
            title = trimmed,
            estimatedPomodoros = estimatedPomodoros.coerceIn(1, 12)
        )
        context.dataStore.edit { prefs ->
            val current = decodeTasks(prefs[Keys.TASKS_JSON])
            val updated = listOf(newTask) + current
            prefs[Keys.TASKS_JSON] = json.encodeToString(updated)
            if (prefs[Keys.ACTIVE_TASK_ID].isNullOrBlank()) {
                prefs[Keys.ACTIVE_TASK_ID] = newTask.id
            }
        }
        return newTask
    }

    suspend fun setActiveTask(taskId: String?) {
        context.dataStore.edit { prefs ->
            if (taskId.isNullOrBlank()) {
                prefs.remove(Keys.ACTIVE_TASK_ID)
            } else {
                prefs[Keys.ACTIVE_TASK_ID] = taskId
            }
        }
    }

    suspend fun toggleTaskCompleted(taskId: String) {
        context.dataStore.edit { prefs ->
            val current = decodeTasks(prefs[Keys.TASKS_JSON])
            val updated = current.map { task ->
                if (task.id == taskId) task.copy(isCompleted = !task.isCompleted) else task
            }
            prefs[Keys.TASKS_JSON] = json.encodeToString(updated)

            val toggled = updated.firstOrNull { it.id == taskId }
            if (toggled?.isCompleted == true && prefs[Keys.ACTIVE_TASK_ID] == taskId) {
                val nextIncomplete = updated.firstOrNull { !it.isCompleted }
                if (nextIncomplete != null) {
                    prefs[Keys.ACTIVE_TASK_ID] = nextIncomplete.id
                } else {
                    prefs.remove(Keys.ACTIVE_TASK_ID)
                }
            }
        }
    }

    suspend fun deleteTask(taskId: String) {
        context.dataStore.edit { prefs ->
            val current = decodeTasks(prefs[Keys.TASKS_JSON])
            val updated = current.filterNot { it.id == taskId }
            prefs[Keys.TASKS_JSON] = json.encodeToString(updated)
            if (prefs[Keys.ACTIVE_TASK_ID] == taskId) {
                val nextIncomplete = updated.firstOrNull { !it.isCompleted }
                if (nextIncomplete != null) {
                    prefs[Keys.ACTIVE_TASK_ID] = nextIncomplete.id
                } else {
                    prefs.remove(Keys.ACTIVE_TASK_ID)
                }
            }
        }
    }

    suspend fun clearCompletedTasks() {
        context.dataStore.edit { prefs ->
            val current = decodeTasks(prefs[Keys.TASKS_JSON])
            val updated = current.filterNot { it.isCompleted }
            prefs[Keys.TASKS_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun incrementActiveTaskPomodoro() {
        context.dataStore.edit { prefs ->
            val activeId = prefs[Keys.ACTIVE_TASK_ID] ?: return@edit
            val current = decodeTasks(prefs[Keys.TASKS_JSON])
            val updated = current.map { task ->
                if (task.id == activeId) {
                    task.copy(completedPomodoros = task.completedPomodoros + 1)
                } else {
                    task
                }
            }
            prefs[Keys.TASKS_JSON] = json.encodeToString(updated)
        }
    }

    private fun decodeTasks(raw: String?): List<TaskItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<TaskItem>>(raw) }.getOrDefault(emptyList())
    }
}
