package com.pomodoro.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import com.pomodoro.app.model.ProjectItem
import com.pomodoro.app.model.ProjectPriority
import com.pomodoro.app.model.ProjectStatus
import com.pomodoro.app.model.ProjectTemplate
import com.pomodoro.app.model.TaskItem
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

val ProjectPalette = listOf(
    0xFFD84339L,
    0xFF00796BL,
    0xFF3949ABL,
    0xFFEF6C00L,
    0xFF7B1FA2L,
    0xFF0288D1L
)

@Composable
fun ProjectFormDialog(
    existingProject: ProjectItem?,
    templates: List<ProjectTemplate>,
    onDismiss: () -> Unit,
    onCreate: (
        name: String,
        colorHex: Long,
        priority: ProjectPriority,
        description: String,
        deadlineMillis: Long?,
        templateSteps: List<String>
    ) -> Unit,
    onUpdate: (ProjectItem) -> Unit
) {
    var name by remember { mutableStateOf(existingProject?.name ?: "") }
    var description by remember { mutableStateOf(existingProject?.description ?: "") }
    var selectedColor by remember { mutableLongStateOf(existingProject?.colorHex ?: ProjectPalette.first()) }
    var selectedPriority by remember { mutableStateOf(existingProject?.priority ?: ProjectPriority.MEDIUM) }
    var selectedStatus by remember { mutableStateOf(existingProject?.status ?: ProjectStatus.ACTIVE) }
    var deadlineMillis by remember { mutableStateOf(existingProject?.deadlineMillis) }
    var selectedTemplateId by remember { mutableStateOf<String?>(null) }

    val zoneId = remember { ZoneId.systemDefault() }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingProject == null) "Project Baru" else "Edit Project") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Project") },
                    placeholder = { Text("Mis: Migrasi Server / App Android") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Info singkat / PIC / User (opsional)") },
                    placeholder = { Text("Mis: Request Pak Budi • server prod") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (existingProject != null) {
                    Text(
                        text = "Status Project",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ProjectStatus.entries.forEach { status ->
                            FilterChip(
                                selected = selectedStatus == status,
                                onClick = { selectedStatus = status },
                                label = { Text(status.label) }
                            )
                        }
                    }
                }

                Text(
                    text = "Prioritas",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProjectPriority.entries.forEach { priority ->
                        FilterChip(
                            selected = selectedPriority == priority,
                            onClick = { selectedPriority = priority },
                            label = { Text(priority.label) }
                        )
                    }
                }

                Text(
                    text = "Target Deadline" + (deadlineMillis?.let {
                        val d = Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate()
                        ": ${dateFormatter.format(d)}"
                    } ?: ": Tidak ada"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val today = LocalDate.now(zoneId)
                    FilterChip(
                        selected = deadlineMillis == null,
                        onClick = { deadlineMillis = null },
                        label = { Text("Tanpa") }
                    )
                    listOf(
                        "Hari ini" to 0L,
                        "+3 hari" to 3L,
                        "+7 hari" to 7L,
                        "+14 hari" to 14L,
                        "+30 hari" to 30L
                    ).forEach { (label, days) ->
                        val targetMillis = today.plusDays(days)
                            .atStartOfDay(zoneId)
                            .toInstant()
                            .toEpochMilli()
                        FilterChip(
                            selected = deadlineMillis == targetMillis,
                            onClick = { deadlineMillis = targetMillis },
                            label = { Text(label) }
                        )
                    }
                }

                Text(
                    text = "Warna Label",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProjectPalette.forEach { hex ->
                        val selected = selectedColor == hex
                        Box(
                            modifier = Modifier
                                .size(if (selected) 32.dp else 26.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .clickable { selectedColor = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                        }
                    }
                }

                if (existingProject == null && templates.isNotEmpty()) {
                    Text(
                        text = "Isi Step dari Template (opsional)",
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
                            selected = selectedTemplateId == null,
                            onClick = { selectedTemplateId = null },
                            label = { Text("Kosong") }
                        )
                        templates.forEach { tpl ->
                            FilterChip(
                                selected = selectedTemplateId == tpl.id,
                                onClick = { selectedTemplateId = tpl.id },
                                label = { Text("${tpl.name} (${tpl.steps.size})") }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (existingProject == null) {
                        val templateSteps = templates
                            .firstOrNull { it.id == selectedTemplateId }
                            ?.steps
                            ?: emptyList()
                        onCreate(
                            name,
                            selectedColor,
                            selectedPriority,
                            description,
                            deadlineMillis,
                            templateSteps
                        )
                    } else {
                        onUpdate(
                            existingProject.copy(
                                name = name.trim(),
                                colorHex = selectedColor,
                                status = selectedStatus,
                                priority = selectedPriority,
                                description = description.trim(),
                                deadlineMillis = deadlineMillis
                            )
                        )
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text(if (existingProject == null) "Buat Project" else "Simpan")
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
fun EditTaskDialog(
    task: TaskItem,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        estimatedPomodoros: Int,
        isBlocked: Boolean,
        blockedReason: String,
        contextNote: String
    ) -> Unit
) {
    var title by remember { mutableStateOf(task.title) }
    var estimate by remember { mutableIntStateOf(task.estimatedPomodoros) }
    var isBlocked by remember { mutableStateOf(task.isBlocked) }
    var blockedReason by remember { mutableStateOf(task.blockedReason) }
    var contextNote by remember { mutableStateOf(task.contextNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Step / Tugas") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Estimasi Pomodoro", style = MaterialTheme.typography.bodyMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (estimate > 1) estimate-- },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Kurangi")
                        }
                        Text(
                            text = "$estimate",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { if (estimate < 12) estimate++ },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Tambah")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Status Tertahan (Blocked)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Tandai jika sedang menunggu pihak lain",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isBlocked,
                        onCheckedChange = { isBlocked = it }
                    )
                }

                if (isBlocked) {
                    OutlinedTextField(
                        value = blockedReason,
                        onValueChange = { blockedReason = it },
                        label = { Text("Alasan tertahan") },
                        placeholder = { Text("Mis: Menunggu approval user / akses VPN") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = contextNote,
                    onValueChange = { contextNote = it },
                    label = { Text("Catatan posisi terakhir") },
                    placeholder = { Text("Mis: Baru sampai cek config") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title, estimate, isBlocked, blockedReason, contextNote) },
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
fun TemplatesManagerDialog(
    templates: List<ProjectTemplate>,
    onAddTemplate: (name: String, steps: List<String>) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var stepsMultiline by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Template Step Project") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (templates.isNotEmpty()) {
                    templates.forEach { tpl ->
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tpl.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${tpl.steps.size} step: ${tpl.steps.take(3).joinToString(" → ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteTemplate(tpl.id) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Hapus Template",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tambah Template Baru",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama template") },
                    placeholder = { Text("Mis: Onboarding User Baru") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = stepsMultiline,
                    onValueChange = { stepsMultiline = it },
                    label = { Text("Daftar step (1 baris = 1 step)") },
                    placeholder = { Text("Buat akun\nSet permission\nKirim panduan") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    onClick = {
                        val parsed = stepsMultiline.lines().map { it.trim() }.filter { it.isNotEmpty() }
                        if (name.isNotBlank() && parsed.isNotEmpty()) {
                            onAddTemplate(name, parsed)
                            name = ""
                            stepsMultiline = ""
                        }
                    },
                    enabled = name.isNotBlank() && stepsMultiline.isNotBlank()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Simpan Template")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}

@Composable
fun AddTaskDialog(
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
