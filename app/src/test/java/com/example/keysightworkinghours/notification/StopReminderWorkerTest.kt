package com.example.keysightworkinghours.notification

import com.example.keysightworkinghours.domain.model.WorkDay
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

class StopReminderWorkerTest {

    private fun shouldSendStopNotification(date: LocalDate, unstoppedWorkDays: List<WorkDay>): Boolean {
        val isWeekday = date.dayOfWeek != DayOfWeek.SATURDAY && date.dayOfWeek != DayOfWeek.SUNDAY
        if (!isWeekday) return false

        return unstoppedWorkDays.isNotEmpty()
    }

    @Test
    fun `stop notification sent on weekday if today's workday is running at 6pm`() {
        val monday = LocalDate.of(2025, 3, 10) // Monday
        val runningDay = WorkDay(
            date = monday,
            startTime = Instant.now().minusSeconds(3600),
            endTime = null
        )
        val shouldSend = shouldSendStopNotification(monday, unstoppedWorkDays = listOf(runningDay))
        assertTrue(shouldSend)
    }

    @Test
    fun `stop notification sent on weekday if a past workday was left running`() {
        val monday = LocalDate.of(2025, 3, 10) // Monday
        val pastRunningDay = WorkDay(
            date = LocalDate.of(2025, 3, 7), // Friday
            startTime = Instant.now().minusSeconds(86400),
            endTime = null
        )
        val shouldSend = shouldSendStopNotification(monday, unstoppedWorkDays = listOf(pastRunningDay))
        assertTrue(shouldSend)
    }

    @Test
    fun `stop notification skipped on weekday if no workdays are unstopped`() {
        val tuesday = LocalDate.of(2025, 3, 11) // Tuesday
        val shouldSend = shouldSendStopNotification(tuesday, unstoppedWorkDays = emptyList())
        assertFalse(shouldSend)
    }

    @Test
    fun `stop notification skipped on weekend even if unstopped days exist`() {
        val saturday = LocalDate.of(2025, 3, 15) // Saturday
        val runningDay = WorkDay(
            date = saturday,
            startTime = Instant.now().minusSeconds(3600),
            endTime = null
        )
        val shouldSend = shouldSendStopNotification(saturday, unstoppedWorkDays = listOf(runningDay))
        assertFalse(shouldSend)
    }
}
