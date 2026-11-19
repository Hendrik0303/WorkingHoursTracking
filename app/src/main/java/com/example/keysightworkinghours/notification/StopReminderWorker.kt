package com.example.keysightworkinghours.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.room.Room
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.keysightworkinghours.MainActivity
import com.example.keysightworkinghours.R
import com.example.keysightworkinghours.data.local.AppDatabase
import java.time.DayOfWeek
import java.time.LocalDate

class StopReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val today = LocalDate.now()
        val dayOfWeek = today.dayOfWeek

        // Only process on Monday to Friday
        if (dayOfWeek != DayOfWeek.SATURDAY && dayOfWeek != DayOfWeek.SUNDAY) {
            val db = Room.databaseBuilder(
                applicationContext,
                AppDatabase::class.java,
                "working_hours.db"
            ).build()

            val todayWorkDay = db.workDayDao().getWorkDayByDate(today)
            db.close()

            val isRunning = todayWorkDay != null && todayWorkDay.endTime == null

            // If a workday IS running at 6 PM (stop not pressed), send notification
            if (isRunning) {
                showNotification()
            }
        }

        // Reschedule for next 6 PM check
        StopReminderScheduler.scheduleNextReminder(applicationContext)

        return Result.success()
    }

    private fun showNotification() {
        val channelId = "workday_reminder_channel"
        val notificationId = 1002
        val notificationManager =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Workday Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reminders at 6:00 PM on weekdays if workday is still running"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Workday Still Running")
            .setContentText("You haven't stopped your workday timer yet. Tap to stop tracking.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(notificationId, notification)
    }
}
