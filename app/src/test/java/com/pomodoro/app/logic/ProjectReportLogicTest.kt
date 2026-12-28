package com.pomodoro.app.logic

import com.pomodoro.app.model.ProjectItem
import com.pomodoro.app.model.ReportPeriod
import com.pomodoro.app.model.SessionLog
import com.pomodoro.app.model.TaskItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectReportLogicTest {

    @Test
    fun findMissingPriorStep_detectsSkippedStep3WhenCompletingStep4() {
        val tasks = listOf(
            TaskItem(id = "1", title = "Step 1", projectId = "pA", stepOrder = 1, isCompleted = true),
            TaskItem(id = "2", title = "Step 2", projectId = "pA", stepOrder = 2, isCompleted = true),
            TaskItem(id = "3", title = "Step 3", projectId = "pA", stepOrder = 3, isCompleted = false),
            TaskItem(id = "4", title = "Step 4", projectId = "pA", stepOrder = 4, isCompleted = false)
        )

        val missing = ProjectReportLogic.findMissingPriorStep(tasks[3], tasks)
        assertEquals("3", missing?.id)
        assertNull(ProjectReportLogic.findMissingPriorStep(tasks[2], tasks))
    }

    @Test
    fun findMissingPriorStep_ignoresAdHocTasks() {
        val tasks = listOf(
            TaskItem(id = "1", title = "Step 1", projectId = "pA", stepOrder = 1, isCompleted = false),
            TaskItem(id = "ad1", title = "Ad-hoc issue", projectId = "pA", stepOrder = 0, isAdHoc = true, isCompleted = false)
        )

        assertNull(ProjectReportLogic.findMissingPriorStep(tasks[1], tasks))
    }

    @Test
    fun findNextStepId_returnsEarliestIncompleteStep() {
        val tasks = listOf(
            TaskItem(id = "1", title = "Step 1", projectId = "pA", stepOrder = 1, isCompleted = true),
            TaskItem(id = "3", title = "Step 3", projectId = "pA", stepOrder = 3, isCompleted = false),
            TaskItem(id = "2", title = "Step 2", projectId = "pA", stepOrder = 2, isCompleted = false)
        )

        assertEquals("2", ProjectReportLogic.findNextStepId("pA", tasks))
    }

    @Test
    fun formatMinutes_formatsHoursAndMinutesCleanly() {
        assertEquals("0m", ProjectReportLogic.formatMinutes(0))
        assertEquals("45m", ProjectReportLogic.formatMinutes(45))
        assertEquals("2j", ProjectReportLogic.formatMinutes(120))
        assertEquals("1j 35m", ProjectReportLogic.formatMinutes(95))
    }

    @Test
    fun buildShareableReport_includesPlannedVsAdHocAndProjectProgress() {
        val projects = listOf(ProjectItem(id = "pA", name = "Project A"))
        val tasks = listOf(
            TaskItem(id = "1", title = "Init", projectId = "pA", stepOrder = 1, isCompleted = true),
            TaskItem(id = "2", title = "Deploy", projectId = "pA", stepOrder = 2, isCompleted = false)
        )
        val logs = listOf(
            SessionLog(id = "l1", durationMinutes = 25, projectId = "pA", projectName = "Project A", taskTitle = "Init", isAdHoc = false),
            SessionLog(id = "l2", durationMinutes = 25, projectId = "pA", projectName = "Project A", taskTitle = "Urgent fix", isAdHoc = true)
        )

        val report = ProjectReportLogic.buildShareableReport(ReportPeriod.TODAY, logs, projects, tasks)
        assertTrue(report.contains("Total: 2 sesi (50m)"))
        assertTrue(report.contains("Terencana: 1 sesi"))
        assertTrue(report.contains("Ad-Hoc: 1 sesi"))
        assertTrue(report.contains("Project A"))
        assertTrue(report.contains("Step 1/2"))
        assertTrue(report.contains("Step 2: Deploy"))
    }
}
