package com.example.keysightworkinghours.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.example.keysightworkinghours.MainActivity
import com.example.keysightworkinghours.R
import com.example.keysightworkinghours.data.local.AppDatabase
import com.example.keysightworkinghours.data.local.entity.toDomainModel
import com.example.keysightworkinghours.data.repository.WorkDayRepositoryImpl
import com.example.keysightworkinghours.domain.TimeCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

class WorkDayWidgetProvider : AppWidgetProvider() {

    private val providerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_WORK) {
            providerScope.launch {
                try {
                    val db = AppDatabase.getInstance(context.applicationContext)
                    val repository = WorkDayRepositoryImpl(db.workDayDao())
                    val today = LocalDate.now()
                    val now = Instant.now()
                    val todayEntity = db.workDayDao().getWorkDayByDate(today)

                    if (todayEntity != null && todayEntity.endTime == null) {
                        repository.stop(date = today, now = now)
                    } else {
                        repository.start(date = today, now = now)
                    }

                    val appWidgetManager = AppWidgetManager.getInstance(context)
                    val componentName = ComponentName(context, WorkDayWidgetProvider::class.java)
                    val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
                    for (id in appWidgetIds) {
                        updateWidget(context, appWidgetManager, id)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_WORK = "com.example.keysightworkinghours.ACTION_TOGGLE_WORK"

        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_workday_2x1)

            val mainIntent = Intent(context, MainActivity::class.java)
            val mainPendingIntent = PendingIntent.getActivity(
                context,
                0,
                mainIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_text_container, mainPendingIntent)

            val toggleIntent = Intent(context, WorkDayWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE_WORK
            }
            val togglePendingIntent = PendingIntent.getBroadcast(
                context,
                101,
                toggleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_action_button, togglePendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = AppDatabase.getInstance(context.applicationContext)
                    val today = LocalDate.now()
                    val now = Instant.now()
                    val todayEntity = db.workDayDao().getWorkDayByDate(today)

                    val isRunning = todayEntity != null && todayEntity.endTime == null
                    val workedDuration = if (todayEntity != null) {
                        TimeCalculator.calculateWorkedDuration(todayEntity.toDomainModel(), now)
                    } else {
                        Duration.ZERO
                    }
                    val dayDiff = if (todayEntity != null) {
                        TimeCalculator.calculateDayDifference(todayEntity.toDomainModel(), now)
                    } else {
                        Duration.ZERO
                    }

                    val workedText = TimeCalculator.formatDuration(workedDuration)
                    val diffText = TimeCalculator.formatDuration(dayDiff, includeSign = true)

                    views.setTextViewText(R.id.widget_worked_time, workedText)
                    views.setTextViewText(R.id.widget_diff_time, "Diff: $diffText")
                    views.setTextColor(
                        R.id.widget_diff_time,
                        if (diffText.startsWith("-")) Color.parseColor("#E57373") else Color.parseColor("#81C784")
                    )

                    if (isRunning) {
                        views.setTextViewText(R.id.widget_action_button, "STOP\nWORK")
                    } else {
                        views.setTextViewText(R.id.widget_action_button, "START\nWORK")
                    }

                    appWidgetManager.updateAppWidget(appWidgetId, views)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
}
