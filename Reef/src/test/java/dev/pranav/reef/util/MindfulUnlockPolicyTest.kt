package dev.pranav.reef.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MindfulUnlockPolicyTest {
    @Test
    fun requestedMinutesAreClampedToMax() {
        assertEquals(10, MindfulUnlockPolicy.clampMinutes(60, 10))
        assertEquals(7, MindfulUnlockPolicy.clampMinutes(7, 10))
        assertEquals(1, MindfulUnlockPolicy.clampMinutes(0, 10))
    }

    @Test
    fun maxIsCoercedIntoSupportedRange() {
        assertEquals(1, MindfulUnlockPolicy.coerceMax(0))
        assertEquals(120, MindfulUnlockPolicy.coerceMax(500))
    }

    @Test
    fun quickOptionsNeverExceedMaxAndIncludeIt() {
        for (max in 1..120) {
            val options = MindfulUnlockPolicy.quickOptions(max)
            assertTrue(options.all { it in 1..max })
            assertEquals(max, options.last())
            assertTrue(options.size <= 6)
            assertEquals(options.distinct(), options)
        }
        assertEquals(listOf(1, 2, 5, 10), MindfulUnlockPolicy.quickOptions(10))
    }

    @Test
    fun defaultSelectionRespectsMax() {
        assertEquals(10, MindfulUnlockPolicy.defaultSelection(30))
        assertEquals(5, MindfulUnlockPolicy.defaultSelection(5))
    }
}
