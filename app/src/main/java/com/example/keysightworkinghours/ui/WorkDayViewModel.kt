package com.example.keysightworkinghours.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.keysightworkinghours.data.repository.WorkDayRepository
import com.example.keysightworkinghours.domain.TimeCalculator
import com.example.keysightworkinghours.domain.model.WorkDay
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate

class WorkDayViewModel(
    private val repository: WorkDayRepository
) : ViewModel() {

    private val tickerFlow = flow {
        while (true) {
            emit(Instant.now())
            delay(1000)
        }
    }

    // Dashboard State (Updated every second for timer without re-rendering history list)
    val homeUiState: StateFlow<HomeUiState> = combine(
        repository.getAllWorkDaysFlow(),
        tickerFlow
    ) { allDays, now ->
        val todayDate = LocalDate.now()
        val todayWorkDay = allDays.find { it.date == todayDate }
        val isRunning = todayWorkDay != null && todayWorkDay.endTime == null

        val workedDuration = if (todayWorkDay != null) {
            TimeCalculator.calculateWorkedDuration(todayWorkDay, now)
        } else {
            java.time.Duration.ZERO
        }

        val dayDifference = if (todayWorkDay != null) {
            TimeCalculator.calculateDayDifference(todayWorkDay, now)
        } else {
            java.time.Duration.ZERO
        }

        val totalDifference = TimeCalculator.calculateTotalDifference(allDays, now)

        HomeUiState(
            todayWorkDay = todayWorkDay,
            isRunning = isRunning,
            workedDuration = workedDuration,
            dayDifference = dayDifference,
            totalDifference = totalDifference
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    // History List State (Only updates when DB rows change, independent of 1-sec timer ticks)
    val historyUiState: StateFlow<List<WorkDay>> = repository.getAllWorkDaysFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun startWork() {
        viewModelScope.launch {
            repository.start(date = LocalDate.now(), now = Instant.now())
        }
    }

    fun stopWork() {
        viewModelScope.launch {
            repository.stop(date = LocalDate.now(), now = Instant.now())
        }
    }

    fun updateWorkDay(workDay: WorkDay) {
        viewModelScope.launch {
            repository.updateWorkDay(workDay)
        }
    }

    fun updateBreakMinutes(breakMinutes: Int) {
        viewModelScope.launch {
            repository.updateBreakMinutes(date = LocalDate.now(), breakMinutes = breakMinutes)
        }
    }

    fun deleteWorkDay(date: LocalDate) {
        viewModelScope.launch {
            repository.deleteWorkDay(date)
        }
    }

    class Factory(private val repository: WorkDayRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return WorkDayViewModel(repository) as T
        }
    }
}
