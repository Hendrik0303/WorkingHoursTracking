package com.example.keysightworkinghours.notification

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.TimeUnit

object SundayBackupScheduler {

    const val WORK_NAME = "sunday_database_backup"

    fun scheduleNextSundayBackup(context: Context) {
        val now = LocalDateTime.now()
        var nextSunday = now.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
            .with(LocalTime.of(12, 0, 0, 0))

        if (now.isAfter(nextSunday)) {
            nextSunday = nextSunday.plusWeeks(1)
        }

        val delayMillis = Duration.between(now, nextSunday).toMillis()

        val workRequest = OneTimeWorkRequestBuilder<SundayBackupWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            workRequest
        )
    }
}
