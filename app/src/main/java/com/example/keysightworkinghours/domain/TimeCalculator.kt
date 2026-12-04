package com.example.keysightworkinghours.domain

import com.example.keysightworkinghours.domain.model.WorkDay
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlin.math.abs

object TimeCalculator {

    /**
     * Calculates the net worked duration for a [WorkDay] subtracting break minutes.
     * If [WorkDay.endTime] is null, uses [now] as temporary end time.
     */
    fun calculateWorkedDuration(workDay: WorkDay, now: Instant = Instant.now()): Duration {
        val effectiveEnd = workDay.endTime ?: now
        if (effectiveEnd.isBefore(workDay.startTime)) {
            return Duration.ZERO
        }
        val grossDuration = Duration.between(workDay.startTime, effectiveEnd)
        val breakDuration = Duration.ofMinutes(workDay.breakMinutes.toLong())
        val netDuration = grossDuration.minus(breakDuration)
        return if (netDuration.isNegative) Duration.ZERO else netDuration
    }

    /**
     * Calculates the difference between worked duration and target duration for a single day.
     * Positive means overtime, negative means deficit.
     */
    fun calculateDayDifference(workDay: WorkDay, now: Instant = Instant.now()): Duration {
        val worked = calculateWorkedDuration(workDay, now)
        val target = Duration.ofMinutes(workDay.targetMinutes.toLong())
        return worked.minus(target)
    }

    /**
     * Calculates the total overtime/deficit across all provided [WorkDay]s.
     * Open days prior to [today] are excluded from the cumulative total to prevent infinite runaway time.
     */
    fun calculateTotalDifference(
        workDays: List<WorkDay>,
        now: Instant = Instant.now(),
        today: LocalDate = LocalDate.now()
    ): Duration {
        return workDays
            .filter { it.endTime != null || it.date == today }
            .fold(Duration.ZERO) { total, day ->
                total.plus(calculateDayDifference(day, now))
            }
    }

    /**
     * Formats a [Duration] into a readable string like "8h 30m", "+0h 30m", or "-1h 15m".
     */
    fun formatDuration(duration: Duration, includeSign: Boolean = false): String {
        val isNegative = duration.isNegative
        val absMinutes = abs(duration.toMinutes())
        val hours = absMinutes / 60
        val minutes = absMinutes % 60

        val sign = when {
            isNegative -> "-"
            includeSign && !duration.isZero -> "+"
            else -> ""
        }
        return "${sign}${hours}h ${minutes}m"
    }
}
