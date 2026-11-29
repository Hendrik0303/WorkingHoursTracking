package com.example.keysightworkinghours.notification

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

class SundayBackupSchedulerTest {

    private fun getNextSundayTime(now: LocalDateTime): LocalDateTime {
        var nextSunday = now.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
            .with(LocalTime.of(12, 0, 0, 0))

        if (now.isAfter(nextSunday)) {
            nextSunday = nextSunday.plusWeeks(1)
        }
        return nextSunday
    }

    @Test
    fun `calculates next Sunday correctly when called on Monday`() {
        val monday = LocalDateTime.of(2025, 3, 10, 10, 0) // Monday Mar 10
        val nextSunday = getNextSundayTime(monday)

        assertEquals(DayOfWeek.SUNDAY, nextSunday.dayOfWeek)
        assertEquals(16, nextSunday.dayOfMonth) // Sunday Mar 16
    }

    @Test
    fun `calculates next Sunday when called on Sunday before noon`() {
        val sundayMorning = LocalDateTime.of(2025, 3, 16, 9, 0) // Sunday Mar 16 at 09:00
        val nextSunday = getNextSundayTime(sundayMorning)

        assertEquals(DayOfWeek.SUNDAY, nextSunday.dayOfWeek)
        assertEquals(16, nextSunday.dayOfMonth) // Same Sunday at 12:00
    }

    @Test
    fun `calculates following Sunday when called on Sunday after noon`() {
        val sundayAfternoon = LocalDateTime.of(2025, 3, 16, 14, 0) // Sunday Mar 16 at 14:00
        val nextSunday = getNextSundayTime(sundayAfternoon)

        assertEquals(DayOfWeek.SUNDAY, nextSunday.dayOfWeek)
        assertEquals(23, nextSunday.dayOfMonth) // Following Sunday Mar 23
    }
}
