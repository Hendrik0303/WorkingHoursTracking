package com.example.keysightworkinghours

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.core.content.ContextCompat
import androidx.room.Room
import com.example.keysightworkinghours.data.local.AppDatabase
import com.example.keysightworkinghours.data.repository.WorkDayRepositoryImpl
import com.example.keysightworkinghours.notification.ReminderScheduler
import com.example.keysightworkinghours.notification.StopReminderScheduler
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

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Schedule the 9 AM (Start) and 6 PM (Stop) weekday reminder workers
        ReminderScheduler.scheduleNextReminder(applicationContext)
        StopReminderScheduler.scheduleNextReminder(applicationContext)

        // Request POST_NOTIFICATIONS permission on Android 13+ (API 33+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            MaterialTheme {
                WorkDayScreen(viewModel = viewModel)
            }
        }
    }
}
