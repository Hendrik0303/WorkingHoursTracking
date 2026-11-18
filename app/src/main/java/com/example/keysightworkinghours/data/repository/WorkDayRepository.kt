package com.example.keysightworkinghours.data.repository

import com.example.keysightworkinghours.domain.model.WorkDay
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

interface WorkDayRepository {
    fun getWorkDayFlow(date: LocalDate): Flow<WorkDay?>
    fun getAllWorkDaysFlow(): Flow<List<WorkDay>>
    suspend fun start(date: LocalDate = LocalDate.now(), now: Instant = Instant.now()): WorkDay
    suspend fun stop(date: LocalDate = LocalDate.now(), now: Instant = Instant.now()): WorkDay?
    suspend fun updateWorkDay(workDay: WorkDay)
    suspend fun updateBreakMinutes(date: LocalDate = LocalDate.now(), breakMinutes: Int)
    suspend fun updateTargetMinutes(date: LocalDate = LocalDate.now(), targetMinutes: Int)
    suspend fun deleteWorkDay(date: LocalDate)
}
