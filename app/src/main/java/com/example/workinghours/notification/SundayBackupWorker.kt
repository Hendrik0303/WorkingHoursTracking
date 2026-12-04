package com.example.workinghours.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.workinghours.data.local.AppDatabase
import com.example.workinghours.data.local.DatabaseBackupHelper

class SundayBackupWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val db = AppDatabase.getInstance(applicationContext)
        DatabaseBackupHelper.backupToWorkingHoursFolder(applicationContext, db)

        SundayBackupScheduler.scheduleNextSundayBackup(applicationContext)

        return Result.success()
    }
}
