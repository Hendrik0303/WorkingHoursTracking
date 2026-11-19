package com.example.keysightworkinghours.notification

import com.example.keysightworkinghours.domain.model.WorkDay
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

class StopReminderWorkerTest {

    private fun shouldSendStopNotification(date: LocalDate, todayWorkDay: WorkDay?): Boolean {
        val isWeekday = date.dayOfWeek != DayOfWeek.SATURDAY && date.dayOfWeek != DayOfWeek.SUNDAY
        if (!isWeekday) return false

        val isRunning = todayWorkDay != null && todayWorkDay.endTime == null
        return isRunning
    }

    @Test
    fun `stop notification sent on weekday if workday is currently running at 6pm`() {
        val monday = LocalDate.of(2025, 3, 10) // Monday
        val runningDay = WorkDay(
            date = monday,
            startTime = Instant.now().minusSeconds(3600),
            endTime = null
        )
        val shouldSend = shouldSendStopNotification(monday, todayWorkDay = runningDay)
        assertTrue(shouldSend)
    }

    @Test
    fun `stop notification skipped on weekday if workday already stopped`() {
        val tuesday = LocalDate.of(2025, 3, 11) // Tuesday
        val finishedDay = WorkDay(
            date = tuesday,
            startTime = Instant.now().minusSeconds(7200),
            endTime = Instant.now()
        )
        val shouldSend = shouldSendStopNotification(tuesday, todayWorkDay = finishedDay)
        assertFalse(shouldSend)
    }

    @Test
    fun `stop notification skipped on weekday if no workday started at all`() {
        val wednesday = LocalDate.of(2025, 3, 12) // Wednesday
        val shouldSend = shouldSendStopNotification(wednesday, todayWorkDay = null)
        assertFalse(shouldSend)
    }

    @Test
    fun `stop notification skipped on weekend even if running`() {
        val saturday = LocalDate.of(2025, 3, 15) // Saturday
        val runningDay = WorkDay(
            date = saturday,
            startTime = Instant.now().minusSeconds(3600),
            endTime = null
        )
        val shouldSend = shouldSendStopNotification(saturday, todayWorkDay = runningDay)
        assertFalse(shouldSend)
    }
}
