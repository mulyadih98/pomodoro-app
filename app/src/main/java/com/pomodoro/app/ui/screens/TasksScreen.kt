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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import com.pomodoro.app.model.TaskItem

private const val FILTER_ALL = "__ALL__"
private const val FILTER_ADHOC = "__ADHOC__"

private val ProjectPalette = listOf(
    0xFFD84339L,
    0xFF00796BL,
    0xFF3949ABL,
    0xFFEF6C00L,
    0xFF7B1FA2L,
    0xFF0288D1L
)

@Composable
fun TasksScreen(
    projects: List<ProjectItem>,
    tasks: List<TaskItem>,
    activeTaskId: String?,
    onAddProject: (name: String, colorHex: Long) -> Unit,
    onDeleteProject: (String) -> Unit,
    onAddTask: (title: String, estimatedPomodoros: Int, projectId: String?, isAdHoc: Boolean) -> Unit,
    onSelectTask: (String) -> Unit,
    onToggleCompleted: (String) -> Unit,
    onUpdateContextNote: (taskId: String, note: String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onClearCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(FILTER_ALL) }
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var showAddProjectDialog by remember { mutableStateOf(false) }
    var skippedStepWarning by remember { mutableStateOf<Pair<TaskItem, TaskItem>?>(null) }
    var editingNoteTask by remember { mutableStateOf<TaskItem?>(null) }
    var deletingProject by remember { mutableStateOf<ProjectItem?>(null) }

    // Reset filter if selected project was deleted
    val selectedProject = projects.firstOrNull { it.id == selectedFilter }
    if (selectedFilter != FILTER_ALL && selectedFilter != FILTER_ADHOC && selectedProject == null) {
        selectedFilter = FILTER_ALL
    }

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

    val hasCompletedTasks = filteredTasks.any { it.isCompleted }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Project Filter Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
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
                    onClick = { showAddProjectDialog = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Project") }
                )
            }

            // Selected Project Progress Header
            if (selectedProject != null) {
                val projectSteps = tasks.filter { it.projectId == selectedProject.id && !it.isAdHoc }
                val completedSteps = projectSteps.count { it.isCompleted }
                val totalSteps = projectSteps.size
                val nextStepId = ProjectReportLogic.findNextStepId(selectedProject.id, tasks)
                val nextStep = projectSteps.firstOrNull { it.id == nextStepId }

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
                            Text(
                                text = "$completedSteps/$totalSteps step",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            IconButton(
                                onClick = { deletingProject = selectedProject },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Hapus Project",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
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
                                text = "Step berikutnya: Step ${nextStep.stepOrder} — ${nextStep.title}",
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

                        TaskCard(
                            task = task,
                            project = project,
                            isActive = isActive,
                            isNextStep = isNextStep,
                            onSelect = { if (!task.isCompleted) onSelectTask(task.id) },
                            onToggleCompleted = {
                                val missingPrior = ProjectReportLogic.findMissingPriorStep(task, tasks)
                                if (missingPrior != null) {
                                    skippedStepWarning = task to missingPrior
                                } else {
                                    onToggleCompleted(task.id)
                                }
                            },
                            onEditNote = { editingNoteTask = task },
                            onDelete = { onDeleteTask(task.id) }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddTaskDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(imageVector = Icons.Rounded.Add, contentDescription = "Tambah Step atau Tugas")
        }
    }

    if (showAddProjectDialog) {
        AddProjectDialog(
            onDismiss = { showAddProjectDialog = false },
            onConfirm = { name, colorHex ->
                onAddProject(name, colorHex)
                showAddProjectDialog = false
            }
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

    editingNoteTask?.let { task ->
        EditContextNoteDialog(
            task = task,
            onDismiss = { editingNoteTask = null },
            onSave = { note ->
                onUpdateContextNote(task.id, note)
                editingNoteTask = null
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
private fun TaskCard(
    task: TaskItem,
    project: ProjectItem?,
    isActive: Boolean,
    isNextStep: Boolean,
    onSelect: () -> Unit,
    onToggleCompleted: () -> Unit,
    onEditNote: () -> Unit,
    onDelete: () -> Unit
) {
    val border = if (isActive) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        null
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
                    } else {
                        Icons.Rounded.RadioButtonUnchecked
                    },
                    contentDescription = "Tandai Selesai",
                    tint = if (task.isCompleted) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                // Badges row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (project != null) {
                        Surface(
                            color = Color(project.colorHex).copy(alpha = 0.18f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = project.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(project.colorHex),
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (task.isAdHoc) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "AD-HOC",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else if (task.stepOrder > 0) {
                        Surface(
                            color = if (isNextStep) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (isNextStep) "STEP ${task.stepOrder} • NEXT" else "STEP ${task.stepOrder}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isNextStep) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (isActive) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "AKTIF",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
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

                if (task.contextNote.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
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

            IconButton(onClick = onEditNote) {
                Icon(
                    imageVector = Icons.Rounded.EditNote,
                    contentDescription = "Catatan Posisi Terakhir",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Hapus Tugas",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AddProjectDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, colorHex: Long) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedColor by remember { mutableLongStateOf(ProjectPalette.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Project Baru") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Project") },
                    placeholder = { Text("Contoh: Migrasi Server / App Android") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Warna Label",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProjectPalette.forEach { hex ->
                        val selected = selectedColor == hex
                        Box(
                            modifier = Modifier
                                .size(if (selected) 34.dp else 28.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .clickable { selectedColor = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name, selectedColor) },
                enabled = name.isNotBlank()
            ) {
                Text("Buat Project")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
private fun AddTaskDialog(
    projects: List<ProjectItem>,
    defaultProjectId: String?,
    defaultAdHoc: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (title: String, estimatedPomodoros: Int, projectId: String?, isAdHoc: Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var estimate by remember { mutableIntStateOf(2) }
    var selectedProjectId by remember { mutableStateOf(defaultProjectId) }
    var isAdHoc by remember { mutableStateOf(defaultAdHoc) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isAdHoc) "Tugas Ad-Hoc Baru" else "Step / Tugas Baru") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isAdHoc,
                        onClick = { isAdHoc = false },
                        label = { Text("Step Terencana") }
                    )
                    FilterChip(
                        selected = isAdHoc,
                        onClick = { isAdHoc = true },
                        label = { Text("Ad-Hoc") }
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isAdHoc) "Nama issue / ad-hoc" else "Nama step / tugas") },
                    placeholder = { Text("Contoh: Setup SSL Nginx") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (projects.isNotEmpty()) {
                    Text(
                        text = "Masukkan ke Project:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedProjectId == null,
                            onClick = { selectedProjectId = null },
                            label = { Text("Tanpa Project") }
                        )
                        projects.forEach { project ->
                            FilterChip(
                                selected = selectedProjectId == project.id,
                                onClick = { selectedProjectId = project.id },
                                label = { Text(project.name) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Estimasi Pomodoro",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (estimate > 1) estimate-- },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Kurangi")
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "$estimate",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = { if (estimate < 12) estimate++ },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Tambah")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(title, estimate, selectedProjectId, isAdHoc) },
                enabled = title.isNotBlank()
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
private fun EditContextNoteDialog(
    task: TaskItem,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var note by remember { mutableStateOf(task.contextNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catatan Posisi Terakhir") },
        text = {
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Terakhir sampai mana?") },
                placeholder = { Text("Mis: baru selesai backup DB, lanjut migrasi") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(note) }) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
