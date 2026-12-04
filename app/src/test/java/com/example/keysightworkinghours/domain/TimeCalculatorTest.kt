package com.example.keysightworkinghours.domain

import com.example.keysightworkinghours.domain.model.WorkDay
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

class TimeCalculatorTest {

    private val baseDate = LocalDate.of(2025, 3, 10)
    private val startInstant = Instant.parse("2025-03-10T08:00:00Z")

    @Test
    fun `calculateWorkedDuration for completed day without break`() {
        val endInstant = Instant.parse("2025-03-10T16:00:00Z") // 8 hours
        val workDay = WorkDay(
            date = baseDate,
            startTime = startInstant,
            endTime = endInstant,
            breakMinutes = 0
        )

        val worked = TimeCalculator.calculateWorkedDuration(workDay)
        assertEquals(Duration.ofHours(8), worked)
    }

    @Test
    fun `calculateWorkedDuration for completed day with 30 min break`() {
        val endInstant = Instant.parse("2025-03-10T16:30:00Z") // 8h 30m total
        val workDay = WorkDay(
            date = baseDate,
            startTime = startInstant,
            endTime = endInstant,
            breakMinutes = 30
        )

        val worked = TimeCalculator.calculateWorkedDuration(workDay)
        assertEquals(Duration.ofHours(8), worked)
    }

    @Test
    fun `calculateWorkedDuration for running day uses now parameter`() {
        val workDay = WorkDay(
            date = baseDate,
            startTime = startInstant,
            endTime = null,
            breakMinutes = 15
        )
        val now = Instant.parse("2025-03-10T12:15:00Z") // 4h 15m gross, minus 15m break = 4h

        val worked = TimeCalculator.calculateWorkedDuration(workDay, now)
        assertEquals(Duration.ofHours(4), worked)
    }

    @Test
    fun `calculateDayDifference with overtime`() {
        val endInstant = Instant.parse("2025-03-10T17:00:00Z") // 9 hours
        val workDay = WorkDay(
            date = baseDate,
            startTime = startInstant,
            endTime = endInstant,
            breakMinutes = 30, // 8h 30m net worked -> +30 mins overtime
            targetMinutes = 480
        )

        val diff = TimeCalculator.calculateDayDifference(workDay)
        assertEquals(Duration.ofMinutes(30), diff)
    }

    @Test
    fun `calculateDayDifference with deficit`() {
        val endInstant = Instant.parse("2025-03-10T15:00:00Z") // 7 hours
        val workDay = WorkDay(
            date = baseDate,
            startTime = startInstant,
            endTime = endInstant,
            breakMinutes = 0, // 7h net worked -> -1h (-60m) deficit
            targetMinutes = 480
        )

        val diff = TimeCalculator.calculateDayDifference(workDay)
        assertEquals(Duration.ofMinutes(-60), diff)
    }

    @Test
    fun `calculateTotalDifference sums up multiple days`() {
        val day1 = WorkDay(
            date = baseDate,
            startTime = Instant.parse("2025-03-10T08:00:00Z"),
            endTime = Instant.parse("2025-03-10T17:00:00Z"),
            breakMinutes = 0, // 9h worked -> +1h (+60m)
            targetMinutes = 480
        )
        val day2 = WorkDay(
            date = baseDate.plusDays(1),
            startTime = Instant.parse("2025-03-11T08:00:00Z"),
            endTime = Instant.parse("2025-03-11T15:00:00Z"),
            breakMinutes = 0, // 7h worked -> -1h (-60m)
            targetMinutes = 480
        )
        val day3 = WorkDay(
            date = baseDate.plusDays(2),
            startTime = Instant.parse("2025-03-12T08:00:00Z"),
            endTime = Instant.parse("2025-03-12T16:45:00Z"),
            breakMinutes = 15, // 8h 30m net worked -> +30m
            targetMinutes = 480
        )

        val totalDiff = TimeCalculator.calculateTotalDifference(listOf(day1, day2, day3))
        assertEquals(Duration.ofMinutes(30), totalDiff)
    }

    @Test
    fun `calculateTotalDifference excludes unstopped days from the past`() {
        val today = LocalDate.of(2025, 3, 12)
        val now = Instant.parse("2025-03-12T12:00:00Z")

        val pastFinished = WorkDay(
            date = LocalDate.of(2025, 3, 10),
            startTime = Instant.parse("2025-03-10T08:00:00Z"),
            endTime = Instant.parse("2025-03-10T17:00:00Z"),
            breakMinutes = 0, // +1h overtime
            targetMinutes = 480
        )

        val pastUnstopped = WorkDay(
            date = LocalDate.of(2025, 3, 11),
            startTime = Instant.parse("2025-03-11T08:00:00Z"),
            endTime = null, // Left open from yesterday!
            breakMinutes = 0,
            targetMinutes = 480
        )

        val totalDiff = TimeCalculator.calculateTotalDifference(
            workDays = listOf(pastFinished, pastUnstopped),
            now = now,
            today = today
        )

        // Should exclude pastUnstopped and only count pastFinished (+1h)
        assertEquals(Duration.ofHours(1), totalDiff)
    }

    @Test
    fun `calculateTotalDifference includes today's running day`() {
        val today = LocalDate.of(2025, 3, 12)
        val now = Instant.parse("2025-03-12T12:30:00Z") // 4h 30m gross

        val todayRunning = WorkDay(
            date = today,
            startTime = Instant.parse("2025-03-12T08:00:00Z"),
            endTime = null, // Running today
            breakMinutes = 30, // 4h net worked -> -4h deficit compared to 8h target
            targetMinutes = 480
        )

        val totalDiff = TimeCalculator.calculateTotalDifference(
            workDays = listOf(todayRunning),
            now = now,
            today = today
        )

        assertEquals(Duration.ofHours(-4), totalDiff)
    }

    @Test
    fun `formatDuration formats positive negative and zero correctly`() {
        assertEquals("8h 30m", TimeCalculator.formatDuration(Duration.ofMinutes(510)))
        assertEquals("+0h 30m", TimeCalculator.formatDuration(Duration.ofMinutes(30), includeSign = true))
        assertEquals("-1h 15m", TimeCalculator.formatDuration(Duration.ofMinutes(-75), includeSign = true))
        assertEquals("0h 0m", TimeCalculator.formatDuration(Duration.ZERO, includeSign = true))
    }
}
