package dev.linguago.spike.core

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant

class ReviewWindowTest {

    @Test
    fun usesTheLocalCalendarForTheDueDate() {
        val now = Instant.parse("2026-11-22T23:30:00Z")
        val madrid = TimeZone.of("Europe/Madrid")

        val window = reviewWindow(now, intervalDays = 1, zone = madrid)

        assertEquals(Instant.parse("2026-11-23T23:30:00Z"), window.dueAt)
        assertEquals(1, window.daysUntilDue)
    }

    @Test
    fun zeroIntervalIsDueToday() {
        val now = Instant.parse("2026-11-22T12:00:00Z")

        val window = reviewWindow(now, intervalDays = 0)

        assertEquals(now, window.dueAt)
        assertEquals(0, window.daysUntilDue)
    }

    @Test
    fun rejectsNegativeIntervals() {
        assertFailsWith<IllegalArgumentException> {
            reviewWindow(Instant.parse("2026-11-22T12:00:00Z"), intervalDays = -1)
        }
    }
}
