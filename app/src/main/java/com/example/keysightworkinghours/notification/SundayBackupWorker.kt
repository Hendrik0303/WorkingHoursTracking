package com.example.keysightworkinghours.notification

import android.content.Context
import androidx.room.Room
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.keysightworkinghours.data.local.AppDatabase
import com.example.keysightworkinghours.data.local.DatabaseBackupHelper

class SundayBackupWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val db = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "working_hours.db"
        ).build()

        DatabaseBackupHelper.backupToKeysightFolder(applicationContext, db)
        db.close()

        // Reschedule for next Sunday
        SundayBackupScheduler.scheduleNextSundayBackup(applicationContext)

        return Result.success()
    }
}
