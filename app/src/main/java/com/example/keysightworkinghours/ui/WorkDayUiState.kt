package com.example.keysightworkinghours.ui

import com.example.keysightworkinghours.domain.model.WorkDay
import java.time.Duration

data class WorkDayUiState(
    val todayWorkDay: WorkDay? = null,
    val isRunning: Boolean = false,
    val workedDuration: Duration = Duration.ZERO,
    val dayDifference: Duration = Duration.ZERO,
    val totalDifference: Duration = Duration.ZERO,
    val allWorkDays: List<WorkDay> = emptyList()
)
