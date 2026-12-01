package com.example.keysightworkinghours.data.repository

import com.example.keysightworkinghours.data.local.dao.WorkDayDao
import com.example.keysightworkinghours.data.local.entity.WorkDayEntity
import com.example.keysightworkinghours.data.local.entity.toDomainModel
import com.example.keysightworkinghours.data.local.entity.toEntity
import com.example.keysightworkinghours.domain.model.WorkDay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate

class WorkDayRepositoryImpl(
    private val dao: WorkDayDao
) : WorkDayRepository {

    override fun getWorkDayFlow(date: LocalDate): Flow<WorkDay?> {
        return dao.getWorkDayByDateFlow(date).map { entity ->
            entity?.toDomainModel()
        }
    }

    override fun getAllWorkDaysFlow(): Flow<List<WorkDay>> {
        return dao.getAllWorkDaysFlow().map { list ->
            list.map { it.toDomainModel() }
        }
    }

    override suspend fun start(date: LocalDate, now: Instant): WorkDay {
        val existing = dao.getWorkDayByDate(date)
        val updatedEntity = if (existing == null) {
            WorkDayEntity(
                date = date,
                startTime = now,
                endTime = null,
                breakMinutes = 30
            )
        } else if (existing.endTime != null) {
            existing.copy(endTime = null)
        } else {
            existing
        }

        dao.upsertWorkDay(updatedEntity)
        return updatedEntity.toDomainModel()
    }

    override suspend fun stop(date: LocalDate, now: Instant): WorkDay? {
        val existing = dao.getWorkDayByDate(date) ?: return null
        val updatedEntity = existing.copy(endTime = now)
        dao.upsertWorkDay(updatedEntity)
        return updatedEntity.toDomainModel()
    }

    override suspend fun updateWorkDay(workDay: WorkDay) {
        dao.upsertWorkDay(workDay.toEntity())
    }

    override suspend fun updateBreakMinutes(date: LocalDate, breakMinutes: Int) {
        val existing = dao.getWorkDayByDate(date) ?: return
        val updatedEntity = existing.copy(breakMinutes = breakMinutes)
        dao.upsertWorkDay(updatedEntity)
    }

    override suspend fun updateTargetMinutes(date: LocalDate, targetMinutes: Int) {
        val existing = dao.getWorkDayByDate(date) ?: return
        val updatedEntity = existing.copy(targetMinutes = targetMinutes)
        dao.upsertWorkDay(updatedEntity)
    }

    override suspend fun deleteWorkDay(date: LocalDate) {
        dao.deleteWorkDayByDate(date)
    }
}
