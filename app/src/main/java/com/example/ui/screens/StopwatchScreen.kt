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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.SavedBookEntry
import com.example.data.model.SavedBookHelper
import com.example.ui.components.ExpandableSubjectChipsRow
import com.example.ui.viewmodel.FocusModeTarget
import com.example.ui.viewmodel.StopwatchLap
import com.example.ui.viewmodel.StudyViewModel
import com.example.util.AppHapticTone
import com.example.util.TranslationHelper
import com.example.util.performAppHaptic
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StopwatchScreen(viewModel: StudyViewModel) {
    val lang by viewModel.userLanguage.collectAsState()
    val stopwatchSubject by viewModel.stopwatchSubject.collectAsState()
    val stopwatchExamStage by viewModel.stopwatchExamStage.collectAsState()
    val isRunning by viewModel.stopwatchIsRunning.collectAsState()
    val elapsedMillis by viewModel.stopwatchElapsedMillis.collectAsState()
    val laps by viewModel.stopwatchLaps.collectAsState()
    val focusLockedTarget by viewModel.focusLockedTarget.collectAsState()
    val saveDialogTrigger by viewModel.openStopwatchSaveDialogTrigger.collectAsState()

    val userTrack by viewModel.userTrack.collectAsState()
    val examTarget by viewModel.examTarget.collectAsState()
    val ydtLanguage by viewModel.ydtLanguage.collectAsState()
    val savedBooks by viewModel.savedBooks.collectAsState()
    val view = LocalView.current
    val availableSubjects = remember(userTrack, examTarget, stopwatchExamStage, ydtLanguage) {
        viewModel.getSubjectsForTrackAndStage(userTrack, examTarget, stopwatchExamStage, ydtLanguage)
    }

    var showSaveStageDialog by remember { mutableStateOf(false) }

    LaunchedEffect(saveDialogTrigger) {
        if (saveDialogTrigger > 0) {
            if (viewModel.stopwatchElapsedMillis.value > 0L) {
                showSaveStageDialog = true
            }
            viewModel.consumeStopwatchSaveDialogRequest()
        }
    }

    val isKarisik = examTarget == "YKS" && stopwatchExamStage == "KARISIK"
    val canStartStopwatch = if (examTarget == "YKS") {
        isKarisik || (stopwatchExamStage.isNotBlank() && stopwatchSubject.isNotBlank())
    } else {
        stopwatchSubject.isNotBlank()
    }
    val isFocusLocked = focusLockedTarget == FocusModeTarget.STOPWATCH
    val canFocusLock = isRunning || elapsedMillis > 0L

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val isCompactHeight = maxHeight < 460.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp, vertical = if (isCompactHeight) 8.dp else 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.size(48.dp))
                Text(
                    text = TranslationHelper.getTranslation("stopwatch_title", lang),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (canFocusLock) {
                        IconButton(
                            onClick = {
                                performAppHaptic(view, AppHapticTone.KEY_TAP)
                                viewModel.toggleFocusLock(FocusModeTarget.STOPWATCH)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isFocusLocked) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                )
                                .testTag("stopwatch_focus_lock_btn")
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

            Spacer(modifier = Modifier.height(6.dp))

            if (examTarget == "YKS") {
                ExamStageSelectorRow(
                    selectedStage = stopwatchExamStage,
                    userTrack = userTrack,
                    lang = lang,
                    tagPrefix = "stopwatch_stage",
                    enabled = !isRunning,
                    includeMixed = true,
                    onSelectStage = { viewModel.setStopwatchExamStage(it) }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (!isKarisik && (examTarget != "YKS" || stopwatchExamStage.isNotBlank())) {
                ExpandableSubjectChipsRow(
                    subjects = availableSubjects,
                    selectedSubject = stopwatchSubject,
                    lang = lang,
                    tagPrefix = "stopwatch_subject",
                    enabled = !isRunning,
                    onSelectSubject = { viewModel.setStopwatchSubject(it) },
                    modifier = Modifier.testTag("stopwatch_subject_list")
                )
            }

            Spacer(modifier = Modifier.height(if (isCompactHeight) 8.dp else 14.dp))

            // Isolated clock display so high-frequency ticks never recompose subject chips, buttons, or lap lists
            StopwatchClockCard(
                elapsedMillisFlow = viewModel.stopwatchElapsedMillis,
                isCompactHeight = isCompactHeight
            )

            if (isFocusLocked && canFocusLock) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = TranslationHelper.getTranslation("focus_lock_armed", lang),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("stopwatch_focus_lock_armed")
                )
            }

            Spacer(modifier = Modifier.height(if (isCompactHeight) 10.dp else 14.dp))

            StopwatchActionControls(
                isRunning = isRunning,
                canStart = canStartStopwatch,
                elapsedMillisFlow = viewModel.stopwatchElapsedMillis,
                lang = lang,
                onStart = {
                    performAppHaptic(view, AppHapticTone.CONFIRM)
                    viewModel.startStopwatch()
                },
                onPause = {
                    performAppHaptic(view, AppHapticTone.KEY_TAP)
                    viewModel.pauseStopwatch()
                },
                onLap = {
                    performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                    viewModel.addStopwatchLap()
                },
                onSave = {
                    performAppHaptic(view, AppHapticTone.KEY_TAP)
                    showSaveStageDialog = true
                },
                onDelete = {
                    performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                    viewModel.resetStopwatch()
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (laps.isNotEmpty()) {
                val lapPrefix = TranslationHelper.getTranslation("stopwatch_lap_prefix", lang)
                val totalPrefix = TranslationHelper.getTranslation("stopwatch_total_prefix", lang)
                val reversedLaps = remember(laps) { laps.reversed() }

                Text(
                    text = TranslationHelper.getTranslation("stopwatch_laps_title", lang),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                )

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(reversedLaps, key = { it.lapNumber }) { lap ->
                        StopwatchLapRow(lap = lap, lapPrefix = lapPrefix, totalPrefix = totalPrefix)
                    }
                }
            }
        }
    }

    if (showSaveStageDialog) {
        var dialogStage by remember(showSaveStageDialog, stopwatchExamStage) {
            mutableStateOf(viewModel.normalizeStageForTrack(stopwatchExamStage, allowMixed = true))
        }
        val dialogSubjects = remember(userTrack, examTarget, dialogStage, ydtLanguage) {
            viewModel.getSubjectsForTrackAndStage(
                userTrack,
                examTarget,
                dialogStage.ifBlank { "TYT" },
                ydtLanguage
            )
        }
        var dialogSubject by remember(showSaveStageDialog, stopwatchSubject, dialogStage) {
            mutableStateOf(
                when {
                    dialogStage == "KARISIK" -> "Karışık"
                    examTarget == "YKS" && dialogStage.isBlank() -> ""
                    stopwatchSubject in dialogSubjects -> stopwatchSubject
                    else -> ""
                }
            )
        }
        var beforeLastLapSubject by remember(showSaveStageDialog) { mutableStateOf<String?>(null) }
        var afterLastLapSubject by remember(showSaveStageDialog) { mutableStateOf<String?>(null) }
        var singleBookInput by remember(showSaveStageDialog) { mutableStateOf("") }
        var singlePublisherInput by remember(showSaveStageDialog) { mutableStateOf("") }
        var beforeLapBookInput by remember(showSaveStageDialog) { mutableStateOf("") }
        var beforeLapPublisherInput by remember(showSaveStageDialog) { mutableStateOf("") }
        var afterLapBookInput by remember(showSaveStageDialog) { mutableStateOf("") }
        var afterLapPublisherInput by remember(showSaveStageDialog) { mutableStateOf("") }
        var reviewTopicInput by remember(showSaveStageDialog) { mutableStateOf("") }
        var testCountInput by remember(showSaveStageDialog) { mutableStateOf("") }
        var questionCountInput by remember(showSaveStageDialog) { mutableStateOf("") }

        val canConfirmSave = when {
            dialogStage == "KARISIK" -> true
            examTarget == "YKS" -> dialogStage.isNotBlank() && dialogSubject.isNotBlank()
            else -> dialogSubject.isNotBlank()
        }

        val lastLapMs = laps.lastOrNull()?.totalTimeMillis?.coerceAtMost(elapsedMillis) ?: 0L
        val beforeLastLapSec = (lastLapMs / 1000L).coerceAtLeast(0L)
        val afterLastLapSec = ((elapsedMillis - lastLapMs).coerceAtLeast(0L) / 1000L)

        AlertDialog(
            onDismissRequest = { showSaveStageDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 520.dp),
            title = {
                Text(
                    text = TranslationHelper.getTranslation("save_session_dialog_title", lang),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 480.dp)
                        .verticalScroll(rememberScrollState())
                        .testTag("stopwatch_save_stage_dialog")
                ) {
                    if (examTarget == "YKS") {
                        Text(
                            text = TranslationHelper.getTranslation("save_session_stage_prompt", lang),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ExamStageSelectorRow(
                            selectedStage = dialogStage,
                            userTrack = userTrack,
                            lang = lang,
                            tagPrefix = "stopwatch_dialog_stage",
                            includeMixed = true,
                            onSelectStage = { nextStage ->
                                dialogStage = nextStage
                                dialogSubject = if (nextStage == "KARISIK") {
                                    "Karışık"
                                } else {
                                    val valid = viewModel.getSubjectsForTrackAndStage(
                                        userTrack,
                                        examTarget,
                                        nextStage,
                                        ydtLanguage
                                    )
                                    if (dialogSubject in valid) dialogSubject else ""
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    if (dialogStage == "KARISIK") {
                        if (laps.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = TranslationHelper.getTranslation("sw_lap_segments_optional_hint", lang),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            StopwatchOptionalLapSubjectSelector(
                                title = "${TranslationHelper.getTranslation("sw_before_last_lap", lang)} (${formatSegmentDuration(beforeLastLapSec)})",
                                selectedSubject = beforeLastLapSubject,
                                subjects = dialogSubjects,
                                lang = lang,
                                sectionTag = "stopwatch_karisik_before_lap_section",
                                tagPrefix = "sw_before_lap",
                                onSelect = { beforeLastLapSubject = it }
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            StopwatchBookSwitchField(
                                value = beforeLapBookInput,
                                onValueChange = { beforeLapBookInput = it },
                                publisherValue = beforeLapPublisherInput,
                                onPublisherChange = { beforeLapPublisherInput = it },
                                savedBooks = savedBooks,
                                examStage = "",
                                subject = beforeLastLapSubject ?: "",
                                lang = lang,
                                label = TranslationHelper.getTranslation("agenda_book_label", lang),
                                hint = TranslationHelper.getTranslation("agenda_book_hint", lang),
                                testTag = "sw_before_book_input",
                                publisherTag = "sw_before_publisher_input"
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            StopwatchOptionalLapSubjectSelector(
                                title = "${TranslationHelper.getTranslation("sw_after_last_lap", lang)} (${formatSegmentDuration(afterLastLapSec)})",
                                selectedSubject = afterLastLapSubject,
                                subjects = dialogSubjects,
                                lang = lang,
                                sectionTag = "stopwatch_karisik_after_lap_section",
                                tagPrefix = "sw_after_lap",
                                onSelect = { afterLastLapSubject = it }
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            StopwatchBookSwitchField(
                                value = afterLapBookInput,
                                onValueChange = { afterLapBookInput = it },
                                publisherValue = afterLapPublisherInput,
                                onPublisherChange = { afterLapPublisherInput = it },
                                savedBooks = savedBooks,
                                examStage = "",
                                subject = afterLastLapSubject ?: "",
                                lang = lang,
                                label = TranslationHelper.getTranslation("agenda_book_label", lang),
                                hint = TranslationHelper.getTranslation("agenda_book_hint", lang),
                                testTag = "sw_after_book_input",
                                publisherTag = "sw_after_publisher_input"
                            )
                        } else {
                            Spacer(modifier = Modifier.height(10.dp))
                            StopwatchBookSwitchField(
                                value = singleBookInput,
                                onValueChange = { singleBookInput = it },
                                publisherValue = singlePublisherInput,
                                onPublisherChange = { singlePublisherInput = it },
                                savedBooks = savedBooks,
                                examStage = "",
                                subject = "",
                                lang = lang,
                                label = TranslationHelper.getTranslation("agenda_book_label", lang),
                                hint = TranslationHelper.getTranslation("agenda_book_hint", lang),
                                testTag = "stopwatch_single_book_input",
                                publisherTag = "stopwatch_publisher_input"
                            )
                        }
                    } else if (examTarget != "YKS" || dialogStage.isNotBlank()) {
                        Text(
                            text = TranslationHelper.getTranslation("save_session_subject_prompt", lang),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ExpandableSubjectChipsRow(
                            subjects = dialogSubjects,
                            selectedSubject = dialogSubject,
                            lang = lang,
                            tagPrefix = "stopwatch_dialog_subject",
                            useFlowLayout = true,
                            chipCornerRadiusDp = 14,
                            onSelectSubject = { dialogSubject = it }
                        )

                        if (laps.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = TranslationHelper.getTranslation("sw_lap_book_switch_hint", lang),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("stopwatch_allmodes_lap_split_section")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            StopwatchOptionalLapSubjectSelector(
                                title = "${TranslationHelper.getTranslation("sw_before_last_lap", lang)} (${formatSegmentDuration(beforeLastLapSec)})",
                                selectedSubject = beforeLastLapSubject,
                                subjects = dialogSubjects,
                                lang = lang,
                                sectionTag = "stopwatch_mode_before_lap_section",
                                tagPrefix = "sw_before_lap",
                                onSelect = { beforeLastLapSubject = it },
                                defaultNoneLabel = TranslationHelper.localizeSubject(dialogSubject, lang, userTrack)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            StopwatchBookSwitchField(
                                value = beforeLapBookInput,
                                onValueChange = { beforeLapBookInput = it },
                                publisherValue = beforeLapPublisherInput,
                                onPublisherChange = { beforeLapPublisherInput = it },
                                savedBooks = savedBooks,
                                examStage = if (examTarget == "YKS") dialogStage else "",
                                subject = beforeLastLapSubject ?: dialogSubject,
                                lang = lang,
                                label = TranslationHelper.getTranslation("agenda_book_label", lang),
                                hint = TranslationHelper.getTranslation("agenda_book_hint", lang),
                                testTag = "sw_before_book_input",
                                publisherTag = "sw_before_publisher_input"
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            StopwatchOptionalLapSubjectSelector(
                                title = "${TranslationHelper.getTranslation("sw_after_last_lap", lang)} (${formatSegmentDuration(afterLastLapSec)})",
                                selectedSubject = afterLastLapSubject,
                                subjects = dialogSubjects,
                                lang = lang,
                                sectionTag = "stopwatch_mode_after_lap_section",
                                tagPrefix = "sw_after_lap",
                                onSelect = { afterLastLapSubject = it },
                                defaultNoneLabel = TranslationHelper.localizeSubject(dialogSubject, lang, userTrack)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            StopwatchBookSwitchField(
                                value = afterLapBookInput,
                                onValueChange = { afterLapBookInput = it },
                                publisherValue = afterLapPublisherInput,
                                onPublisherChange = { afterLapPublisherInput = it },
                                savedBooks = savedBooks,
                                examStage = if (examTarget == "YKS") dialogStage else "",
                                subject = afterLastLapSubject ?: dialogSubject,
                                lang = lang,
                                label = TranslationHelper.getTranslation("agenda_book_label", lang),
                                hint = TranslationHelper.getTranslation("agenda_book_hint", lang),
                                testTag = "sw_after_book_input",
                                publisherTag = "sw_after_publisher_input"
                            )
                        } else {
                            Spacer(modifier = Modifier.height(12.dp))
                            StopwatchBookSwitchField(
                                value = singleBookInput,
                                onValueChange = { singleBookInput = it },
                                publisherValue = singlePublisherInput,
                                onPublisherChange = { singlePublisherInput = it },
                                savedBooks = savedBooks,
                                examStage = if (examTarget == "YKS") dialogStage else "",
                                subject = dialogSubject,
                                lang = lang,
                                label = TranslationHelper.getTranslation("agenda_book_label", lang),
                                hint = TranslationHelper.getTranslation("agenda_book_hint", lang),
                                testTag = "stopwatch_single_book_input",
                                publisherTag = "stopwatch_publisher_input"
                            )
                        }
                    }

                    if (dialogStage == "KARISIK" || examTarget != "YKS" || dialogStage.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = reviewTopicInput,
                            onValueChange = { reviewTopicInput = it },
                            label = { Text(TranslationHelper.getTranslation("sw_review_topic_optional", lang)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("stopwatch_review_topic_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = testCountInput,
                                onValueChange = { raw -> testCountInput = raw.filter { it.isDigit() }.take(3) },
                                label = {
                                    Text(
                                        text = TranslationHelper.getTranslation("sw_test_count_optional", lang),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("stopwatch_test_count_input"),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = questionCountInput,
                                onValueChange = { raw -> questionCountInput = raw.filter { it.isDigit() }.take(4) },
                                label = {
                                    Text(
                                        text = TranslationHelper.getTranslation("sw_question_count_optional", lang),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("stopwatch_question_count_input"),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        performAppHaptic(view, AppHapticTone.CONFIRM)
                        val finalStage = if (examTarget == "YKS") dialogStage else ""
                        val finalSubject = if (finalStage == "KARISIK") "Karışık" else dialogSubject
                        val hasCustomLapSelection = laps.isNotEmpty() && (
                            beforeLastLapSubject != null ||
                                afterLastLapSubject != null ||
                                beforeLapBookInput.isNotBlank() ||
                                beforeLapPublisherInput.isNotBlank() ||
                                afterLapBookInput.isNotBlank() ||
                                afterLapPublisherInput.isNotBlank()
                            )
                        val parsedTestCount = testCountInput.toIntOrNull() ?: 0
                        val parsedQuestionCount = questionCountInput.toIntOrNull() ?: 0
                        val cleanReview = reviewTopicInput.trim()

                        showSaveStageDialog = false
                        viewModel.setStopwatchExamStage(finalStage)
                        if (finalStage != "KARISIK") {
                            viewModel.setStopwatchSubject(finalSubject)
                        }

                        if (hasCustomLapSelection) {
                            val totalSec = (elapsedMillis / 1000L).coerceAtLeast(1L)
                            val effBeforeSec = if (afterLastLapSec > 0L) beforeLastLapSec.coerceAtLeast(1L) else totalSec
                            val effAfterSec = if (afterLastLapSec > 0L) (totalSec - effBeforeSec).coerceAtLeast(1L) else 0L
                            val bSubj = beforeLastLapSubject ?: finalSubject
                            val aSubj = afterLastLapSubject ?: finalSubject
                            val bBook = beforeLapBookInput.trim()
                            val bPub = beforeLapPublisherInput.trim()
                            val aBook = afterLapBookInput.trim()
                            val aPub = afterLapPublisherInput.trim()
                            val (segments, books, pubs) = when {
                                effAfterSec <= 0L -> Triple(listOf(bSubj to totalSec), listOf(bBook), listOf(bPub))
                                bSubj == aSubj && bBook == aBook && bPub == aPub ->
                                    Triple(listOf(bSubj to totalSec), listOf(bBook), listOf(bPub))
                                else -> Triple(
                                    listOf(bSubj to effBeforeSec, aSubj to effAfterSec),
                                    listOf(bBook, aBook),
                                    listOf(bPub, aPub)
                                )
                            }
                            viewModel.stopAndSaveStopwatchSegments(
                                segments = segments,
                                examStageOverride = finalStage,
                                segmentBooks = books,
                                segmentPublishers = pubs,
                                reviewTopicOverride = cleanReview,
                                testCountOverride = parsedTestCount,
                                questionCountOverride = parsedQuestionCount
                            )
                        } else {
                            viewModel.stopAndSaveStopwatch(
                                examStageOverride = finalStage,
                                subjectOverride = finalSubject,
                                sourceBookOverride = singleBookInput.trim(),
                                publisherOverride = singlePublisherInput.trim(),
                                reviewTopicOverride = cleanReview,
                                testCountOverride = parsedTestCount,
                                questionCountOverride = parsedQuestionCount
                            )
                        }
                    },
                    enabled = canConfirmSave,
                    modifier = Modifier.testTag("stopwatch_confirm_save_btn")
                ) {
                    Text(TranslationHelper.getTranslation("save_session_confirm", lang))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveStageDialog = false }) {
                    Text(TranslationHelper.getTranslation("cancel", lang))
                }
            }
        )
    }
}

private fun formatSegmentDuration(totalSeconds: Long): String {
    val mins = totalSeconds / 60L
    val secs = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

@Composable
private fun StopwatchBookSwitchField(
    value: String,
    onValueChange: (String) -> Unit,
    publisherValue: String,
    onPublisherChange: (String) -> Unit,
    savedBooks: List<SavedBookEntry>,
    examStage: String,
    subject: String,
    lang: String,
    label: String,
    hint: String,
    testTag: String,
    publisherTag: String
) {
    val combinedQuery = SavedBookHelper.formatCombinedName(publisherValue, value)
    val suggestions = remember(savedBooks, examStage, subject, combinedQuery) {
        SavedBookHelper.filterSuggestionEntries(
            savedBooks = savedBooks,
            examStage = examStage,
            subject = subject,
            query = combinedQuery
        )
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = publisherValue,
                onValueChange = onPublisherChange,
                label = {
                    Text(
                        text = TranslationHelper.getTranslation("sw_publisher_optional", lang),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                placeholder = { Text(TranslationHelper.getTranslation("bookshelf_publisher_hint", lang)) },
                singleLine = true,
                modifier = Modifier
                    .weight(0.95f)
                    .testTag(publisherTag),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                placeholder = { Text(hint) },
                singleLine = true,
                modifier = Modifier
                    .weight(1.25f)
                    .testTag(testTag),
                shape = RoundedCornerShape(12.dp)
            )
        }
        if (suggestions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(suggestions, key = { "${testTag}_${it.publisher}_${it.bookName}_${it.examStage}_${it.subject}" }) { entry ->
                    val displayTitle = entry.displayFullTitle()
                    val isPicked = value == entry.bookName && publisherValue == entry.publisher
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isPicked) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.primaryContainer
                            )
                            .clickable {
                                if (isPicked) {
                                    onValueChange("")
                                    onPublisherChange("")
                                } else {
                                    onPublisherChange(entry.publisher)
                                    onValueChange(entry.bookName)
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.MenuBook,
                                contentDescription = null,
                                tint = if (isPicked) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = displayTitle,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isPicked) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StopwatchOptionalLapSubjectSelector(
    title: String,
    selectedSubject: String?,
    subjects: List<String>,
    lang: String,
    sectionTag: String,
    tagPrefix: String,
    onSelect: (String?) -> Unit,
    defaultNoneLabel: String = TranslationHelper.getTranslation("sw_optional_none", lang)
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(sectionTag)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        ExpandableSubjectChipsRow(
            subjects = subjects,
            selectedSubject = selectedSubject,
            lang = lang,
            tagPrefix = tagPrefix,
            useFlowLayout = true,
            leadingNoneLabel = defaultNoneLabel,
            isNoneSelected = selectedSubject == null,
            onSelectNone = { onSelect(null) },
            noneTag = "${tagPrefix}_none",
            chipFontSize = 11.sp,
            chipCornerRadiusDp = 14,
            onSelectSubject = { subj -> onSelect(if (selectedSubject == subj) null else subj) }
        )
    }
}

@Composable
private fun StopwatchClockCard(
    elapsedMillisFlow: StateFlow<Long>,
    isCompactHeight: Boolean
) {
    val elapsedMillis by elapsedMillisFlow.collectAsState()
    val totalSeconds = elapsedMillis / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    val millis = (elapsedMillis % 1000) / 10

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = if (isCompactHeight) 14.dp else 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (hours > 0) String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
                else String.format(Locale.US, "%02d:%02d.%02d", minutes, seconds, millis),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.Light,
                    fontSize = if (hours > 0) 36.sp else 46.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun StopwatchActionControls(
    isRunning: Boolean,
    canStart: Boolean,
    elapsedMillisFlow: StateFlow<Long>,
    lang: String,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onLap: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit
) {
    val elapsedMillis by elapsedMillisFlow.collectAsState()
    val hasElapsed = elapsedMillis > 0L

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!isRunning && !hasElapsed) {
            Button(
                onClick = onStart,
                enabled = canStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("stopwatch_start_btn"),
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
        } else if (isRunning) {
            OutlinedButton(
                onClick = onPause,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("stopwatch_pause_btn"),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 10.dp)
            ) {
                Icon(Icons.Filled.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = TranslationHelper.getTranslation("stopwatch_pause", lang),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = onLap,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("stopwatch_lap_btn"),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            ) {
                Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = TranslationHelper.getTranslation("stopwatch_lap", lang),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Button(
                onClick = onStart,
                modifier = Modifier
                    .weight(0.95f)
                    .height(48.dp)
                    .testTag("stopwatch_resume_btn"),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 10.dp)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = TranslationHelper.getTranslation("stopwatch_resume", lang),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = onSave,
                modifier = Modifier
                    .weight(1.25f)
                    .height(48.dp)
                    .testTag("stopwatch_save_btn"),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = TranslationHelper.getTranslation("stopwatch_stop_save", lang),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("stopwatch_delete_btn"),
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = TranslationHelper.getTranslation("delete", lang),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun StopwatchLapRow(
    lap: StopwatchLap,
    lapPrefix: String,
    totalPrefix: String
) {
    val lapSecs = lap.lapTimeMillis / 1000
    val lapMins = lapSecs / 60
    val lapS = lapSecs % 60
    val lapMs = (lap.lapTimeMillis % 1000) / 10

    val tSecs = lap.totalTimeMillis / 1000
    val totalMins = tSecs / 60
    val totalS = tSecs % 60

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$lapPrefix ${lap.lapNumber}",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = String.format(Locale.US, "+%02d:%02d.%02d", lapMins, lapS, lapMs),
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = String.format(Locale.US, "%s: %02d:%02d", totalPrefix, totalMins, totalS),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
