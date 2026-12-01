package com.example.keysightworkinghours.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.keysightworkinghours.data.local.AppDatabase
import com.example.keysightworkinghours.data.local.entity.toDomainModel
import com.example.keysightworkinghours.data.repository.WorkDayRepositoryImpl
import com.example.keysightworkinghours.domain.TimeCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate

class WorkTimerTileService : TileService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val db by lazy {
        AppDatabase.getInstance(applicationContext)
    }

    private val repository by lazy {
        WorkDayRepositoryImpl(db.workDayDao())
    }

    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()
        serviceScope.launch {
            val today = LocalDate.now()
            val now = Instant.now()
            val todayWorkDay = db.workDayDao().getWorkDayByDate(today)

            if (todayWorkDay != null && todayWorkDay.endTime == null) {
                repository.stop(date = today, now = now)
            } else {
                repository.start(date = today, now = now)
            }

            updateTileState()
        }
    }

    private fun updateTileState() {
        val tile = qsTile ?: return
        serviceScope.launch {
            val today = LocalDate.now()
            val now = Instant.now()
            val todayEntity = db.workDayDao().getWorkDayByDate(today)

            if (todayEntity != null && todayEntity.endTime == null) {
                val workedDuration = TimeCalculator.calculateWorkedDuration(todayEntity.toDomainModel(), now)
                val formatted = TimeCalculator.formatDuration(workedDuration)

                tile.state = Tile.STATE_ACTIVE
                tile.label = "Work: $formatted"
                tile.subtitle = "Tap to Stop"
            } else {
                tile.state = Tile.STATE_INACTIVE
                tile.label = "Work Timer"
                tile.subtitle = "Tap to Start"
            }
            tile.updateTile()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
