package com.example.keysightworkinghours.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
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

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "working_hours.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
