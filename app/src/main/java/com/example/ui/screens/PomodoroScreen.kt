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

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ExpandableSubjectChipsRow
import com.example.ui.viewmodel.FocusModeTarget
import com.example.ui.viewmodel.PomodoroState
import com.example.ui.viewmodel.StudyViewModel
import com.example.util.AppHapticTone
import com.example.util.TranslationHelper
import com.example.util.performAppHaptic
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PomodoroScreen(
    viewModel: StudyViewModel,
    bottomBarClearance: Dp = 0.dp
) {
    val lang by viewModel.userLanguage.collectAsState()
    val selectedSubject by viewModel.selectedSubject.collectAsState()
    val pomoExamStage by viewModel.pomoExamStage.collectAsState()
    val workMinutes by viewModel.workDurationMinutes.collectAsState()
    val breakMinutes by viewModel.breakDurationMinutes.collectAsState()
    val pomodoroState by viewModel.pomodoroState.collectAsState()
    val totalSecs by viewModel.pomoTotalSeconds.collectAsState()

    val userTrack by viewModel.userTrack.collectAsState()
    val examTarget by viewModel.examTarget.collectAsState()
    val ydtLanguage by viewModel.ydtLanguage.collectAsState()
    val availableSubjects = remember(userTrack, examTarget, pomoExamStage, ydtLanguage) {
        viewModel.getPomodoroSubjects(userTrack, examTarget, pomoExamStage, ydtLanguage)
    }
    val longBreakMinutes by viewModel.longBreakMinutes.collectAsState()
    val focusLockedTarget by viewModel.focusLockedTarget.collectAsState()

    val toastEvent by viewModel.toastEvent.collectAsState()
    val context = LocalContext.current
    val view = LocalView.current

    var showPaydosNoteDialog by remember { mutableStateOf(false) }
    var paydosNoteText by remember { mutableStateOf("") }

    val isKarisik = examTarget == "YKS" && pomoExamStage == "KARISIK"
    val canStartPomodoro = when {
        isKarisik -> true
        examTarget == "YKS" -> pomoExamStage.isNotBlank() && selectedSubject.isNotBlank()
        else -> selectedSubject.isNotBlank()
    }
    val canFocusLock = pomodoroState in listOf(
        PomodoroState.WORKING,
        PomodoroState.WORK_PAUSED,
        PomodoroState.BREAKING,
        PomodoroState.BREAK_PAUSED
    )
    val isFocusLocked = focusLockedTarget == FocusModeTarget.POMODORO

    LaunchedEffect(toastEvent) {
        toastEvent?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            viewModel.clearToastEvent()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val isCompactHeight = maxHeight < 460.dp
        val ringSize = if (isCompactHeight) 156.dp else 210.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = if (isCompactHeight) 8.dp else 12.dp,
                    bottom = (if (isCompactHeight) 8.dp else 12.dp) + bottomBarClearance
                )
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.size(48.dp))
                    Text(
                        text = TranslationHelper.getTranslation("tab_pomodoro", lang),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pomo_header_title")
                    )
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (canFocusLock) {
                            IconButton(
                                onClick = {
                                    performAppHaptic(view, AppHapticTone.KEY_TAP)
                                    viewModel.toggleFocusLock(FocusModeTarget.POMODORO)
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isFocusLocked) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                    )
                                    .testTag("pomo_focus_lock_btn")
                            ) {
                                Icon(
                                    imageVector = if (isFocusLocked) Icons.Filled.Lock else Icons.Outlined.LockOpen,
                                    contentDescription = TranslationHelper.getTranslation("focus_lock_enable", lang),
                                    tint = if (isFocusLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                if (canFocusLock && isFocusLocked) {
                    Text(
                        text = TranslationHelper.getTranslation("focus_lock_armed", lang),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, bottom = 4.dp)
                            .testTag("pomo_focus_lock_armed")
                    )
                } else {
                    Spacer(modifier = Modifier.height(6.dp))
                }
                if (pomodoroState == PomodoroState.IDLE) {
                    if (examTarget == "YKS") {
                        ExamStageSelectorRow(
                            selectedStage = pomoExamStage,
                            userTrack = userTrack,
                            lang = lang,
                            tagPrefix = "pomo_stage",
                            includeMixed = true,
                            onSelectStage = { viewModel.selectPomoExamStage(it) }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    if (!isKarisik && (examTarget != "YKS" || pomoExamStage.isNotBlank())) {
                        ExpandableSubjectChipsRow(
                            subjects = availableSubjects,
                            selectedSubject = selectedSubject,
                            lang = lang,
                            tagPrefix = "pomo_subject",
                            onSelectSubject = { viewModel.selectSubject(it) },
                            modifier = Modifier.testTag("pomo_subject_list")
                        )
                    }

                    Spacer(modifier = Modifier.height(if (isCompactHeight) 10.dp else 14.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = TranslationHelper.getTranslation("pomo_slider_title", lang),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        TranslationHelper.getTranslation("pomo_work_break_fmt", lang),
                                        workMinutes,
                                        breakMinutes
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Slider(
                                value = workMinutes.toFloat(),
                                onValueChange = { viewModel.setWorkAndBreakFromSlider(it.toInt()) },
                                valueRange = 20f..60f,
                                steps = 7,
                                colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(TranslationHelper.getTranslation("pomo_min_hint", lang), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                Text(TranslationHelper.getTranslation("pomo_rec_hint", lang), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text(TranslationHelper.getTranslation("pomo_max_hint", lang), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            }
                        }
                    }
                }
            }

            if (pomodoroState != PomodoroState.IDLE) {
                Spacer(modifier = Modifier.height(if (isCompactHeight) 8.dp else 16.dp))

                PomodoroCountdownRing(
                    remainingSecondsFlow = viewModel.pomoRemainingSeconds,
                    totalSecs = totalSecs,
                    pomodoroState = pomodoroState,
                    examStage = pomoExamStage,
                    ringSize = ringSize,
                    lang = lang
                )

                Spacer(modifier = Modifier.height(if (isCompactHeight) 8.dp else 16.dp))
            } else {
                Spacer(modifier = Modifier.height(if (isCompactHeight) 12.dp else 20.dp))
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (pomodoroState) {
                    PomodoroState.IDLE -> {
                        Button(
                            onClick = {
                                performAppHaptic(view, AppHapticTone.CONFIRM)
                                viewModel.startPomodoroWork()
                            },
                            enabled = canStartPomodoro,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("pomo_start_btn"),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                TranslationHelper.getTranslation("btn_start_pomodoro", lang),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    PomodoroState.WORKING -> {
                        Button(
                            onClick = {
                                performAppHaptic(view, AppHapticTone.KEY_TAP)
                                viewModel.pausePomodoroWork()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("pomo_pause_btn"),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.Filled.Pause, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                TranslationHelper.getTranslation("btn_pause", lang),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    PomodoroState.WORK_PAUSED -> {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    performAppHaptic(view, AppHapticTone.CONFIRM)
                                    viewModel.resumePomodoroWork()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("pomo_resume_btn"),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = TranslationHelper.getTranslation("btn_continue", lang),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = {
                                    performAppHaptic(view, AppHapticTone.CONFIRM)
                                    viewModel.finishPomodoroEarly()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("pomo_end_btn"),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = TranslationHelper.getTranslation("btn_end", lang),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    PomodoroState.BLOCK_FINISHED_PROMPT -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = TranslationHelper.getTranslation("pomo_block_finished_title", lang),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        showPaydosNoteDialog = true
                                        viewModel.startBreakPhase()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(TranslationHelper.getTranslation("pomo_paydos_break_btn", lang), textAlign = TextAlign.Center)
                                }

                                Button(
                                    onClick = { viewModel.startBreakPhase() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(TranslationHelper.getTranslation("pomo_direct_break_btn", lang), textAlign = TextAlign.Center)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { viewModel.dismissDailyStatsAndResetPomodoro() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(TranslationHelper.getTranslation("pomo_finish_session", lang))
                            }
                        }
                    }

                    PomodoroState.LONG_BREAK_PROMPT -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = TranslationHelper.getTranslation("pomo_4_done_title", lang),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = TranslationHelper.getTranslation("pomo_4_done_desc", lang),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    TranslationHelper.getTranslation("pomo_long_break_label", lang),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    "$longBreakMinutes ${TranslationHelper.getTranslation("min_short", lang)}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                )
                            }
                            Slider(
                                value = longBreakMinutes.toFloat(),
                                onValueChange = { viewModel.setLongBreakMinutes(it.toInt()) },
                                valueRange = 15f..60f,
                                steps = 8,
                                colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { viewModel.startLongBreakPhase() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    TranslationHelper.getTranslation("pomo_start_long_break", lang),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }

                    PomodoroState.BREAKING -> {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.pausePomodoroBreak() },
                                modifier = Modifier
                                    .weight(1.1f)
                                    .height(52.dp),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Filled.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = TranslationHelper.getTranslation("pomo_pause_break", lang),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = { viewModel.dismissDailyStatsAndResetPomodoro() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = TranslationHelper.getTranslation("pomo_finish_session", lang),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    PomodoroState.BREAK_PAUSED -> {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { viewModel.resumeBreakTimer() },
                                modifier = Modifier
                                    .weight(1.1f)
                                    .height(52.dp),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = TranslationHelper.getTranslation("pomo_resume_break", lang),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = { viewModel.dismissDailyStatsAndResetPomodoro() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text(
                                    text = TranslationHelper.getTranslation("pomo_finish_session", lang),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    PomodoroState.SESSION_FINISHED_DAILY_STATS -> {
                        Button(
                            onClick = { viewModel.dismissDailyStatsAndResetPomodoro() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(TranslationHelper.getTranslation("ok", lang))
                        }
                    }
                }
            }
        }
    }

    if (showPaydosNoteDialog) {
        val todayStr = remember {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        }
        val moodKeys = remember {
            listOf(
                "Motive & Özgüvenli",
                "Sakin & Kararlı",
                "Odaklanmış & Güçlü",
                "Zihnen Yorgun ama Huzurlu",
                "Kaygılı / Stresli",
                "Bitkin & Dinlenme İhtiyacı",
                "Azimli & Vazgeçmeyen"
            )
        }
        var selectedMood by remember { mutableStateOf(moodKeys.first()) }

        AlertDialog(
            onDismissRequest = { showPaydosNoteDialog = false },
            title = { Text(TranslationHelper.getTranslation("paydos_dialog_title", lang)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = TranslationHelper.getTranslation("paydos_dialog_question", lang),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    moodKeys.forEach { mood ->
                        val isSel = selectedMood == mood
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                .border(
                                    width = if (isSel) 2.dp else 0.dp,
                                    color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedMood = mood }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = TranslationHelper.localizeMood(mood, lang),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal),
                                color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = TranslationHelper.getTranslation("agenda_day_note_label", lang),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = paydosNoteText,
                        onValueChange = { paydosNoteText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(90.dp),
                        placeholder = { Text(TranslationHelper.getTranslation("paydos_note_hint", lang)) }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveNoteForDate(todayStr, paydosNoteText.trim(), mood = selectedMood)
                        showPaydosNoteDialog = false
                        paydosNoteText = ""
                    }
                ) {
                    Text(TranslationHelper.getTranslation("save", lang))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPaydosNoteDialog = false }) {
                    Text(TranslationHelper.getTranslation("cancel", lang))
                }
            }
        )
    }
}

@Composable
fun ExamStageSelectorRow(
    selectedStage: String,
    userTrack: String,
    lang: String,
    tagPrefix: String,
    enabled: Boolean = true,
    includeMixed: Boolean = false,
    showCancelArrowOnSelected: Boolean = false,
    onCancelSelectedDeneme: (() -> Unit)? = null,
    onSelectStage: (String) -> Unit
) {
    val options = remember(userTrack, lang, includeMixed) {
        val secondOption = if (userTrack.trim().equals("Dil", ignoreCase = true)) {
            "YDT" to TranslationHelper.getTranslation("stage_ydt", lang)
        } else {
            "AYT" to TranslationHelper.getTranslation("stage_ayt", lang)
        }
        buildList {
            add("TYT" to TranslationHelper.getTranslation("stage_tyt", lang))
            add(secondOption)
            if (includeMixed) {
                add("KARISIK" to TranslationHelper.getTranslation("stage_karisik", lang))
            }
        }
    }

    val view = LocalView.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.forEach { (code, label) ->
            val isSel = selectedStage.equals(code, ignoreCase = true)
            val showArrow = isSel && showCancelArrowOnSelected && onCancelSelectedDeneme != null && code != "KARISIK"
            val tagCode = if (code.isBlank()) "GEN" else code
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isSel) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .border(
                        width = if (isSel) 2.dp else 1.dp,
                        color = if (isSel) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable(enabled = enabled) {
                        performAppHaptic(view, AppHapticTone.KEY_TAP)
                        if (showArrow) {
                            onCancelSelectedDeneme?.invoke()
                        } else {
                            onSelectStage(code)
                        }
                    }
                    .testTag("${tagPrefix}_$tagCode"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (showArrow) {
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = TranslationHelper.getTranslation("cancel", lang),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(18.dp)
                                .testTag("${tagPrefix}_${tagCode}_cancel_arrow")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PomodoroCountdownRing(
    remainingSecondsFlow: kotlinx.coroutines.flow.StateFlow<Int>,
    totalSecs: Int,
    pomodoroState: PomodoroState,
    examStage: String,
    ringSize: Dp,
    lang: String
) {
    val remainingSecs by remainingSecondsFlow.collectAsState()
    Box(
        modifier = Modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        val progress = if (totalSecs > 0) remainingSecs.toFloat() / totalSecs.toFloat() else 1f

        CircularProgressIndicator(
            progress = { 1f },
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surfaceVariant,
            strokeWidth = 10.dp
        )

        CircularProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxSize(),
            color = if (pomodoroState == PomodoroState.BREAKING || pomodoroState == PomodoroState.BREAK_PAUSED)
                MaterialTheme.colorScheme.secondary
            else MaterialTheme.colorScheme.primary,
            strokeWidth = 10.dp
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val h = remainingSecs / 3600
            val m = (remainingSecs % 3600) / 60
            val s = remainingSecs % 60
            val timeStr = if (h > 0) String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
            else String.format(Locale.US, "%02d:%02d", m, s)
            Text(
                text = timeStr,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.Light,
                    fontSize = if (h > 0) 36.sp else 46.sp
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(2.dp))
            val stateKey = when (pomodoroState) {
                PomodoroState.IDLE -> "pomo_state_idle"
                PomodoroState.WORKING -> "pomo_state_working"
                PomodoroState.WORK_PAUSED -> "pomo_state_paused"
                PomodoroState.BREAKING -> "pomo_state_breaking"
                PomodoroState.BREAK_PAUSED -> "pomo_state_break_paused"
                PomodoroState.BLOCK_FINISHED_PROMPT -> "pomo_state_block_done"
                PomodoroState.LONG_BREAK_PROMPT -> "pomo_state_long_break"
                PomodoroState.SESSION_FINISHED_DAILY_STATS -> "pomo_state_finished"
            }
            val stageSuffix = when {
                examStage.equals("KARISIK", ignoreCase = true) -> " • ${TranslationHelper.getTranslation("stage_karisik", lang)}"
                examStage.isNotBlank() -> " • $examStage"
                else -> ""
            }
            Text(
                text = TranslationHelper.getTranslation(stateKey, lang) + stageSuffix,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
