package com.example.keysightworkinghours

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.room.Room
import com.example.keysightworkinghours.data.local.AppDatabase
import com.example.keysightworkinghours.data.repository.WorkDayRepositoryImpl
import com.example.keysightworkinghours.ui.WorkDayScreen
import com.example.keysightworkinghours.ui.WorkDayViewModel

class MainActivity : ComponentActivity() {

    private val db by lazy {
        Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "working_hours.db"
        ).build()
    }

    private val viewModel: WorkDayViewModel by viewModels {
        WorkDayViewModel.Factory(WorkDayRepositoryImpl(db.workDayDao()))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                WorkDayScreen(viewModel = viewModel)
            }
        }
    }
}
