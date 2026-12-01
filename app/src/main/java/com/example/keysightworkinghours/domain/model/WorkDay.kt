package com.example.keysightworkinghours.domain.model

import java.time.Instant
import java.time.LocalDate

data class WorkDay(
    val date: LocalDate,
    val startTime: Instant,
    val endTime: Instant? = null,
    val breakMinutes: Int = 30,
    val targetMinutes: Int = 480
)
