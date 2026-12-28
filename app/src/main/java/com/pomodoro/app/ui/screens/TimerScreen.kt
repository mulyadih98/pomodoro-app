package com.pomodoro.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pomodoro.app.logic.PomodoroLogic
import com.pomodoro.app.model.PomodoroMode
import com.pomodoro.app.model.ProjectItem
import com.pomodoro.app.ui.PomodoroUiState
import com.pomodoro.app.ui.theme.modeAccentColor

@Composable
fun TimerScreen(
    uiState: PomodoroUiState,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onSkip: () -> Unit,
    onSwitchMode: (PomodoroMode) -> Unit,
    onOpenTasks: () -> Unit,
    onSwitchToAdHoc: (title: String, projectId: String?, estimate: Int, bookmarkNote: String) -> Unit,
    onResumeInterrupted: () -> Unit,
    onDismissInterrupted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timer = uiState.timer
    val settings = uiState.settings
    val targetAccent = modeAccentColor(timer.mode)
    val accentColor by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(350),
        label = "accentColor"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = timer.progress,
        animationSpec = tween(250),
        label = "timerProgress"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    var showAdHocDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Mode Selector Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            PomodoroMode.entries.forEach { mode ->
                val selected = timer.mode == mode
                val shortLabel = when (mode) {
                    PomodoroMode.FOCUS -> "Fokus"
                    PomodoroMode.SHORT_BREAK -> "Pendek"
                    PomodoroMode.LONG_BREAK -> "Panjang"
                }
                FilterChip(
                    selected = selected,
                    onClick = { onSwitchMode(mode) },
                    label = {
                        Text(
                            text = shortLabel,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accentColor.copy(alpha = 0.18f),
                        selectedLabelColor = accentColor
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Circular Timer Display
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(256.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                val strokeWidth = 14.dp.toPx()
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                drawArc(
                    color = accentColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = timer.mode.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = PomodoroLogic.formatMillis(timer.remainingMillis),
                    color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 54.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (timer.isRunning) "Sedang berjalan" else "Siap dimulai",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Pomodoro Cycle Indicator Dots
        val interval = settings.longBreakInterval.coerceAtLeast(1)
        val completedInCycle = timer.completedFocusSessions % interval
        val filledDots = if (timer.mode == PomodoroMode.LONG_BREAK && timer.completedFocusSessions > 0) {
            interval
        } else {
            completedInCycle
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(interval) { index ->
                val filled = index < filledDots
                Box(
                    modifier = Modifier
                        .size(if (filled) 12.dp else 10.dp)
                        .clip(CircleShape)
                        .background(
                            if (filled) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        )
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Sesi fokus selesai: ${timer.totalFocusSessionsToday}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(22.dp))

        // Primary Controls
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            FilledTonalIconButton(
                onClick = onReset,
                modifier = Modifier.size(54.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Reset Timer"
                )
            }

            FilledIconButton(
                onClick = { if (timer.isRunning) onPause() else onStart() },
                modifier = Modifier.size(72.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = accentColor,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (timer.isRunning) "Jeda" else "Mulai",
                    modifier = Modifier.size(36.dp)
                )
            }

            FilledTonalIconButton(
                onClick = onSkip,
                modifier = Modifier.size(54.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Lewati Sesi"
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Active Task Card
        val activeTask = uiState.activeTask
        val activeProject = uiState.activeProject
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenTasks),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (activeTask?.isAdHoc == true) Icons.Rounded.Bolt else Icons.Rounded.Checklist,
                        contentDescription = null,
                        tint = accentColor
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val headerLabel = buildString {
                                if (activeProject != null) append(activeProject.name)
                                if (activeTask != null && activeTask.isAdHoc) {
                                    if (isNotEmpty()) append(" • ")
                                    append("AD-HOC")
                                } else if (activeTask != null && activeTask.stepOrder > 0) {
                                    if (isNotEmpty()) append(" • ")
                                    append("Step ${activeTask.stepOrder}")
                                } else if (isEmpty()) {
                                    append(if (activeTask != null) "Tugas Aktif" else "Belum Ada Tugas Aktif")
                                }
                            }
                            Text(
                                text = headerLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = accentColor,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = activeTask?.title ?: "Ketuk untuk memilih project atau tugas",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (activeTask != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${activeTask.completedPomodoros}/${activeTask.estimatedPomodoros}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                    }
                }
                if (!activeTask?.contextNote.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Catatan terakhir: ${activeTask?.contextNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Quick Ad-Hoc Context Switch Button
        OutlinedButton(
            onClick = { showAdHocDialog = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Ada Interupsi / Ad-Hoc Mendadak")
        }

        // Resume Interrupted Context Banner
        val interrupted = uiState.interruptedContext
        if (interrupted != null && interrupted.previousTaskId != activeTask?.id) {
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Tugas Tertunda",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDismissInterrupted,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Tutup",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    val contextTitle = buildString {
                        if (!interrupted.previousProjectName.isNullOrBlank()) {
                            append(interrupted.previousProjectName)
                            append(" • ")
                        }
                        if (interrupted.previousStepOrder > 0) {
                            append("Step ${interrupted.previousStepOrder}: ")
                        }
                        append(interrupted.previousTaskTitle)
                    }
                    Text(
                        text = contextTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    if (interrupted.bookmarkNote.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Terakhir sampai: ${interrupted.bookmarkNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FilledTonalButton(
                        onClick = onResumeInterrupted,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Kembali & Lanjutkan Tugas Ini")
                    }
                }
            }
        }
    }

    if (showAdHocDialog) {
        AdHocInterruptDialog(
            currentTaskTitle = uiState.activeTask?.title,
            projects = uiState.projects,
            onDismiss = { showAdHocDialog = false },
            onConfirm = { title, projectId, bookmarkNote ->
                onSwitchToAdHoc(title, projectId, 1, bookmarkNote)
                showAdHocDialog = false
            }
        )
    }
}

@Composable
private fun AdHocInterruptDialog(
    currentTaskTitle: String?,
    projects: List<ProjectItem>,
    onDismiss: () -> Unit,
    onConfirm: (title: String, projectId: String?, bookmarkNote: String) -> Unit
) {
    var adHocTitle by remember { mutableStateOf("") }
    var bookmarkNote by remember { mutableStateOf("") }
    var selectedProjectId by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pindah ke Ad-Hoc") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!currentTaskTitle.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Simpan posisi terakhir ($currentTaskTitle):",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = bookmarkNote,
                                onValueChange = { bookmarkNote = it },
                                placeholder = { Text("Mis: selesai cek log, tinggal restart") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = adHocTitle,
                    onValueChange = { adHocTitle = it },
                    label = { Text("Issue / Tugas Ad-Hoc") },
                    placeholder = { Text("Mis: Fix error login user") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (projects.isNotEmpty()) {
                    Text(
                        text = "Project terkait (opsional):",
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
                            label = { Text("Umum") }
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
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(adHocTitle, selectedProjectId, bookmarkNote) },
                enabled = adHocTitle.isNotBlank()
            ) {
                Text("Mulai Ad-Hoc")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
