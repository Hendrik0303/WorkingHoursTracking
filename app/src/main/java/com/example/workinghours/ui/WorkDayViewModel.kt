package com.example.workinghours.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.workinghours.data.repository.WorkDayRepository
import com.example.workinghours.domain.TimeCalculator
import com.example.workinghours.domain.model.WorkDay
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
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

    // Pre-calculated sum of all completed past days (computed ONCE when database rows change)
    private val pastCompletedDiffFlow: Flow<Duration> = repository.getAllWorkDaysFlow().map { allDays ->
        val todayDate = LocalDate.now()
        allDays
            .filter { it.date != todayDate && it.endTime != null }
            .fold(Duration.ZERO) { acc, day ->
                acc.plus(TimeCalculator.calculateDayDifference(day))
            }
    }

    val homeUiState: StateFlow<HomeUiState> = combine(
        repository.getAllWorkDaysFlow(),
        pastCompletedDiffFlow,
        tickerFlow
    ) { allDays, pastCompletedDiff, now ->
        val todayDate = LocalDate.now()
        val todayWorkDay = allDays.find { it.date == todayDate }
        val isRunning = todayWorkDay != null && todayWorkDay.endTime == null

        val unstoppedPastDay = allDays.find { it.date < todayDate && it.endTime == null }
        val hasUnstoppedPastDays = unstoppedPastDay != null

        val workedDuration = if (todayWorkDay != null) {
            TimeCalculator.calculateWorkedDuration(todayWorkDay, now)
        } else {
            Duration.ZERO
        }

        val dayDifference = if (todayWorkDay != null) {
            TimeCalculator.calculateDayDifference(todayWorkDay, now)
        } else {
            Duration.ZERO
        }

        // Fast O(1) addition every second: cached past sum + today's live difference
        val totalDifference = pastCompletedDiff.plus(dayDifference)

        HomeUiState(
            todayWorkDay = todayWorkDay,
            isRunning = isRunning,
            workedDuration = workedDuration,
            dayDifference = dayDifference,
            totalDifference = totalDifference,
            hasUnstoppedPastDays = hasUnstoppedPastDays,
            unstoppedPastDay = unstoppedPastDay
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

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
