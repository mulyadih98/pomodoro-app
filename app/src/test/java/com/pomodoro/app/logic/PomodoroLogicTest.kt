package com.pomodoro.app.logic

import com.pomodoro.app.model.PomodoroMode
import com.pomodoro.app.model.PomodoroSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PomodoroLogicTest {

    private val defaultSettings = PomodoroSettings(
        focusMinutes = 25,
        shortBreakMinutes = 5,
        longBreakMinutes = 15,
        longBreakInterval = 4
    )

    @Test
    fun focusCompletion_transitionsToShortBreakBeforeInterval() {
        val transition = PomodoroLogic.computeNextPhase(
            currentMode = PomodoroMode.FOCUS,
            completedFocusSessions = 0,
            totalFocusSessionsToday = 0,
            settings = defaultSettings,
            countsAsCompleted = true
        )

        assertEquals(PomodoroMode.SHORT_BREAK, transition.nextMode)
        assertEquals(1, transition.completedFocusSessions)
        assertEquals(1, transition.totalFocusSessionsToday)
        assertTrue(transition.focusSessionCompleted)
    }

    @Test
    fun focusCompletion_transitionsToLongBreakOnInterval() {
        val transition = PomodoroLogic.computeNextPhase(
            currentMode = PomodoroMode.FOCUS,
            completedFocusSessions = 3,
            totalFocusSessionsToday = 3,
            settings = defaultSettings,
            countsAsCompleted = true
        )

        assertEquals(PomodoroMode.LONG_BREAK, transition.nextMode)
        assertEquals(4, transition.completedFocusSessions)
        assertEquals(4, transition.totalFocusSessionsToday)
        assertTrue(transition.focusSessionCompleted)
    }

    @Test
    fun skipFocus_doesNotIncrementCompletedCount() {
        val transition = PomodoroLogic.computeNextPhase(
            currentMode = PomodoroMode.FOCUS,
            completedFocusSessions = 3,
            totalFocusSessionsToday = 3,
            settings = defaultSettings,
            countsAsCompleted = false
        )

        assertEquals(PomodoroMode.SHORT_BREAK, transition.nextMode)
        assertEquals(3, transition.completedFocusSessions)
        assertEquals(3, transition.totalFocusSessionsToday)
        assertFalse(transition.focusSessionCompleted)
    }

    @Test
    fun longBreakCompletion_resetsCycleCountAndReturnsToFocus() {
        val transition = PomodoroLogic.computeNextPhase(
            currentMode = PomodoroMode.LONG_BREAK,
            completedFocusSessions = 4,
            totalFocusSessionsToday = 4,
            settings = defaultSettings,
            countsAsCompleted = true
        )

        assertEquals(PomodoroMode.FOCUS, transition.nextMode)
        assertEquals(0, transition.completedFocusSessions)
        assertEquals(4, transition.totalFocusSessionsToday)
        assertFalse(transition.focusSessionCompleted)
    }

    @Test
    fun formatMillis_roundsUpPartialSeconds() {
        assertEquals("25:00", PomodoroLogic.formatMillis(25 * 60_000L))
        assertEquals("00:01", PomodoroLogic.formatMillis(1L))
        assertEquals("00:01", PomodoroLogic.formatMillis(999L))
        assertEquals("00:00", PomodoroLogic.formatMillis(0L))
        assertEquals("00:00", PomodoroLogic.formatMillis(-500L))
    }
}
