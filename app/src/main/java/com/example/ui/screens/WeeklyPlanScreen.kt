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

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TodoTaskHelper
import com.example.data.model.WeeklyPlanHelper
import com.example.data.model.WeeklyPlanItem
import com.example.ui.components.ExpandableSubjectChipsRow
import com.example.ui.viewmodel.StudyViewModel
import com.example.util.AppHapticTone
import com.example.util.TranslationHelper
import com.example.util.performAppHaptic
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeeklyPlanScreen(
    viewModel: StudyViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val lang by viewModel.userLanguage.collectAsState()
    val userTrack by viewModel.userTrack.collectAsState()
    val examTarget by viewModel.examTarget.collectAsState()
    val ydtLanguage by viewModel.ydtLanguage.collectAsState()
    val allPlans by viewModel.weeklyPlans.collectAsState()
    val view = LocalView.current

    val todayKey = remember { TodoTaskHelper.todayDateKey() }
    var weekAnchorKey by remember { mutableStateOf(todayKey) }
    var selectedDateKey by remember { mutableStateOf(todayKey) }
    var dialogItem by remember { mutableStateOf<WeeklyPlanItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val locale = remember(lang) { if (lang == "TR") Locale.forLanguageTag("tr-TR") else Locale.US }
    val keyFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val dayShortFmt = remember(locale) { SimpleDateFormat("EEE", locale) }
    val dayNumFmt = remember { SimpleDateFormat("d", Locale.US) }
    val monthTitleFmt = remember(locale) { SimpleDateFormat("MMMM yyyy", locale) }

    val weekDates = remember(weekAnchorKey) { WeeklyPlanHelper.currentWeekDates(weekAnchorKey) }
    val dayItems = remember(allPlans, selectedDateKey) { WeeklyPlanHelper.itemsForDate(allPlans, selectedDateKey) }
    val weekRangeTitle = remember(weekDates, monthTitleFmt) {
        try {
            keyFmt.parse(weekDates.first())?.let { monthTitleFmt.format(it) } ?: weekAnchorKey
        } catch (_: Exception) {
            weekAnchorKey
        }
    }

    fun shiftWeek(days: Int) {
        val cal = Calendar.getInstance()
        try {
            keyFmt.parse(weekAnchorKey)?.let { cal.time = it }
        } catch (_: Exception) {
        }
        cal.add(Calendar.DAY_OF_MONTH, days)
        val newAnchor = keyFmt.format(cal.time)
        weekAnchorKey = newAnchor
        val newWeek = WeeklyPlanHelper.currentWeekDates(newAnchor)
        if (selectedDateKey !in newWeek) {
            selectedDateKey = newWeek.first()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    performAppHaptic(view, AppHapticTone.KEY_TAP)
                    dialogItem = null
                    showAddDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
                modifier = Modifier.testTag("weekly_plan_fab")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = TranslationHelper.getTranslation("plan_add_title", lang)
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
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
                        modifier = Modifier.testTag("weekly_plan_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = TranslationHelper.getTranslation("onboarding_back_btn", lang)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = TranslationHelper.getTranslation("weekly_plan_title", lang),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = weekRangeTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { shiftWeek(-7) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = TranslationHelper.getTranslation("prev_week", lang)
                        )
                    }
                    IconButton(onClick = { shiftWeek(7) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = TranslationHelper.getTranslation("next_week", lang)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 7-day strip (Mon - Sun)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    weekDates.forEach { dateKey ->
                        val parsed = remember(dateKey) {
                            try { keyFmt.parse(dateKey) } catch (_: Exception) { null }
                        }
                        val shortName = parsed?.let { dayShortFmt.format(it).take(3) } ?: ""
                        val dayNum = parsed?.let { dayNumFmt.format(it) } ?: dateKey.takeLast(2)
                        val isSelected = dateKey == selectedDateKey
                        val isToday = dateKey == todayKey
                        val count = allPlans.count { it.dateKey == dateKey }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 66.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                                    selectedDateKey = dateKey
                                }
                                .testTag("weekly_day_$dateKey"),
                            shape = RoundedCornerShape(16.dp),
                            color = when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                else -> MaterialTheme.colorScheme.surface
                            },
                            border = if (isToday && !isSelected) {
                                BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary)
                            } else {
                                BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = shortName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = dayNum,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                count == 0 -> MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                                else -> MaterialTheme.colorScheme.primary
                                            }
                                        )
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (dayItems.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = TranslationHelper.getTranslation("plan_empty_day", lang),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(dayItems, key = { it.id }) { item ->
                            val typeLabel = when (item.entryType) {
                                WeeklyPlanItem.TYPE_BRANCH_MOCK -> TranslationHelper.getTranslation("plan_type_branch", lang)
                                WeeklyPlanItem.TYPE_FULL_MOCK -> TranslationHelper.getTranslation("plan_type_full", lang)
                                else -> TranslationHelper.getTranslation("plan_type_subject", lang)
                            }
                            val titleText = when (item.entryType) {
                                WeeklyPlanItem.TYPE_FULL_MOCK -> {
                                    val st = item.examStage.ifBlank { examTarget }
                                    "$st ${TranslationHelper.getTranslation("plan_type_full", lang)}"
                                }
                                else -> TranslationHelper.localizeSubject(item.subject, lang, userTrack)
                            }

                            val hasTime = item.startTime.isNotBlank() || item.endTime.isNotBlank()
                            val timeLabel = when {
                                item.startTime.isNotBlank() && item.endTime.isNotBlank() -> "${item.startTime} - ${item.endTime}"
                                item.startTime.isNotBlank() -> item.startTime
                                item.endTime.isNotBlank() -> item.endTime
                                else -> ""
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("weekly_plan_item_${item.id}"),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = when {
                                        item.isCompleted -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                        item.priority == WeeklyPlanItem.PRIORITY_HIGH -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                    }
                                ),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (item.isCompleted) {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            performAppHaptic(view, AppHapticTone.KEY_TAP)
                                            viewModel.toggleWeeklyPlanItem(item.id)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(48.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (item.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                                            contentDescription = null,
                                            tint = if (item.isCompleted) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (hasTime) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = timeLabel,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }
                                            }
                                            if (item.examStage.isNotBlank()) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(MaterialTheme.colorScheme.secondaryContainer)
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = item.examStage,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                                    )
                                                }
                                            }
                                            if (item.priority == WeeklyPlanItem.PRIORITY_HIGH) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = TranslationHelper.getTranslation("plan_priority_high", lang),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }

                                        if (hasTime || item.examStage.isNotBlank() || item.priority == WeeklyPlanItem.PRIORITY_HIGH) {
                                            Spacer(modifier = Modifier.height(5.dp))
                                        }

                                        Text(
                                            text = titleText,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                            ),
                                            color = if (item.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant
                                            else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Text(
                                            text = if (item.topic.isNotBlank()) "$typeLabel • ${item.topic}" else typeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        if (item.targetQuestions > 0 || item.targetMinutes > 0) {
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                if (item.targetQuestions > 0) {
                                                    Text(
                                                        text = String.format(Locale.US, TranslationHelper.getTranslation("plan_q_fmt", lang), item.targetQuestions),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                if (item.targetMinutes > 0) {
                                                    Text(
                                                        text = String.format(Locale.US, TranslationHelper.getTranslation("plan_min_fmt", lang), item.targetMinutes),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }

                                        if (item.note.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = item.note,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            performAppHaptic(view, AppHapticTone.KEY_TAP)
                                            dialogItem = item
                                            showAddDialog = true
                                        }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = TranslationHelper.getTranslation("edit", lang),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                                            viewModel.deleteWeeklyPlanItem(item.id)
                                        }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = TranslationHelper.getTranslation("delete", lang),
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(16.dp)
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
    }

    if (showAddDialog) {
        WeeklyPlanEditorDialog(
            viewModel = viewModel,
            lang = lang,
            examTarget = examTarget,
            userTrack = userTrack,
            ydtLanguage = ydtLanguage,
            initialDateKey = dialogItem?.dateKey ?: selectedDateKey,
            existingItem = dialogItem,
            onDismiss = {
                showAddDialog = false
                dialogItem = null
            },
            onSave = { saved ->
                viewModel.upsertWeeklyPlanItem(saved)
                selectedDateKey = saved.dateKey
                weekAnchorKey = saved.dateKey
                showAddDialog = false
                dialogItem = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeeklyPlanEditorDialog(
    viewModel: StudyViewModel,
    lang: String,
    examTarget: String,
    userTrack: String,
    ydtLanguage: String,
    initialDateKey: String,
    existingItem: WeeklyPlanItem?,
    onDismiss: () -> Unit,
    onSave: (WeeklyPlanItem) -> Unit
) {
    val context = LocalContext.current
    val keyFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    val availableStages = remember(examTarget, userTrack) {
        when (examTarget) {
            "YKS" -> buildList {
                add("TYT")
                add("AYT")
                if (userTrack.trim().equals("Dil", ignoreCase = true)) {
                    add("YDT")
                }
            }
            "LGS" -> listOf("SÖZEL", "SAYISAL")
            "KPSS" -> listOf("GY-GK", "ALAN")
            else -> listOf("TYT", "AYT")
        }
    }

    var dateKey by remember { mutableStateOf(existingItem?.dateKey ?: initialDateKey) }
    var stage by remember {
        mutableStateOf(
            existingItem?.examStage?.takeIf { it in availableStages } ?: availableStages.first()
        )
    }
    var entryType by remember {
        mutableStateOf(existingItem?.entryType ?: WeeklyPlanItem.TYPE_SUBJECT)
    }
    var subject by remember { mutableStateOf(existingItem?.subject.orEmpty()) }
    var topic by remember { mutableStateOf(existingItem?.topic.orEmpty()) }
    var startTime by remember { mutableStateOf(existingItem?.startTime.orEmpty()) }
    var endTime by remember { mutableStateOf(existingItem?.endTime.orEmpty()) }
    var targetQuestionsText by remember {
        mutableStateOf(existingItem?.targetQuestions?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var targetMinutesText by remember {
        mutableStateOf(existingItem?.targetMinutes?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var priority by remember { mutableStateOf(existingItem?.priority ?: WeeklyPlanItem.PRIORITY_NORMAL) }
    var note by remember { mutableStateOf(existingItem?.note.orEmpty()) }

    val subjects = remember(userTrack, examTarget, stage, ydtLanguage) {
        viewModel.getSubjectsForTrackAndStage(userTrack, examTarget, stage, ydtLanguage)
    }

    fun pickTime(initial: String, onPicked: (String) -> Unit) {
        val nowCal = Calendar.getInstance()
        val parts = initial.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: nowCal.get(Calendar.HOUR_OF_DAY)
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                onPicked(String.format(Locale.US, "%02d:%02d", hourOfDay, minute))
            },
            h,
            m,
            true
        ).show()
    }

    fun pickDate() {
        val cal = Calendar.getInstance()
        try {
            keyFmt.parse(dateKey)?.let { cal.time = it }
        } catch (_: Exception) {
        }
        DatePickerDialog(
            context,
            { _, y, m, d ->
                val c = Calendar.getInstance().apply {
                    set(y, m, d, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                dateKey = keyFmt.format(c.time)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    val canSave = entryType == WeeklyPlanItem.TYPE_FULL_MOCK || subject.isNotBlank()

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
                .padding(horizontal = 18.dp, vertical = 22.dp),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (existingItem == null) {
                            TranslationHelper.getTranslation("plan_add_title", lang)
                        } else {
                            TranslationHelper.getTranslation("plan_edit_title", lang)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = TranslationHelper.getTranslation("cancel", lang),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Date picker button (clearly outlined & themed)
                    OutlinedButton(
                        onClick = { pickDate() },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("weekly_plan_date_btn")
                    ) {
                        Icon(
                            Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(dateKey, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    }

                    // Optional Time Range section (no hardcoded 09:00-10:00!)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = TranslationHelper.getTranslation("plan_time_section_label", lang),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (startTime.isNotBlank() || endTime.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        startTime = ""
                                        endTime = ""
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = TranslationHelper.getTranslation("plan_clear_time", lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { pickTime(startTime) { startTime = it } },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (startTime.isNotBlank()) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("weekly_plan_start_time_btn")
                            ) {
                                Icon(
                                    Icons.Filled.AccessTime,
                                    contentDescription = null,
                                    tint = if (startTime.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = startTime.ifBlank { TranslationHelper.getTranslation("plan_start_time_placeholder", lang) },
                                    color = if (startTime.isNotBlank()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = { pickTime(endTime.ifBlank { startTime }) { endTime = it } },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (endTime.isNotBlank()) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("weekly_plan_end_time_btn")
                            ) {
                                Icon(
                                    Icons.Filled.AccessTime,
                                    contentDescription = null,
                                    tint = if (endTime.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = endTime.ifBlank { TranslationHelper.getTranslation("plan_end_time_placeholder", lang) },
                                    color = if (endTime.isNotBlank()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Stage chips (TYT / AYT / YDT, etc.)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableStages.forEach { st ->
                            val isSel = stage == st
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        stage = st
                                        subject = ""
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text(
                                        text = st,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Entry type chips (Ders / Branş Denemesi / Genel Deneme)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val typeOptions = listOf(
                            WeeklyPlanItem.TYPE_SUBJECT to TranslationHelper.getTranslation("plan_type_subject", lang),
                            WeeklyPlanItem.TYPE_BRANCH_MOCK to TranslationHelper.getTranslation("plan_type_branch", lang),
                            WeeklyPlanItem.TYPE_FULL_MOCK to TranslationHelper.getTranslation("plan_type_full", lang)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            typeOptions.take(2).forEach { (typeKey, label) ->
                                val isSel = entryType == typeKey
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { entryType = typeKey }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        val (fullKey, fullLabel) = typeOptions.last()
                        val isFullSel = entryType == fullKey
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isFullSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, if (isFullSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { entryType = fullKey }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Text(
                                    text = fullLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isFullSel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (entryType != WeeklyPlanItem.TYPE_FULL_MOCK) {
                        Text(
                            text = TranslationHelper.getTranslation("plan_subject_label", lang),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        ExpandableSubjectChipsRow(
                            subjects = subjects,
                            selectedSubject = subject,
                            lang = lang,
                            tagPrefix = "plan_subj",
                            useFlowLayout = false,
                            onSelectSubject = { subject = it }
                        )
                    }

                    // Detailed topic field
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text(TranslationHelper.getTranslation("plan_topic_hint", lang)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("weekly_plan_topic_input")
                    )

                    // Optional targets: Question count & Minutes
                    Text(
                        text = TranslationHelper.getTranslation("plan_targets_label", lang),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = targetQuestionsText,
                            onValueChange = { s -> targetQuestionsText = s.filter { it.isDigit() }.take(4) },
                            label = { Text(TranslationHelper.getTranslation("plan_target_questions_hint", lang)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("weekly_plan_questions_input")
                        )
                        OutlinedTextField(
                            value = targetMinutesText,
                            onValueChange = { s -> targetMinutesText = s.filter { it.isDigit() }.take(3) },
                            label = { Text(TranslationHelper.getTranslation("plan_target_minutes_hint", lang)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("weekly_plan_minutes_input")
                        )
                    }

                    // Priority selector
                    Text(
                        text = TranslationHelper.getTranslation("plan_priority_label", lang),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            WeeklyPlanItem.PRIORITY_LOW to TranslationHelper.getTranslation("plan_priority_low", lang),
                            WeeklyPlanItem.PRIORITY_NORMAL to TranslationHelper.getTranslation("plan_priority_normal", lang),
                            WeeklyPlanItem.PRIORITY_HIGH to TranslationHelper.getTranslation("plan_priority_high", lang)
                        ).forEach { (pKey, pLabel) ->
                            val isSel = priority == pKey
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { priority = pKey }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                    Text(
                                        text = pLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(TranslationHelper.getTranslation("plan_note_hint", lang)) },
                        singleLine = false,
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(0.8f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(TranslationHelper.getTranslation("cancel", lang))
                    }
                    Button(
                        enabled = canSave,
                        shape = RoundedCornerShape(14.dp),
                        onClick = {
                            onSave(
                                WeeklyPlanItem(
                                    id = existingItem?.id ?: UUID.randomUUID().toString(),
                                    dateKey = dateKey,
                                    examStage = stage,
                                    entryType = entryType,
                                    subject = if (entryType == WeeklyPlanItem.TYPE_FULL_MOCK) "" else subject,
                                    topic = topic.trim(),
                                    startTime = startTime,
                                    endTime = endTime,
                                    targetQuestions = targetQuestionsText.toIntOrNull() ?: 0,
                                    targetMinutes = targetMinutesText.toIntOrNull() ?: 0,
                                    priority = priority,
                                    note = note.trim(),
                                    isCompleted = existingItem?.isCompleted ?: false
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1.2f)
                            .heightIn(min = 48.dp)
                            .testTag("weekly_plan_save_btn")
                    ) {
                        Text(TranslationHelper.getTranslation("save", lang), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
