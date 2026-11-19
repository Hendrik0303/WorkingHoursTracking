package com.example.keysightworkinghours.notification

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object StopReminderScheduler {

    const val WORK_NAME = "workday_6pm_stop_reminder"

    fun scheduleNextReminder(context: Context) {
        val now = LocalDateTime.now()
        var targetTime = now.with(LocalTime.of(18, 0, 0, 0))

        if (now.isAfter(targetTime)) {
            targetTime = targetTime.plusDays(1)
        }

        val delayMillis = Duration.between(now, targetTime).toMillis()

        val workRequest = OneTimeWorkRequestBuilder<StopReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            workRequest
        )
    }
}
