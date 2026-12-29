package com.pomodoro.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pomodoro.app.logic.ProjectReportLogic
import com.pomodoro.app.model.AlarmSound
import com.pomodoro.app.model.InterruptedContext
import com.pomodoro.app.model.PomodoroSettings
import com.pomodoro.app.model.ProjectItem
import com.pomodoro.app.model.ProjectPriority
import com.pomodoro.app.model.ProjectStatus
import com.pomodoro.app.model.ProjectTemplate
import com.pomodoro.app.model.SessionLog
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
        val PROJECTS_JSON = stringPreferencesKey("projects_json")
        val TEMPLATES_JSON = stringPreferencesKey("templates_json")
        val TASKS_JSON = stringPreferencesKey("tasks_json")
        val ACTIVE_TASK_ID = stringPreferencesKey("active_task_id")
        val INTERRUPTED_CONTEXT_JSON = stringPreferencesKey("interrupted_context_json")
        val SESSION_LOGS_JSON = stringPreferencesKey("session_logs_json")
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

    val projectsFlow: Flow<List<ProjectItem>> = context.dataStore.data.map { prefs ->
        decodeProjects(prefs[Keys.PROJECTS_JSON])
    }

    val templatesFlow: Flow<List<ProjectTemplate>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.TEMPLATES_JSON]
        if (raw == null) defaultTemplates() else decodeTemplates(raw)
    }

    val tasksFlow: Flow<List<TaskItem>> = context.dataStore.data.map { prefs ->
        decodeTasks(prefs[Keys.TASKS_JSON])
    }

    val activeTaskIdFlow: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_TASK_ID]?.takeIf { it.isNotBlank() }
    }

    val interruptedContextFlow: Flow<InterruptedContext?> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.INTERRUPTED_CONTEXT_JSON] ?: return@map null
        runCatching { json.decodeFromString<InterruptedContext>(raw) }.getOrNull()
    }

    val sessionLogsFlow: Flow<List<SessionLog>> = context.dataStore.data.map { prefs ->
        decodeSessionLogs(prefs[Keys.SESSION_LOGS_JSON])
    }

    suspend fun getSettings(): PomodoroSettings = settingsFlow.first()

    suspend fun getActiveTask(): TaskItem? {
        val activeId = activeTaskIdFlow.first() ?: return null
        return tasksFlow.first().firstOrNull { it.id == activeId }
    }

    suspend fun getProjects(): List<ProjectItem> = projectsFlow.first()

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

    suspend fun addProject(
        name: String,
        colorHex: Long,
        priority: ProjectPriority = ProjectPriority.MEDIUM,
        description: String = "",
        deadlineMillis: Long? = null,
        templateSteps: List<String> = emptyList()
    ): ProjectItem {
        val project = ProjectItem(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            colorHex = colorHex,
            status = ProjectStatus.ACTIVE,
            priority = priority,
            description = description.trim(),
            deadlineMillis = deadlineMillis
        )
        context.dataStore.edit { prefs ->
            val currentProjects = decodeProjects(prefs[Keys.PROJECTS_JSON])
            prefs[Keys.PROJECTS_JSON] = json.encodeToString(currentProjects + project)

            val cleanedSteps = templateSteps.map { it.trim() }.filter { it.isNotEmpty() }
            if (cleanedSteps.isNotEmpty()) {
                val currentTasks = decodeTasks(prefs[Keys.TASKS_JSON])
                val newTasks = cleanedSteps.mapIndexed { index, stepTitle ->
                    TaskItem(
                        id = UUID.randomUUID().toString(),
                        title = stepTitle,
                        projectId = project.id,
                        stepOrder = index + 1,
                        isAdHoc = false,
                        estimatedPomodoros = 1
                    )
                }
                prefs[Keys.TASKS_JSON] = json.encodeToString(currentTasks + newTasks)
                if (prefs[Keys.ACTIVE_TASK_ID].isNullOrBlank()) {
                    prefs[Keys.ACTIVE_TASK_ID] = newTasks.first().id
                }
            }
        }
        return project
    }

    suspend fun updateProject(updatedProject: ProjectItem) {
        context.dataStore.edit { prefs ->
            val current = decodeProjects(prefs[Keys.PROJECTS_JSON])
            val updated = current.map { if (it.id == updatedProject.id) updatedProject else it }
            prefs[Keys.PROJECTS_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun addTemplate(name: String, steps: List<String>) {
        val cleanedSteps = steps.map { it.trim() }.filter { it.isNotEmpty() }
        if (name.isBlank() || cleanedSteps.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.TEMPLATES_JSON]?.let { decodeTemplates(it) } ?: defaultTemplates()
            val newTemplate = ProjectTemplate(
                id = UUID.randomUUID().toString(),
                name = name.trim(),
                steps = cleanedSteps
            )
            prefs[Keys.TEMPLATES_JSON] = json.encodeToString(current + newTemplate)
        }
    }

    suspend fun deleteTemplate(templateId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.TEMPLATES_JSON]?.let { decodeTemplates(it) } ?: defaultTemplates()
            val updated = current.filterNot { it.id == templateId }
            prefs[Keys.TEMPLATES_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun updateTask(
        taskId: String,
        title: String,
        estimatedPomodoros: Int,
        isBlocked: Boolean,
        blockedReason: String,
        contextNote: String
    ) {
        if (title.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = decodeTasks(prefs[Keys.TASKS_JSON])
            val updated = current.map { task ->
                if (task.id == taskId) {
                    task.copy(
                        title = title.trim(),
                        estimatedPomodoros = estimatedPomodoros.coerceIn(1, 12),
                        isBlocked = isBlocked,
                        blockedReason = if (isBlocked) blockedReason.trim() else "",
                        contextNote = contextNote.trim()
                    )
                } else {
                    task
                }
            }
            prefs[Keys.TASKS_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun moveProjectStep(taskId: String, moveUp: Boolean) {
        context.dataStore.edit { prefs ->
            val current = decodeTasks(prefs[Keys.TASKS_JSON])
            val reordered = ProjectReportLogic.reorderProjectStep(current, taskId, moveUp)
            prefs[Keys.TASKS_JSON] = json.encodeToString(reordered)
        }
    }

    suspend fun deleteProject(projectId: String) {
        context.dataStore.edit { prefs ->
            val projects = decodeProjects(prefs[Keys.PROJECTS_JSON]).filterNot { it.id == projectId }
            prefs[Keys.PROJECTS_JSON] = json.encodeToString(projects)

            val tasks = decodeTasks(prefs[Keys.TASKS_JSON]).filterNot { it.projectId == projectId }
            prefs[Keys.TASKS_JSON] = json.encodeToString(tasks)

            val activeId = prefs[Keys.ACTIVE_TASK_ID]
            if (activeId != null && tasks.none { it.id == activeId }) {
                val next = tasks.firstOrNull { !it.isCompleted }
                if (next != null) {
                    prefs[Keys.ACTIVE_TASK_ID] = next.id
                } else {
                    prefs.remove(Keys.ACTIVE_TASK_ID)
                }
            }
        }
    }

    suspend fun addTask(
        title: String,
        estimatedPomodoros: Int,
        projectId: String? = null,
        isAdHoc: Boolean = false,
        setAsActive: Boolean = false
    ): TaskItem {
        var createdTask: TaskItem? = null
        context.dataStore.edit { prefs ->
            val current = decodeTasks(prefs[Keys.TASKS_JSON])
            val nextStepOrder = if (projectId != null && !isAdHoc) {
                (current.filter { it.projectId == projectId && !it.isAdHoc }
                    .maxOfOrNull { it.stepOrder } ?: 0) + 1
            } else {
                0
            }

            val newTask = TaskItem(
                id = UUID.randomUUID().toString(),
                title = title.trim(),
                projectId = projectId,
                stepOrder = nextStepOrder,
                isAdHoc = isAdHoc,
                estimatedPomodoros = estimatedPomodoros.coerceIn(1, 12)
            )
            createdTask = newTask

            val updated = current + newTask
            prefs[Keys.TASKS_JSON] = json.encodeToString(updated)
            if (setAsActive || prefs[Keys.ACTIVE_TASK_ID].isNullOrBlank()) {
                prefs[Keys.ACTIVE_TASK_ID] = newTask.id
            }
        }
        return createdTask!!
    }

    suspend fun switchToAdHoc(
        adHocTitle: String,
        adHocProjectId: String?,
        estimatedPomodoros: Int,
        bookmarkNote: String
    ) {
        context.dataStore.edit { prefs ->
            val currentTasks = decodeTasks(prefs[Keys.TASKS_JSON])
            val projects = decodeProjects(prefs[Keys.PROJECTS_JSON])
            val currentActiveId = prefs[Keys.ACTIVE_TASK_ID]
            val currentActiveTask = currentTasks.firstOrNull { it.id == currentActiveId }

            val cleanedNote = bookmarkNote.trim()
            val updatedTasksWithNote = if (currentActiveTask != null && cleanedNote.isNotEmpty()) {
                currentTasks.map { task ->
                    if (task.id == currentActiveTask.id) {
                        task.copy(contextNote = cleanedNote)
                    } else {
                        task
                    }
                }
            } else {
                currentTasks
            }

            if (currentActiveTask != null && !currentActiveTask.isCompleted) {
                val projectName = projects.firstOrNull { it.id == currentActiveTask.projectId }?.name
                val interrupted = InterruptedContext(
                    previousTaskId = currentActiveTask.id,
                    previousTaskTitle = currentActiveTask.title,
                    previousProjectName = projectName,
                    previousStepOrder = currentActiveTask.stepOrder,
                    bookmarkNote = cleanedNote.ifEmpty { currentActiveTask.contextNote }
                )
                prefs[Keys.INTERRUPTED_CONTEXT_JSON] = json.encodeToString(interrupted)
            }

            val adHocTask = TaskItem(
                id = UUID.randomUUID().toString(),
                title = adHocTitle.trim(),
                projectId = adHocProjectId,
                stepOrder = 0,
                isAdHoc = true,
                estimatedPomodoros = estimatedPomodoros.coerceIn(1, 12)
            )

            prefs[Keys.TASKS_JSON] = json.encodeToString(listOf(adHocTask) + updatedTasksWithNote)
            prefs[Keys.ACTIVE_TASK_ID] = adHocTask.id
        }
    }

    suspend fun resumeInterruptedContext() {
        context.dataStore.edit { prefs ->
            val raw = prefs[Keys.INTERRUPTED_CONTEXT_JSON] ?: return@edit
            val interrupted = runCatching { json.decodeFromString<InterruptedContext>(raw) }.getOrNull()
            if (interrupted != null) {
                val tasks = decodeTasks(prefs[Keys.TASKS_JSON])
                if (tasks.any { it.id == interrupted.previousTaskId }) {
                    prefs[Keys.ACTIVE_TASK_ID] = interrupted.previousTaskId
                }
            }
            prefs.remove(Keys.INTERRUPTED_CONTEXT_JSON)
        }
    }

    suspend fun dismissInterruptedContext() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.INTERRUPTED_CONTEXT_JSON)
        }
    }

    suspend fun updateTaskContextNote(taskId: String, note: String) {
        context.dataStore.edit { prefs ->
            val current = decodeTasks(prefs[Keys.TASKS_JSON])
            val updated = current.map { task ->
                if (task.id == taskId) task.copy(contextNote = note.trim()) else task
            }
            prefs[Keys.TASKS_JSON] = json.encodeToString(updated)
        }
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
                val nextInSameProject = if (toggled.projectId != null && !toggled.isAdHoc) {
                    updated
                        .filter { it.projectId == toggled.projectId && !it.isAdHoc && !it.isCompleted }
                        .minByOrNull { it.stepOrder }
                } else {
                    null
                }
                val fallback = nextInSameProject ?: updated.firstOrNull { !it.isCompleted }
                if (fallback != null) {
                    prefs[Keys.ACTIVE_TASK_ID] = fallback.id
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

    suspend fun recordCompletedFocusSession(durationMinutes: Int) {
        context.dataStore.edit { prefs ->
            val activeId = prefs[Keys.ACTIVE_TASK_ID]
            val currentTasks = decodeTasks(prefs[Keys.TASKS_JSON])
            val projects = decodeProjects(prefs[Keys.PROJECTS_JSON])
            val activeTask = currentTasks.firstOrNull { it.id == activeId }

            if (activeTask != null) {
                val updatedTasks = currentTasks.map { task ->
                    if (task.id == activeTask.id) {
                        task.copy(completedPomodoros = task.completedPomodoros + 1)
                    } else {
                        task
                    }
                }
                prefs[Keys.TASKS_JSON] = json.encodeToString(updatedTasks)
            }

            val projectName = projects.firstOrNull { it.id == activeTask?.projectId }?.name ?: "Umum"
            val newLog = SessionLog(
                id = UUID.randomUUID().toString(),
                timestampMillis = System.currentTimeMillis(),
                durationMinutes = durationMinutes.coerceAtLeast(1),
                projectId = activeTask?.projectId,
                projectName = projectName,
                taskTitle = activeTask?.title ?: "Fokus Umum",
                isAdHoc = activeTask?.isAdHoc ?: false
            )
            val currentLogs = decodeSessionLogs(prefs[Keys.SESSION_LOGS_JSON])
            val trimmedLogs = (listOf(newLog) + currentLogs).take(500)
            prefs[Keys.SESSION_LOGS_JSON] = json.encodeToString(trimmedLogs)
        }
    }

    private fun decodeProjects(raw: String?): List<ProjectItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<ProjectItem>>(raw) }.getOrDefault(emptyList())
    }

    private fun decodeTemplates(raw: String?): List<ProjectTemplate> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<ProjectTemplate>>(raw) }.getOrDefault(emptyList())
    }

    private fun defaultTemplates(): List<ProjectTemplate> = listOf(
        ProjectTemplate(
            id = "tpl_deploy",
            name = "Deploy / Update Aplikasi",
            steps = listOf(
                "Backup data & konfigurasi",
                "Build / tarik versi terbaru",
                "Terapkan update & migrasi",
                "Uji fungsionalitas utama",
                "Monitoring & konfirmasi user"
            )
        ),
        ProjectTemplate(
            id = "tpl_issue",
            name = "Troubleshooting Issue",
            steps = listOf(
                "Reproduksi masalah & kumpulkan log",
                "Identifikasi akar penyebab",
                "Terapkan perbaikan",
                "Verifikasi bersama user",
                "Catat dokumentasi singkat"
            )
        )
    )

    private fun decodeTasks(raw: String?): List<TaskItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<TaskItem>>(raw) }.getOrDefault(emptyList())
    }

    private fun decodeSessionLogs(raw: String?): List<SessionLog> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<SessionLog>>(raw) }.getOrDefault(emptyList())
    }
}
