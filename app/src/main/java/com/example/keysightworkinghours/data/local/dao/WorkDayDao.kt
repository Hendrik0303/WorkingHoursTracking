package com.example.keysightworkinghours.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import com.example.keysightworkinghours.data.local.entity.WorkDayEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface WorkDayDao {

    @Upsert
    suspend fun upsertWorkDay(workDay: WorkDayEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkDay(workDay: WorkDayEntity)

    @Update
    suspend fun updateWorkDay(workDay: WorkDayEntity)

    @Delete
    suspend fun deleteWorkDay(workDay: WorkDayEntity)

    @Query("DELETE FROM work_days WHERE date = :date")
    suspend fun deleteWorkDayByDate(date: LocalDate)

    @Query("SELECT * FROM work_days WHERE date = :date")
    suspend fun getWorkDayByDate(date: LocalDate): WorkDayEntity?

    @Query("SELECT * FROM work_days WHERE date = :date")
    fun getWorkDayByDateFlow(date: LocalDate): Flow<WorkDayEntity?>

    @Query("SELECT * FROM work_days WHERE endTime IS NULL")
    suspend fun getUnstoppedWorkDays(): List<WorkDayEntity>

    @Query("SELECT * FROM work_days ORDER BY date DESC")
    fun getAllWorkDaysFlow(): Flow<List<WorkDayEntity>>

    @Query("DELETE FROM work_days")
    suspend fun deleteAll()
}
