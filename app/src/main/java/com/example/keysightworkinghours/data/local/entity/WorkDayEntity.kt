package com.example.keysightworkinghours.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.keysightworkinghours.domain.model.WorkDay
import java.time.Instant
import java.time.LocalDate

@Entity(tableName = "work_days")
data class WorkDayEntity(
    @PrimaryKey
    val date: LocalDate,
    val startTime: Instant,
    val endTime: Instant? = null,
    val breakMinutes: Int = 30,
    val targetMinutes: Int = 480
)

fun WorkDayEntity.toDomainModel(): WorkDay {
    return WorkDay(
        date = date,
        startTime = startTime,
        endTime = endTime,
        breakMinutes = breakMinutes,
        targetMinutes = targetMinutes
    )
}

fun WorkDay.toEntity(): WorkDayEntity {
    return WorkDayEntity(
        date = date,
        startTime = startTime,
        endTime = endTime,
        breakMinutes = breakMinutes,
        targetMinutes = targetMinutes
    )
}
