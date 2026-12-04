package com.example.workinghours

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.core.content.ContextCompat
import com.example.workinghours.data.local.AppDatabase
import com.example.workinghours.data.local.DatabaseBackupHelper
import com.example.workinghours.data.repository.WorkDayRepositoryImpl
import com.example.workinghours.notification.ReminderScheduler
import com.example.workinghours.notification.StopReminderScheduler
import com.example.workinghours.notification.SundayBackupScheduler
import com.example.workinghours.ui.AppNavigation
import com.example.workinghours.ui.WorkDayViewModel

class MainActivity : ComponentActivity() {

    private val db by lazy {
        AppDatabase.getInstance(applicationContext)
    }

    private val viewModel: WorkDayViewModel by viewModels {
        WorkDayViewModel.Factory(WorkDayRepositoryImpl(db.workDayDao()))
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        ReminderScheduler.scheduleNextReminder(applicationContext)
        StopReminderScheduler.scheduleNextReminder(applicationContext)
        SundayBackupScheduler.scheduleNextSundayBackup(applicationContext)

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
            val importLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri != null) {
                    val success = DatabaseBackupHelper.importDatabase(applicationContext, uri)
                    if (success) {
                        Toast.makeText(this, "Database imported successfully!", Toast.LENGTH_LONG).show()
                        recreate()
                    } else {
                        Toast.makeText(this, "Failed to import database", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            MaterialTheme {
                AppNavigation(
                    viewModel = viewModel,
                    onExportBackup = { DatabaseBackupHelper.backupToWorkingHoursFolder(applicationContext, db) },
                    onImportBackup = { importLauncher.launch(arrayOf("*/*")) }
                )
            }
        }
    }
}
