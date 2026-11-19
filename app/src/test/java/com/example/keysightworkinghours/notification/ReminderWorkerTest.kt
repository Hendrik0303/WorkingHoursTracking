package com.example.keysightworkinghours.notification

import com.example.keysightworkinghours.domain.model.WorkDay
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

class ReminderWorkerTest {

    private fun shouldSendReminderNotification(date: LocalDate, todayWorkDay: WorkDay?): Boolean {
        val isWeekday = date.dayOfWeek != DayOfWeek.SATURDAY && date.dayOfWeek != DayOfWeek.SUNDAY
        if (!isWeekday) return false

        val isRunning = todayWorkDay != null && todayWorkDay.endTime == null
        return !isRunning
    }

    @Test
    fun `notification sent on weekday if no day started`() {
        val monday = LocalDate.of(2025, 3, 10) // Monday
        val shouldSend = shouldSendReminderNotification(monday, todayWorkDay = null)
        assertTrue(shouldSend)
    }

    @Test
    fun `notification sent on weekday if workday already finished`() {
        val tuesday = LocalDate.of(2025, 3, 11) // Tuesday
        val finishedDay = WorkDay(
            date = tuesday,
            startTime = Instant.now().minusSeconds(7200),
            endTime = Instant.now()
        )
        val shouldSend = shouldSendReminderNotification(tuesday, todayWorkDay = finishedDay)
        assertTrue(shouldSend)
    }

    @Test
    fun `notification skipped on weekday if workday is currently running`() {
        val wednesday = LocalDate.of(2025, 3, 12) // Wednesday
        val runningDay = WorkDay(
            date = wednesday,
            startTime = Instant.now().minusSeconds(3600),
            endTime = null
        )
        val shouldSend = shouldSendReminderNotification(wednesday, todayWorkDay = runningDay)
        assertFalse(shouldSend)
    }

    @Test
    fun `notification skipped on weekend`() {
        val saturday = LocalDate.of(2025, 3, 15) // Saturday
        val shouldSend = shouldSendReminderNotification(saturday, todayWorkDay = null)
        assertFalse(shouldSend)
    }
}
