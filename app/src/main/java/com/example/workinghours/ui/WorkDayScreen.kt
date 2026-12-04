package com.example.workinghours.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.workinghours.domain.TimeCalculator
import com.example.workinghours.domain.model.WorkDay
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

@Composable
fun AppNavigation(
    viewModel: WorkDayViewModel,
    onExportBackup: () -> String?,
    onImportBackup: () -> Unit
) {
    var currentScreen by rememberSaveable { mutableStateOf(Screen.HOME) }

    BackHandler(enabled = currentScreen == Screen.HISTORY) {
        currentScreen = Screen.HOME
    }

    when (currentScreen) {
        Screen.HOME -> HomeScreen(
            viewModel = viewModel,
            onNavigateToHistory = { currentScreen = Screen.HISTORY },
            onExportBackup = onExportBackup,
            onImportBackup = onImportBackup
        )
        Screen.HISTORY -> HistoryScreen(
            viewModel = viewModel,
            onNavigateBack = { currentScreen = Screen.HOME }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: WorkDayViewModel,
    onNavigateToHistory: () -> Unit,
    onExportBackup: () -> String?,
    onImportBackup: () -> Unit
) {
    val homeUiState by viewModel.homeUiState.collectAsState()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Working Hours",
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    TextButton(
                        onClick = {
                            val path = onExportBackup()
                            if (path != null) {
                                Toast.makeText(context, "Backup saved to: $path", Toast.LENGTH_LONG).show()
                            } else {
                                Toast.makeText(context, "Failed to export backup", Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        Text(
                            text = "Export DB",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    TextButton(onClick = onImportBackup) {
                        Text(
                            text = "Import DB",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (homeUiState.hasUnstoppedPastDays && homeUiState.unstoppedPastDay != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "⚠️ Vergangenen Tag nicht gestoppt",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFC62828),
                                fontSize = 15.sp
                            )
                            Text(
                                text = "${homeUiState.unstoppedPastDay!!.date}: Bitte Endzeit eintragen",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFC62828)
                            )
                        }
                        Button(
                            onClick = onNavigateToHistory,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
                        ) {
                            Text("Korrigieren", fontSize = 12.sp)
                        }
                    }
                }
            }

            TodayStatusCard(
                homeUiState = homeUiState,
                onStartClick = { viewModel.startWork() },
                onStopClick = { viewModel.stopWork() },
                onBreakSelected = { viewModel.updateBreakMinutes(it) }
            )

            TotalSummaryCard(totalDifference = homeUiState.totalDifference)

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = onNavigateToHistory,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(
                    text = "View History & Edit Days →",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: WorkDayViewModel,
    onNavigateBack: () -> Unit
) {
    val historyList by viewModel.historyUiState.collectAsState()

    var editingWorkDay by remember { mutableStateOf<WorkDay?>(null) }
    var deletingWorkDay by remember { mutableStateOf<WorkDay?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Work Days History",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    TextButton(onClick = onNavigateBack) {
                        Text("← Back", fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (historyList.isEmpty()) {
                item {
                    Text(
                        text = "No work days recorded yet.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(historyList, key = { it.date.toString() }) { day ->
                    WorkDayHistoryItem(
                        workDay = day,
                        onEditClick = { editingWorkDay = day },
                        onDeleteClick = { deletingWorkDay = day }
                    )
                }
            }
        }
    }

    editingWorkDay?.let { dayToEdit ->
        EditWorkDayDialog(
            workDay = dayToEdit,
            onDismiss = { editingWorkDay = null },
            onSave = { updatedDay ->
                viewModel.updateWorkDay(updatedDay)
                editingWorkDay = null
            }
        )
    }

    deletingWorkDay?.let { dayToDelete ->
        DeleteConfirmDialog(
            workDay = dayToDelete,
            onDismiss = { deletingWorkDay = null },
            onConfirm = {
                viewModel.deleteWorkDay(dayToDelete.date)
                deletingWorkDay = null
            }
        )
    }
}

@Composable
fun TodayStatusCard(
    homeUiState: HomeUiState,
    onStartClick: () -> Unit,
    onStopClick: () -> Unit,
    onBreakSelected: (Int) -> Unit
) {
    val todayDateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy"))

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = todayDateStr,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (homeUiState.isRunning) Color(0xFF2E7D32) else Color(0xFF757575)
            ) {
                Text(
                    text = if (homeUiState.isRunning) "● RUNNING" else "STOPPED",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            val totalSecs = abs(homeUiState.workedDuration.seconds)
            val hours = totalSecs / 3600
            val minutes = (totalSecs % 3600) / 60
            val seconds = totalSecs % 60
            val timerText = String.format(Locale.getDefault(), "%02dh %02dm %02ds", hours, minutes, seconds)

            Text(
                text = timerText,
                fontSize = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            val diffFormatted = TimeCalculator.formatDuration(homeUiState.dayDifference, includeSign = true)
            val diffColor = when {
                homeUiState.dayDifference.isNegative -> Color(0xFFC62828)
                !homeUiState.dayDifference.isZero -> Color(0xFF2E7D32)
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            Text(
                text = "Target (8h) Difference: $diffFormatted",
                fontWeight = FontWeight.SemiBold,
                color = diffColor,
                fontSize = 16.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            if (homeUiState.isRunning) {
                Button(
                    onClick = onStopClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("STOP WORK", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onStartClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                ) {
                    val label = if (homeUiState.todayWorkDay != null && homeUiState.todayWorkDay.endTime != null) "RESUME WORK" else "START WORK"
                    Text(label, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (homeUiState.todayWorkDay != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Break Time (Minutes):",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0, 15, 30, 45, 60).forEach { mins ->
                        val isSelected = homeUiState.todayWorkDay.breakMinutes == mins
                        FilterChip(
                            selected = isSelected,
                            onClick = { onBreakSelected(mins) },
                            label = { Text("${mins}m") }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TotalSummaryCard(totalDifference: Duration) {
    val formatted = TimeCalculator.formatDuration(totalDifference, includeSign = true)
    val isOvertime = !totalDifference.isNegative && !totalDifference.isZero
    val isDeficit = totalDifference.isNegative

    val bgColor = when {
        isOvertime -> Color(0xFFE8F5E9)
        isDeficit -> Color(0xFFFFEBEE)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    val textColor = when {
        isOvertime -> Color(0xFF2E7D32)
        isDeficit -> Color(0xFFC62828)
        else -> MaterialTheme.colorScheme.onSurface
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Total Combined Balance",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (isDeficit) "Deficit Across All Days" else "Overtime Across All Days",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = formatted,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }
    }
}

@Composable
fun WorkDayHistoryItem(
    workDay: WorkDay,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())
    val startStr = timeFormatter.format(workDay.startTime)
    val endStr = workDay.endTime?.let { timeFormatter.format(it) } ?: "In Progress"

    val workedDuration = TimeCalculator.calculateWorkedDuration(workDay)
    val dayDiff = TimeCalculator.calculateDayDifference(workDay)

    val workedFormatted = TimeCalculator.formatDuration(workedDuration)
    val diffFormatted = TimeCalculator.formatDuration(dayDiff, includeSign = true)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = workDay.date.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onEditClick) {
                        Text("Edit")
                    }
                    TextButton(
                        onClick = onDeleteClick,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Delete")
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Time: $startStr - $endStr  |  Break: ${workDay.breakMinutes}m",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = "Worked: $workedFormatted  (Diff: $diffFormatted)",
                style = MaterialTheme.typography.bodySmall,
                color = if (dayDiff.isNegative) Color(0xFFC62828) else Color(0xFF2E7D32),
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun EditWorkDayDialog(
    workDay: WorkDay,
    onDismiss: () -> Unit,
    onSave: (WorkDay) -> Unit
) {
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())

    var startTimeStr by remember { mutableStateOf(timeFormatter.format(workDay.startTime)) }
    var endTimeStr by remember { mutableStateOf(workDay.endTime?.let { timeFormatter.format(it) } ?: "") }
    var breakMinutesStr by remember { mutableStateOf(workDay.breakMinutes.toString()) }
    var targetMinutesStr by remember { mutableStateOf(workDay.targetMinutes.toString()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Edit Day (${workDay.date})",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                OutlinedTextField(
                    value = startTimeStr,
                    onValueChange = { startTimeStr = it },
                    label = { Text("Start Time (HH:mm)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = endTimeStr,
                    onValueChange = { endTimeStr = it },
                    label = { Text("End Time (HH:mm, empty if running)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = breakMinutesStr,
                    onValueChange = { breakMinutesStr = it },
                    label = { Text("Break Minutes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = targetMinutesStr,
                    onValueChange = { targetMinutesStr = it },
                    label = { Text("Target Minutes (e.g. 480 for 8h)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedStart = parseTimeToInstant(workDay.date, startTimeStr)
                    val parsedEnd = if (endTimeStr.isBlank()) null else parseTimeToInstant(workDay.date, endTimeStr)
                    val parsedBreak = breakMinutesStr.toIntOrNull() ?: 0
                    val parsedTarget = targetMinutesStr.toIntOrNull() ?: 480

                    if (parsedStart == null) {
                        errorMessage = "Invalid Start Time format (use HH:mm)"
                        return@Button
                    }
                    if (endTimeStr.isNotBlank() && parsedEnd == null) {
                        errorMessage = "Invalid End Time format (use HH:mm)"
                        return@Button
                    }

                    onSave(
                        workDay.copy(
                            startTime = parsedStart,
                            endTime = parsedEnd,
                            breakMinutes = parsedBreak,
                            targetMinutes = parsedTarget
                        )
                    )
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun DeleteConfirmDialog(
    workDay: WorkDay,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete Entry?", fontWeight = FontWeight.Bold) },
        text = {
            Text("Are you sure you want to delete the recorded work day for ${workDay.date}?")
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun parseTimeToInstant(date: LocalDate, timeStr: String): Instant? {
    return try {
        val time = LocalTime.parse(timeStr.trim())
        val localDateTime = date.atTime(time)
        localDateTime.atZone(ZoneId.systemDefault()).toInstant()
    } catch (_: Exception) {
        null
    }
}
