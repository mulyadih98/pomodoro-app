package com.pomodoro.app.logic

import com.pomodoro.app.model.ProjectItem
import com.pomodoro.app.model.ReportPeriod
import com.pomodoro.app.model.SessionLog
import com.pomodoro.app.model.TaskItem
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

object ProjectReportLogic {

    data class DeadlineInfo(
        val label: String,
        val isOverdue: Boolean,
        val isUrgent: Boolean
    )

    fun computeDeadlineInfo(
        deadlineMillis: Long?,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DeadlineInfo? {
        if (deadlineMillis == null) return null
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val target = Instant.ofEpochMilli(deadlineMillis).atZone(zoneId).toLocalDate()
        val daysBetween = ChronoUnit.DAYS.between(today, target)

        return when {
            daysBetween < 0 -> DeadlineInfo(
                label = "Lewat ${-daysBetween} hari",
                isOverdue = true,
                isUrgent = true
            )

            daysBetween == 0L -> DeadlineInfo(
                label = "Deadline hari ini!",
                isOverdue = false,
                isUrgent = true
            )

            daysBetween in 1..3 -> DeadlineInfo(
                label = "Sisa $daysBetween hari",
                isOverdue = false,
                isUrgent = true
            )

            else -> {
                val formatted = DateTimeFormatter.ofPattern("dd MMM").format(target)
                DeadlineInfo(
                    label = "Target $formatted",
                    isOverdue = false,
                    isUrgent = false
                )
            }
        }
    }

    /**
     * Swaps [taskId]'s stepOrder with its adjacent sequential step in the same project.
     */
    fun reorderProjectStep(
        tasks: List<TaskItem>,
        taskId: String,
        moveUp: Boolean
    ): List<TaskItem> {
        val target = tasks.firstOrNull { it.id == taskId } ?: return tasks
        if (target.projectId == null || target.isAdHoc || target.stepOrder <= 0) return tasks

        val siblings = tasks
            .filter { it.projectId == target.projectId && !it.isAdHoc && it.stepOrder > 0 }
            .sortedBy { it.stepOrder }

        val currentIndex = siblings.indexOfFirst { it.id == taskId }
        if (currentIndex == -1) return tasks

        val swapIndex = if (moveUp) currentIndex - 1 else currentIndex + 1
        if (swapIndex !in siblings.indices) return tasks

        val neighbor = siblings[swapIndex]
        return tasks.map { task ->
            when (task.id) {
                target.id -> task.copy(stepOrder = neighbor.stepOrder)
                neighbor.id -> task.copy(stepOrder = target.stepOrder)
                else -> task
            }
        }
    }

    /**
     * Returns the earliest incomplete step before [targetTask] in the same project,
     * or null if no prior step is missing (or if the task is ad-hoc / standalone).
     */
    fun findMissingPriorStep(targetTask: TaskItem, allTasks: List<TaskItem>): TaskItem? {
        if (targetTask.isCompleted || targetTask.isAdHoc || targetTask.projectId == null || targetTask.stepOrder <= 1) {
            return null
        }
        return allTasks
            .filter {
                it.projectId == targetTask.projectId &&
                    !it.isAdHoc &&
                    !it.isCompleted &&
                    it.stepOrder in 1 until targetTask.stepOrder
            }
            .minByOrNull { it.stepOrder }
    }

    /**
     * Returns the ID of the next sequential incomplete step for [projectId],
     * preferring unblocked steps when available.
     */
    fun findNextStepId(projectId: String, allTasks: List<TaskItem>): String? {
        val incomplete = allTasks
            .filter { it.projectId == projectId && !it.isAdHoc && !it.isCompleted && it.stepOrder > 0 }
            .sortedBy { it.stepOrder }
        return (incomplete.firstOrNull { !it.isBlocked } ?: incomplete.firstOrNull())?.id
    }

    fun filterLogs(
        logs: List<SessionLog>,
        period: ReportPeriod,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<SessionLog> {
        if (period == ReportPeriod.ALL) return logs

        val today: LocalDate = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val startDate = when (period) {
            ReportPeriod.TODAY -> today
            ReportPeriod.WEEK -> today.minusDays(6)
            ReportPeriod.ALL -> LocalDate.MIN
        }
        val cutoffMillis = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        return logs.filter { it.timestampMillis >= cutoffMillis }
    }

    fun formatMinutes(totalMinutes: Int): String {
        val safe = totalMinutes.coerceAtLeast(0)
        val hours = safe / 60
        val mins = safe % 60
        return when {
            hours == 0 -> "${mins}m"
            mins == 0 -> "${hours}j"
            else -> "${hours}j ${mins}m"
        }
    }

    data class ProjectReportRow(
        val projectId: String?,
        val projectName: String,
        val totalMinutes: Int,
        val plannedSessions: Int,
        val adHocSessions: Int,
        val completedSteps: Int,
        val totalSteps: Int,
        val nextStepLabel: String?
    )

    fun buildProjectBreakdown(
        filteredLogs: List<SessionLog>,
        projects: List<ProjectItem>,
        tasks: List<TaskItem>
    ): List<ProjectReportRow> {
        val rows = mutableListOf<ProjectReportRow>()

        projects.forEach { project ->
            val projectLogs = filteredLogs.filter { it.projectId == project.id }
            val projectSteps = tasks
                .filter { it.projectId == project.id && !it.isAdHoc }
                .sortedBy { it.stepOrder }
            val nextStep = projectSteps.firstOrNull { !it.isCompleted }

            rows += ProjectReportRow(
                projectId = project.id,
                projectName = project.name,
                totalMinutes = projectLogs.sumOf { it.durationMinutes },
                plannedSessions = projectLogs.count { !it.isAdHoc },
                adHocSessions = projectLogs.count { it.isAdHoc },
                completedSteps = projectSteps.count { it.isCompleted },
                totalSteps = projectSteps.size,
                nextStepLabel = nextStep?.let { "Step ${it.stepOrder}: ${it.title}" }
            )
        }

        val orphanLogs = filteredLogs.filter { log ->
            log.projectId == null || projects.none { it.id == log.projectId }
        }
        if (orphanLogs.isNotEmpty()) {
            rows += ProjectReportRow(
                projectId = null,
                projectName = "Umum / Tanpa Project",
                totalMinutes = orphanLogs.sumOf { it.durationMinutes },
                plannedSessions = orphanLogs.count { !it.isAdHoc },
                adHocSessions = orphanLogs.count { it.isAdHoc },
                completedSteps = 0,
                totalSteps = 0,
                nextStepLabel = null
            )
        }

        return rows.sortedByDescending { it.totalMinutes }
    }

    fun buildShareableReport(
        period: ReportPeriod,
        filteredLogs: List<SessionLog>,
        projects: List<ProjectItem>,
        tasks: List<TaskItem>
    ): String {
        val totalSessions = filteredLogs.size
        val totalMinutes = filteredLogs.sumOf { it.durationMinutes }
        val plannedCount = filteredLogs.count { !it.isAdHoc }
        val adHocCount = filteredLogs.count { it.isAdHoc }
        val breakdown = buildProjectBreakdown(filteredLogs, projects, tasks)

        return buildString {
            appendLine("📊 Laporan Fokus Pomodoro (${period.label})")
            appendLine("Total: $totalSessions sesi (${formatMinutes(totalMinutes)})")
            appendLine("• Terencana: $plannedCount sesi")
            appendLine("• Ad-Hoc: $adHocCount sesi")
            if (breakdown.isNotEmpty()) {
                appendLine()
                appendLine("Progres Project:")
                breakdown.forEach { row ->
                    val stepInfo = if (row.totalSteps > 0) {
                        " | Step ${row.completedSteps}/${row.totalSteps}"
                    } else {
                        ""
                    }
                    appendLine("- ${row.projectName}: ${formatMinutes(row.totalMinutes)} (${row.plannedSessions} terencana, ${row.adHocSessions} ad-hoc)$stepInfo")
                    if (row.nextStepLabel != null) {
                        appendLine("  Berikutnya: ${row.nextStepLabel}")
                    }
                }
            }
        }.trim()
    }
}
