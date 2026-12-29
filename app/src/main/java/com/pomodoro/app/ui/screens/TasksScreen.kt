package com.pomodoro.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pomodoro.app.logic.ProjectReportLogic
import com.pomodoro.app.model.ProjectItem
import com.pomodoro.app.model.ProjectPriority
import com.pomodoro.app.model.ProjectStatus
import com.pomodoro.app.model.ProjectTemplate
import com.pomodoro.app.model.SessionLog
import com.pomodoro.app.model.TaskItem

private const val FILTER_DASHBOARD = "__DASHBOARD__"
private const val FILTER_ALL = "__ALL__"
private const val FILTER_ADHOC = "__ADHOC__"

@Composable
fun TasksScreen(
    projects: List<ProjectItem>,
    templates: List<ProjectTemplate>,
    tasks: List<TaskItem>,
    sessionLogs: List<SessionLog>,
    activeTaskId: String?,
    onAddProject: (
        name: String,
        colorHex: Long,
        priority: ProjectPriority,
        description: String,
        deadlineMillis: Long?,
        templateSteps: List<String>
    ) -> Unit,
    onUpdateProject: (ProjectItem) -> Unit,
    onDeleteProject: (String) -> Unit,
    onAddTemplate: (name: String, steps: List<String>) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onAddTask: (title: String, estimatedPomodoros: Int, projectId: String?, isAdHoc: Boolean) -> Unit,
    onUpdateTask: (
        taskId: String,
        title: String,
        estimatedPomodoros: Int,
        isBlocked: Boolean,
        blockedReason: String,
        contextNote: String
    ) -> Unit,
    onMoveStep: (taskId: String, moveUp: Boolean) -> Unit,
    onSelectTask: (String) -> Unit,
    onToggleCompleted: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onClearCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(FILTER_DASHBOARD) }
    var dashboardStatusFilter by remember { mutableStateOf<ProjectStatus?>(ProjectStatus.ACTIVE) }
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var showProjectFormDialog by remember { mutableStateOf(false) }
    var editingProject by remember { mutableStateOf<ProjectItem?>(null) }
    var showTemplatesDialog by remember { mutableStateOf(false) }
    var skippedStepWarning by remember { mutableStateOf<Pair<TaskItem, TaskItem>?>(null) }
    var editingTask by remember { mutableStateOf<TaskItem?>(null) }
    var deletingProject by remember { mutableStateOf<ProjectItem?>(null) }

    val selectedProject = projects.firstOrNull { it.id == selectedFilter }
    if (selectedFilter !in listOf(FILTER_DASHBOARD, FILTER_ALL, FILTER_ADHOC) && selectedProject == null) {
        selectedFilter = FILTER_DASHBOARD
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Navigation Filter Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selectedFilter == FILTER_DASHBOARD,
                    onClick = { selectedFilter = FILTER_DASHBOARD },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Dashboard,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Dashboard") }
                )
                FilterChip(
                    selected = selectedFilter == FILTER_ALL,
                    onClick = { selectedFilter = FILTER_ALL },
                    label = { Text("Semua (${tasks.count { !it.isCompleted }})") }
                )
                FilterChip(
                    selected = selectedFilter == FILTER_ADHOC,
                    onClick = { selectedFilter = FILTER_ADHOC },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Ad-Hoc") }
                )
                projects.forEach { project ->
                    FilterChip(
                        selected = selectedFilter == project.id,
                        onClick = { selectedFilter = project.id },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(project.colorHex))
                            )
                        },
                        label = { Text(project.name) }
                    )
                }
                FilterChip(
                    selected = false,
                    onClick = {
                        editingProject = null
                        showProjectFormDialog = true
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Project") }
                )
                FilterChip(
                    selected = false,
                    onClick = { showTemplatesDialog = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.LibraryBooks,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Template") }
                )
            }

            if (selectedFilter == FILTER_DASHBOARD) {
                ProjectDashboardView(
                    projects = projects,
                    tasks = tasks,
                    sessionLogs = sessionLogs,
                    statusFilter = dashboardStatusFilter,
                    onStatusFilterChange = { dashboardStatusFilter = it },
                    onOpenProject = { selectedFilter = it.id },
                    onEditProject = {
                        editingProject = it
                        showProjectFormDialog = true
                    },
                    onCreateProjectClick = {
                        editingProject = null
                        showProjectFormDialog = true
                    }
                )
            } else {
                TaskListView(
                    projects = projects,
                    tasks = tasks,
                    selectedFilter = selectedFilter,
                    selectedProject = selectedProject,
                    activeTaskId = activeTaskId,
                    onEditProject = {
                        editingProject = it
                        showProjectFormDialog = true
                    },
                    onDeleteProjectRequest = { deletingProject = it },
                    onSelectTask = onSelectTask,
                    onToggleCompleted = { task ->
                        val missingPrior = ProjectReportLogic.findMissingPriorStep(task, tasks)
                        if (missingPrior != null) {
                            skippedStepWarning = task to missingPrior
                        } else {
                            onToggleCompleted(task.id)
                        }
                    },
                    onEditTask = { editingTask = it },
                    onMoveStep = onMoveStep,
                    onDeleteTask = onDeleteTask,
                    onClearCompleted = onClearCompleted
                )
            }
        }

        FloatingActionButton(
            onClick = {
                if (selectedFilter == FILTER_DASHBOARD) {
                    editingProject = null
                    showProjectFormDialog = true
                } else {
                    showAddTaskDialog = true
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = if (selectedFilter == FILTER_DASHBOARD) "Tambah Project" else "Tambah Step atau Tugas"
            )
        }
    }

    if (showProjectFormDialog) {
        ProjectFormDialog(
            existingProject = editingProject,
            templates = templates,
            onDismiss = {
                showProjectFormDialog = false
                editingProject = null
            },
            onCreate = { name, colorHex, priority, desc, deadline, tplSteps ->
                onAddProject(name, colorHex, priority, desc, deadline, tplSteps)
                showProjectFormDialog = false
            },
            onUpdate = { updated ->
                onUpdateProject(updated)
                showProjectFormDialog = false
                editingProject = null
            }
        )
    }

    if (showTemplatesDialog) {
        TemplatesManagerDialog(
            templates = templates,
            onAddTemplate = onAddTemplate,
            onDeleteTemplate = onDeleteTemplate,
            onDismiss = { showTemplatesDialog = false }
        )
    }

    if (showAddTaskDialog) {
        AddTaskDialog(
            projects = projects,
            defaultProjectId = selectedProject?.id,
            defaultAdHoc = selectedFilter == FILTER_ADHOC,
            onDismiss = { showAddTaskDialog = false },
            onConfirm = { title, estimate, projectId, isAdHoc ->
                onAddTask(title, estimate, projectId, isAdHoc)
                showAddTaskDialog = false
            }
        )
    }

    skippedStepWarning?.let { (targetTask, missingStep) ->
        AlertDialog(
            onDismissRequest = { skippedStepWarning = null },
            title = { Text("Step Sebelumnya Belum Selesai") },
            text = {
                Text(
                    "Step ${missingStep.stepOrder} (\"${missingStep.title}\") masih belum dicentang. " +
                        "Apakah Anda yakin ingin menandai Step ${targetTask.stepOrder} selesai lebih dulu?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onToggleCompleted(targetTask.id)
                        skippedStepWarning = null
                    }
                ) {
                    Text("Tetap Tandai Selesai")
                }
            },
            dismissButton = {
                TextButton(onClick = { skippedStepWarning = null }) {
                    Text("Batal")
                }
            }
        )
    }

    editingTask?.let { task ->
        EditTaskDialog(
            task = task,
            onDismiss = { editingTask = null },
            onSave = { title, est, blocked, reason, note ->
                onUpdateTask(task.id, title, est, blocked, reason, note)
                editingTask = null
            }
        )
    }

    deletingProject?.let { project ->
        AlertDialog(
            onDismissRequest = { deletingProject = null },
            title = { Text("Hapus Project?") },
            text = {
                Text("Project \"${project.name}\" beserta semua step di dalamnya akan dihapus.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProject(project.id)
                        deletingProject = null
                    }
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingProject = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun ProjectDashboardView(
    projects: List<ProjectItem>,
    tasks: List<TaskItem>,
    sessionLogs: List<SessionLog>,
    statusFilter: ProjectStatus?,
    onStatusFilterChange: (ProjectStatus?) -> Unit,
    onOpenProject: (ProjectItem) -> Unit,
    onEditProject: (ProjectItem) -> Unit,
    onCreateProjectClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Status filter row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProjectStatus.entries.forEach { status ->
                val count = projects.count { it.status == status }
                FilterChip(
                    selected = statusFilter == status,
                    onClick = { onStatusFilterChange(status) },
                    label = { Text("${status.label} ($count)") }
                )
            }
            FilterChip(
                selected = statusFilter == null,
                onClick = { onStatusFilterChange(null) },
                label = { Text("Semua (${projects.size})") }
            )
        }

        val visibleProjects = projects
            .filter { statusFilter == null || it.status == statusFilter }
            .sortedWith(
                compareBy<ProjectItem> { it.priority.sortRank }
                    .thenBy { it.deadlineMillis ?: Long.MAX_VALUE }
                    .thenByDescending { it.createdAtMillis }
            )

        if (visibleProjects.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (projects.isEmpty()) "Belum ada Project" else "Tidak ada project di status ini",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Buat Project baru (bisa langsung dari Template) untuk memantau prioritas, deadline, dan step berurutan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (projects.isEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    TextButton(onClick = onCreateProjectClick) {
                        Text("+ Buat Project Pertama")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(visibleProjects, key = { it.id }) { project ->
                    val projectSteps = tasks.filter { it.projectId == project.id && !it.isAdHoc }
                    val completedSteps = projectSteps.count { it.isCompleted }
                    val totalSteps = projectSteps.size
                    val blockedCount = projectSteps.count { !it.isCompleted && it.isBlocked }
                    val nextStepId = ProjectReportLogic.findNextStepId(project.id, tasks)
                    val nextStep = projectSteps.firstOrNull { it.id == nextStepId }
                    val totalMinutes = sessionLogs
                        .filter { it.projectId == project.id }
                        .sumOf { it.durationMinutes }
                    val deadlineInfo = ProjectReportLogic.computeDeadlineInfo(project.deadlineMillis)

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenProject(project) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(project.colorHex))
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = project.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onEditProject(project) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit Project",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // Status, Priority, Deadline Badges
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SmallBadge(
                                    text = project.status.label,
                                    containerColor = when (project.status) {
                                        ProjectStatus.ACTIVE -> MaterialTheme.colorScheme.secondaryContainer
                                        ProjectStatus.ON_HOLD -> MaterialTheme.colorScheme.tertiaryContainer
                                        ProjectStatus.COMPLETED -> MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    contentColor = when (project.status) {
                                        ProjectStatus.ACTIVE -> MaterialTheme.colorScheme.onSecondaryContainer
                                        ProjectStatus.ON_HOLD -> MaterialTheme.colorScheme.onTertiaryContainer
                                        ProjectStatus.COMPLETED -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                SmallBadge(
                                    text = "Prioritas ${project.priority.label}",
                                    containerColor = when (project.priority) {
                                        ProjectPriority.HIGH -> MaterialTheme.colorScheme.errorContainer
                                        ProjectPriority.MEDIUM -> MaterialTheme.colorScheme.primaryContainer
                                        ProjectPriority.LOW -> MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    contentColor = when (project.priority) {
                                        ProjectPriority.HIGH -> MaterialTheme.colorScheme.onErrorContainer
                                        ProjectPriority.MEDIUM -> MaterialTheme.colorScheme.onPrimaryContainer
                                        ProjectPriority.LOW -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                if (deadlineInfo != null) {
                                    SmallBadge(
                                        text = deadlineInfo.label,
                                        containerColor = if (deadlineInfo.isOverdue) {
                                            MaterialTheme.colorScheme.error
                                        } else if (deadlineInfo.isUrgent) {
                                            MaterialTheme.colorScheme.errorContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        contentColor = if (deadlineInfo.isOverdue) {
                                            MaterialTheme.colorScheme.onError
                                        } else if (deadlineInfo.isUrgent) {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }

                            if (project.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = project.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            if (totalSteps > 0) {
                                LinearProgressIndicator(
                                    progress = { completedSteps.toFloat() / totalSteps.toFloat() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = Color(project.colorHex)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when {
                                        nextStep != null -> "Next: Step ${nextStep.stepOrder} — ${nextStep.title}"
                                        totalSteps > 0 -> "Semua $totalSteps step selesai!"
                                        else -> "Belum ada step"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "$completedSteps/$totalSteps • ${ProjectReportLogic.formatMinutes(totalMinutes)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            if (blockedCount > 0) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "⚠ $blockedCount step sedang tertahan (blocked)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskListView(
    projects: List<ProjectItem>,
    tasks: List<TaskItem>,
    selectedFilter: String,
    selectedProject: ProjectItem?,
    activeTaskId: String?,
    onEditProject: (ProjectItem) -> Unit,
    onDeleteProjectRequest: (ProjectItem) -> Unit,
    onSelectTask: (String) -> Unit,
    onToggleCompleted: (TaskItem) -> Unit,
    onEditTask: (TaskItem) -> Unit,
    onMoveStep: (taskId: String, moveUp: Boolean) -> Unit,
    onDeleteTask: (String) -> Unit,
    onClearCompleted: () -> Unit
) {
    val filteredTasks = when (selectedFilter) {
        FILTER_ALL -> tasks
        FILTER_ADHOC -> tasks.filter { it.isAdHoc }
        else -> tasks.filter { it.projectId == selectedFilter }
    }

    val sortedTasks = filteredTasks.sortedWith(
        compareBy<TaskItem> { it.isCompleted }
            .thenByDescending { it.isAdHoc }
            .thenBy { if (it.stepOrder > 0) it.stepOrder else Int.MAX_VALUE }
            .thenByDescending { it.createdAtMillis }
    )

    val sequentialIdsInProject = if (selectedProject != null) {
        tasks
            .filter { it.projectId == selectedProject.id && !it.isAdHoc && it.stepOrder > 0 }
            .sortedBy { it.stepOrder }
            .map { it.id }
    } else {
        emptyList()
    }

    val hasCompletedTasks = filteredTasks.any { it.isCompleted }

    Column(modifier = Modifier.fillMaxSize()) {
        // Selected Project Rich Header
        if (selectedProject != null) {
            val projectSteps = tasks.filter { it.projectId == selectedProject.id && !it.isAdHoc }
            val completedSteps = projectSteps.count { it.isCompleted }
            val totalSteps = projectSteps.size
            val nextStepId = ProjectReportLogic.findNextStepId(selectedProject.id, tasks)
            val nextStep = projectSteps.firstOrNull { it.id == nextStepId }
            val deadlineInfo = ProjectReportLogic.computeDeadlineInfo(selectedProject.deadlineMillis)

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(selectedProject.colorHex).copy(alpha = 0.12f)
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(selectedProject.colorHex))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = selectedProject.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onEditProject(selectedProject) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit Project",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { onDeleteProjectRequest(selectedProject) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Hapus Project",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallBadge(
                            text = selectedProject.status.label,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        SmallBadge(
                            text = "Prioritas ${selectedProject.priority.label}",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (deadlineInfo != null) {
                            SmallBadge(
                                text = deadlineInfo.label,
                                containerColor = if (deadlineInfo.isOverdue) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                contentColor = if (deadlineInfo.isOverdue) {
                                    MaterialTheme.colorScheme.onError
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }

                    if (selectedProject.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = selectedProject.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (totalSteps > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { completedSteps.toFloat() / totalSteps.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = Color(selectedProject.colorHex)
                        )
                    }
                    if (nextStep != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Progres $completedSteps/$totalSteps • Berikutnya: Step ${nextStep.stepOrder} (${nextStep.title})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (sortedTasks.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (selectedProject != null) "Belum ada step di ${selectedProject.name}" else "Belum ada tugas",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Tekan tombol + untuk menambah step berurutan atau tugas ad-hoc.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ketuk tugas untuk fokus di Timer",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (hasCompletedTasks) {
                            TextButton(onClick = onClearCompleted) {
                                Text("Hapus Selesai")
                            }
                        }
                    }
                }

                items(sortedTasks, key = { it.id }) { task ->
                    val project = projects.firstOrNull { it.id == task.projectId }
                    val isActive = task.id == activeTaskId && !task.isCompleted
                    val isNextStep = task.projectId != null &&
                        !task.isAdHoc &&
                        ProjectReportLogic.findNextStepId(task.projectId, tasks) == task.id

                    val seqIdx = sequentialIdsInProject.indexOf(task.id)
                    val canMoveUp = selectedProject != null && seqIdx > 0
                    val canMoveDown = selectedProject != null && seqIdx in 0 until (sequentialIdsInProject.size - 1)

                    TaskCard(
                        task = task,
                        project = project,
                        isActive = isActive,
                        isNextStep = isNextStep,
                        canMoveUp = canMoveUp,
                        canMoveDown = canMoveDown,
                        onSelect = { if (!task.isCompleted) onSelectTask(task.id) },
                        onToggleCompleted = { onToggleCompleted(task) },
                        onEdit = { onEditTask(task) },
                        onMoveUp = { onMoveStep(task.id, true) },
                        onMoveDown = { onMoveStep(task.id, false) },
                        onDelete = { onDeleteTask(task.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SmallBadge(
    text: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun TaskCard(
    task: TaskItem,
    project: ProjectItem?,
    isActive: Boolean,
    isNextStep: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onSelect: () -> Unit,
    onToggleCompleted: () -> Unit,
    onEdit: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    val border = when {
        isActive -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        task.isBlocked && !task.isCompleted -> BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
        else -> null
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(14.dp),
        border = border,
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggleCompleted) {
                Icon(
                    imageVector = if (task.isCompleted) {
                        Icons.Rounded.CheckCircle
                    } else if (task.isBlocked) {
                        Icons.Rounded.Block
                    } else {
                        Icons.Rounded.RadioButtonUnchecked
                    },
                    contentDescription = "Tandai Selesai",
                    tint = when {
                        task.isCompleted -> MaterialTheme.colorScheme.secondary
                        task.isBlocked -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (project != null) {
                        SmallBadge(
                            text = project.name,
                            containerColor = Color(project.colorHex).copy(alpha = 0.18f),
                            contentColor = Color(project.colorHex)
                        )
                    }
                    if (task.isAdHoc) {
                        SmallBadge(
                            text = "AD-HOC",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    } else if (task.stepOrder > 0) {
                        SmallBadge(
                            text = if (isNextStep) "STEP ${task.stepOrder} • NEXT" else "STEP ${task.stepOrder}",
                            containerColor = if (isNextStep) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            contentColor = if (isNextStep) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    if (task.isBlocked && !task.isCompleted) {
                        SmallBadge(
                            text = "BLOCKED",
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    if (isActive) {
                        SmallBadge(
                            text = "AKTIF",
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (task.isCompleted) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (task.isBlocked && !task.isCompleted && task.blockedReason.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Tertahan: ${task.blockedReason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (task.contextNote.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Catatan: ${task.contextNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${task.completedPomodoros} / ${task.estimatedPomodoros} sesi",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (canMoveUp || canMoveDown) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = onMoveUp,
                        enabled = canMoveUp,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Geser Naik",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onMoveDown,
                        enabled = canMoveDown,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Geser Turun",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Edit Tugas",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }

            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Hapus Tugas",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}
