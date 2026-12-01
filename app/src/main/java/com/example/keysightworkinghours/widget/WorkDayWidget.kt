package com.example.keysightworkinghours.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.ButtonDefaults
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.keysightworkinghours.data.local.AppDatabase
import com.example.keysightworkinghours.data.local.entity.toDomainModel
import com.example.keysightworkinghours.data.repository.WorkDayRepositoryImpl
import com.example.keysightworkinghours.domain.TimeCalculator
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

class WorkDayWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        var isRunning = false
        var workedText = "00h 00m"
        var diffText = "0h 0m"

        try {
            val db = AppDatabase.getInstance(context.applicationContext)
            val today = LocalDate.now()
            val now = Instant.now()
            val todayEntity = db.workDayDao().getWorkDayByDate(today)

            isRunning = todayEntity != null && todayEntity.endTime == null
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

            workedText = TimeCalculator.formatDuration(workedDuration)
            diffText = TimeCalculator.formatDuration(dayDiff, includeSign = true)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        provideContent {
            GlanceTheme {
                WidgetContent(
                    isRunning = isRunning,
                    workedText = workedText,
                    diffText = diffText
                )
            }
        }
    }

    @Composable
    private fun WidgetContent(
        isRunning: Boolean,
        workedText: String,
        diffText: String
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(android.graphics.Color.parseColor("#F5F5F5")))
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Keysight Hours",
                style = TextStyle(
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            )

            Spacer(modifier = GlanceModifier.height(4.dp))

            Text(
                text = workedText,
                style = TextStyle(
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp
                )
            )

            Text(
                text = "Diff: $diffText",
                style = TextStyle(
                    fontSize = 12.sp,
                    color = ColorProvider(
                        if (diffText.startsWith("-")) android.graphics.Color.parseColor("#C62828")
                        else android.graphics.Color.parseColor("#2E7D32")
                    )
                )
            )

            Spacer(modifier = GlanceModifier.height(8.dp))

            Button(
                text = if (isRunning) "STOP WORK" else "START WORK",
                onClick = actionRunCallback<ToggleWorkAction>(),
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(40.dp),
                colors = ButtonDefaults.buttonColors(
                    backgroundColor = ColorProvider(
                        if (isRunning) android.graphics.Color.parseColor("#C62828")
                        else android.graphics.Color.parseColor("#2E7D32")
                    ),
                    contentColor = ColorProvider(android.graphics.Color.WHITE)
                )
            )
        }
    }
}

class ToggleWorkAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        try {
            val db = AppDatabase.getInstance(context.applicationContext)
            val repository = WorkDayRepositoryImpl(db.workDayDao())
            val today = LocalDate.now()
            val now = Instant.now()
            val todayWorkDay = db.workDayDao().getWorkDayByDate(today)

            if (todayWorkDay != null && todayWorkDay.endTime == null) {
                repository.stop(date = today, now = now)
            } else {
                repository.start(date = today, now = now)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        WorkDayWidget().updateAll(context.applicationContext)
    }
}

class WorkDayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WorkDayWidget()
}
