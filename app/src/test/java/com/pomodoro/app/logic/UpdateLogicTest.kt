package com.pomodoro.app.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateLogicTest {

    @Test
    fun parseVersionParts_handlesPrefixesAndSuffixes() {
        assertEquals(listOf(2, 1, 0), UpdateLogic.parseVersionParts("v2.1.0"))
        assertEquals(listOf(2, 0, 5), UpdateLogic.parseVersionParts("2.0.5-debug"))
        assertEquals(listOf(3, 0), UpdateLogic.parseVersionParts("V3.0"))
    }

    @Test
    fun isNewerVersion_comparesNumericSegmentsAccurately() {
        assertTrue(UpdateLogic.isNewerVersion("v2.1.0", "2.0.9"))
        assertTrue(UpdateLogic.isNewerVersion("v2.10.0", "2.2.0"))
        assertTrue(UpdateLogic.isNewerVersion("v2.1.1", "2.1.0"))
        assertFalse(UpdateLogic.isNewerVersion("v2.1.0", "2.1.0"))
        assertFalse(UpdateLogic.isNewerVersion("v2.0.5", "2.1.0"))
        assertFalse(UpdateLogic.isNewerVersion("", "2.0.0"))
    }
}
