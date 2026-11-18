package com.example.keysightworkinghours.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.keysightworkinghours.data.local.dao.WorkDayDao
import com.example.keysightworkinghours.data.local.entity.WorkDayEntity

@Database(
    entities = [WorkDayEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun workDayDao(): WorkDayDao
}
