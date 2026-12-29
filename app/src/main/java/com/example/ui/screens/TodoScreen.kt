/*
 * Başlayalım
 * Copyright (C) 2026 Ali Erdem Şenol
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.example.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TodoTask
import com.example.data.model.TodoTaskHelper
import com.example.ui.viewmodel.StudyViewModel
import com.example.util.AppHapticTone
import com.example.util.TranslationHelper
import com.example.util.performAppHaptic
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun TodoScreen(
    viewModel: StudyViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val lang by viewModel.userLanguage.collectAsState()
    val allTasks by viewModel.todoTasks.collectAsState()
    val context = LocalContext.current
    val view = LocalView.current

    val todayKey = remember { TodoTaskHelper.todayDateKey() }
    var selectedDateKey by remember { mutableStateOf(todayKey) }
    var newTaskText by remember { mutableStateOf("") }
    var newReminderHour by remember { mutableStateOf<Int?>(null) }
    var newReminderMinute by remember { mutableStateOf<Int?>(null) }
    var editingTask by remember { mutableStateOf<TodoTask?>(null) }
    var pendingTimePickAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingTimePickAction?.invoke()
        } else {
            Toast.makeText(
                context,
                TranslationHelper.getTranslation("notif_permission_needed", lang),
                Toast.LENGTH_SHORT
            ).show()
        }
        pendingTimePickAction = null
    }

    fun openTimePicker(initialHour: Int?, initialMinute: Int?, onPicked: (Int, Int) -> Unit) {
        val launchPicker = {
            val cal = Calendar.getInstance()
            val h = initialHour ?: cal.get(Calendar.HOUR_OF_DAY)
            val m = initialMinute ?: ((cal.get(Calendar.MINUTE) + 5) % 60)
            TimePickerDialog(
                context,
                { _, pickedHour, pickedMinute -> onPicked(pickedHour, pickedMinute) },
                h,
                m,
                true
            ).show()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingTimePickAction = launchPicker
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            launchPicker()
        }
    }

    val locale = remember(lang) { if (lang == "TR") Locale.forLanguageTag("tr-TR") else Locale.US }
    val keyFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val displayFmt = remember(locale) { SimpleDateFormat("d MMMM EEEE", locale) }

    val selectedDateDisplay = remember(selectedDateKey, displayFmt) {
        try {
            keyFmt.parse(selectedDateKey)?.let { displayFmt.format(it) } ?: selectedDateKey
        } catch (_: Exception) {
            selectedDateKey
        }
    }

    val tasksForDay = remember(allTasks, selectedDateKey) {
        TodoTaskHelper.tasksForDate(allTasks, selectedDateKey)
    }

    val todayStartMillis = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val isViewingToday = selectedDateKey <= todayKey

    fun shiftDate(days: Int) {
        val cal = Calendar.getInstance()
        try {
            keyFmt.parse(selectedDateKey)?.let { cal.time = it }
        } catch (_: Exception) {
        }
        cal.add(Calendar.DAY_OF_MONTH, days)
        val candidate = keyFmt.format(cal.time)
        selectedDateKey = if (candidate < todayKey) todayKey else candidate
    }

    fun openDatePicker(currentKey: String, onPicked: (String) -> Unit) {
        val cal = Calendar.getInstance()
        try {
            keyFmt.parse(currentKey)?.let { cal.time = it }
        } catch (_: Exception) {
        }
        val dialog = DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val pickedCal = Calendar.getInstance().apply {
                    set(year, month, dayOfMonth, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val candidate = keyFmt.format(pickedCal.time)
                onPicked(if (candidate < todayKey) todayKey else candidate)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )
        dialog.datePicker.minDate = todayStartMillis
        dialog.show()
    }

    val lineAccentColor = MaterialTheme.colorScheme.primary
    val notebookSurface = MaterialTheme.colorScheme.surface
    val notebookBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    val doneCount = tasksForDay.count { it.isDone }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                        onBack()
                    },
                    modifier = Modifier.testTag("todo_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = TranslationHelper.getTranslation("onboarding_back_btn", lang)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = TranslationHelper.getTranslation("todo_title", lang),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            TranslationHelper.getTranslation("todo_progress_fmt", lang),
                            doneCount,
                            tasksForDay.size
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (!isViewingToday) {
                    OutlinedButton(
                        onClick = {
                            performAppHaptic(view, AppHapticTone.KEY_TAP)
                            selectedDateKey = todayKey
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("todo_today_btn")
                    ) {
                        Text(
                            text = TranslationHelper.getTranslation("todo_back_today_btn", lang),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Date selector bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        enabled = !isViewingToday,
                        onClick = {
                            performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                            shiftDate(-1)
                        },
                        modifier = Modifier.testTag("todo_prev_day_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = TranslationHelper.getTranslation("prev_day", lang),
                            tint = if (isViewingToday) {
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.28f)
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            }
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                performAppHaptic(view, AppHapticTone.KEY_TAP)
                                openDatePicker(selectedDateKey) { selectedDateKey = it }
                            }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = selectedDateDisplay,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = {
                            performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                            shiftDate(1)
                        },
                        modifier = Modifier.testTag("todo_next_day_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = TranslationHelper.getTranslation("next_day", lang),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick add task bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newTaskText,
                    onValueChange = { newTaskText = it },
                    placeholder = { Text(TranslationHelper.getTranslation("todo_input_hint", lang)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("todo_input_field")
                )
                IconButton(
                    onClick = {
                        performAppHaptic(view, AppHapticTone.KEY_TAP)
                        openTimePicker(newReminderHour, newReminderMinute) { h, m ->
                            newReminderHour = h
                            newReminderMinute = m
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (newReminderHour != null && newReminderMinute != null) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            }
                        )
                        .testTag("todo_reminder_pick_btn")
                ) {
                    Icon(
                        imageVector = if (newReminderHour != null && newReminderMinute != null) {
                            Icons.Filled.NotificationsActive
                        } else {
                            Icons.Outlined.NotificationsNone
                        },
                        contentDescription = TranslationHelper.getTranslation("todo_reminder_cd", lang),
                        tint = if (newReminderHour != null && newReminderMinute != null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
                Button(
                    onClick = {
                        val trimmed = newTaskText.trim()
                        if (trimmed.isNotEmpty()) {
                            performAppHaptic(view, AppHapticTone.CONFIRM)
                            viewModel.addTodoTask(trimmed, selectedDateKey, newReminderHour, newReminderMinute)
                            newTaskText = ""
                            newReminderHour = null
                            newReminderMinute = null
                        }
                    },
                    enabled = newTaskText.isNotBlank(),
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("todo_add_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = TranslationHelper.getTranslation("todo_add_cd", lang)
                    )
                }
            }

            if (newReminderHour != null && newReminderMinute != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = String.format(Locale.US, "%02d:%02d", newReminderHour, newReminderMinute),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            IconButton(
                                onClick = {
                                    performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                                    newReminderHour = null
                                    newReminderMinute = null
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("todo_reminder_clear_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = TranslationHelper.getTranslation("todo_reminder_clear", lang),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Lined Notebook Sheet (accent/primary colored lines in BOTH light & dark modes)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("todo_notebook_sheet"),
                shape = RoundedCornerShape(22.dp),
                color = notebookSurface,
                tonalElevation = 1.dp,
                border = BorderStroke(1.dp, notebookBorder)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Background ruled lines drawn in app's primary accent color
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val marginX = 48.dp.toPx()
                        val lineSpacing = 54.dp.toPx()
                        val startY = 54.dp.toPx()

                        // Vertical notebook margin line
                        drawLine(
                            color = lineAccentColor.copy(alpha = 0.44f),
                            start = Offset(marginX, 0f),
                            end = Offset(marginX, size.height),
                            strokeWidth = 1.5.dp.toPx()
                        )
                        // Subtle double margin detail
                        drawLine(
                            color = lineAccentColor.copy(alpha = 0.16f),
                            start = Offset(marginX + 4.dp.toPx(), 0f),
                            end = Offset(marginX + 4.dp.toPx(), size.height),
                            strokeWidth = 1.dp.toPx()
                        )

                        // Horizontal notebook lines across full page
                        var y = startY
                        while (y < size.height) {
                            drawLine(
                                color = lineAccentColor.copy(alpha = 0.30f),
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1.dp.toPx()
                            )
                            y += lineSpacing
                        }
                    }

                    if (tasksForDay.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 58.dp, end = 20.dp, top = 28.dp),
                            contentAlignment = Alignment.TopStart
                        ) {
                            Text(
                                text = TranslationHelper.getTranslation("todo_empty_hint", lang),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    lineHeight = 26.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 0.dp, bottom = 24.dp)
                        ) {
                            items(tasksForDay, key = { it.id }) { task ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 54.dp)
                                        .clickable {
                                            performAppHaptic(view, AppHapticTone.KEY_TAP)
                                            viewModel.toggleTodoTask(task.id)
                                        }
                                        .padding(end = 4.dp)
                                        .testTag("todo_item_${task.id}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Checkbox sits in the left margin column
                                    Box(
                                        modifier = Modifier
                                            .width(48.dp)
                                            .heightIn(min = 48.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (task.isDone) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                                            contentDescription = if (task.isDone) {
                                                TranslationHelper.getTranslation("todo_done_cd", lang)
                                            } else {
                                                TranslationHelper.getTranslation("todo_pending_cd", lang)
                                            },
                                            tint = if (task.isDone) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontWeight = if (task.isDone) FontWeight.Normal else FontWeight.Medium,
                                                textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None
                                            ),
                                            color = if (task.isDone) {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        task.formattedReminderTime()?.let { reminderTime ->
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (task.isDone) {
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                                } else {
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                                }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.NotificationsActive,
                                                        contentDescription = null,
                                                        tint = if (task.isDone) {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        } else {
                                                            MaterialTheme.colorScheme.primary
                                                        },
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = reminderTime,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            fontFeatureSettings = "tnum"
                                                        ),
                                                        color = if (task.isDone) {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        } else {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        },
                                                        modifier = Modifier.testTag("todo_reminder_badge_${task.id}")
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            performAppHaptic(view, AppHapticTone.KEY_TAP)
                                            editingTask = task
                                        },
                                        modifier = Modifier.testTag("todo_edit_${task.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = TranslationHelper.getTranslation("edit", lang),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                                            viewModel.deleteTodoTask(task.id)
                                        },
                                        modifier = Modifier.testTag("todo_delete_${task.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = TranslationHelper.getTranslation("delete", lang),
                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingTask?.let { task ->
        var editTitle by remember(task.id) { mutableStateOf(task.title) }
        var editDateKey by remember(task.id) { mutableStateOf(task.dateKey) }
        var editReminderHour by remember(task.id) { mutableStateOf(task.reminderHour) }
        var editReminderMinute by remember(task.id) { mutableStateOf(task.reminderMinute) }
        AlertDialog(
            onDismissRequest = { editingTask = null },
            title = { Text(TranslationHelper.getTranslation("todo_edit_title", lang), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        label = { Text(TranslationHelper.getTranslation("todo_input_hint", lang)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { openDatePicker(editDateKey) { editDateKey = it } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(editDateKey)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                openTimePicker(editReminderHour, editReminderMinute) { h, m ->
                                    editReminderHour = h
                                    editReminderMinute = m
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("todo_edit_reminder_btn")
                        ) {
                            Icon(
                                imageVector = if (editReminderHour != null && editReminderMinute != null) {
                                    Icons.Filled.NotificationsActive
                                } else {
                                    Icons.Outlined.NotificationsNone
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (editReminderHour != null && editReminderMinute != null) {
                                    String.format(Locale.US, "%02d:%02d", editReminderHour, editReminderMinute)
                                } else {
                                    TranslationHelper.getTranslation("todo_reminder_set", lang)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (editReminderHour != null && editReminderMinute != null) {
                            IconButton(
                                onClick = {
                                    performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                                    editReminderHour = null
                                    editReminderMinute = null
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("todo_edit_reminder_clear_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = TranslationHelper.getTranslation("todo_reminder_clear", lang)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = editTitle.isNotBlank(),
                    onClick = {
                        viewModel.updateTodoTask(task.id, editTitle.trim(), editDateKey, editReminderHour, editReminderMinute)
                        editingTask = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(TranslationHelper.getTranslation("save", lang))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingTask = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(TranslationHelper.getTranslation("cancel", lang))
                }
            }
        )
    }
}
