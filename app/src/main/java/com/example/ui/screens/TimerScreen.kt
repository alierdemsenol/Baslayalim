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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.viewmodel.StudyViewModel
import com.example.util.AppHapticTone
import com.example.util.TranslationHelper
import com.example.util.performAppHaptic
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimerScreen(
    viewModel: StudyViewModel,
    bottomBarClearance: Dp = 0.dp
) {
    val lang by viewModel.userLanguage.collectAsState()
    val userTrack by viewModel.userTrack.collectAsState()
    val examTarget by viewModel.examTarget.collectAsState()
    val ydtLanguage by viewModel.ydtLanguage.collectAsState()
    val view = LocalView.current

    val timerSubject by viewModel.timerSubject.collectAsState()
    val timerExamStage by viewModel.timerExamStage.collectAsState()
    val branchMockSubject by viewModel.branchMockSubject.collectAsState()
    val isDenemeMode by viewModel.isDenemeMode.collectAsState()
    val isFullDenemeMode by viewModel.isFullDenemeMode.collectAsState()
    val denemeType by viewModel.denemeType.collectAsState()
    val timerMinutes by viewModel.timerDurationMinutes.collectAsState()
    val totalSecs by viewModel.timerTotalSeconds.collectAsState()
    val isRunning by viewModel.timerIsRunning.collectAsState()
    val isPaused by viewModel.timerIsPaused.collectAsState()
    val focusLockedTarget by viewModel.focusLockedTarget.collectAsState()
    val isFocusLocked = focusLockedTarget == FocusModeTarget.TIMER
    val canFocusLock = isRunning || isPaused

    val availableSubjects = remember(userTrack, examTarget, timerExamStage, ydtLanguage) {
        viewModel.getSubjectsForTrackAndStage(userTrack, examTarget, timerExamStage.ifBlank { "TYT" }, ydtLanguage)
    }
    val branchSubjects = remember(userTrack, examTarget, timerExamStage, ydtLanguage) {
        viewModel.getSubjectsForTrackAndStage(userTrack, examTarget, timerExamStage.ifBlank { "TYT" }, ydtLanguage)
    }
    val canStartTimer = when {
        examTarget == "YKS" && timerExamStage.isBlank() -> false
        isFullDenemeMode -> true
        isDenemeMode -> branchMockSubject.isNotBlank()
        else -> timerSubject.isNotBlank()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val isCompactHeight = maxHeight < 460.dp
        val ringSize = if (isCompactHeight) 160.dp else 220.dp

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
                        text = TranslationHelper.getTranslation("tab_countdown", lang),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("timer_header_title")
                    )
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (canFocusLock) {
                            IconButton(
                                onClick = {
                                    performAppHaptic(view, AppHapticTone.KEY_TAP)
                                    viewModel.toggleFocusLock(FocusModeTarget.TIMER)
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isFocusLocked) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                    )
                                    .testTag("timer_focus_lock_btn")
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
                            .testTag("timer_focus_lock_armed")
                    )
                } else {
                    Spacer(modifier = Modifier.height(6.dp))
                }
                if (!isRunning && !isPaused) {
                    val isAnyDenemeSelected = isFullDenemeMode || isDenemeMode
                    if (examTarget == "YKS") {
                        ExamStageSelectorRow(
                            selectedStage = timerExamStage,
                            userTrack = userTrack,
                            lang = lang,
                            tagPrefix = "timer_stage",
                            showCancelArrowOnSelected = isAnyDenemeSelected,
                            onCancelSelectedDeneme = { viewModel.selectTimerSubject("") },
                            onSelectStage = { viewModel.selectTimerExamStage(it) }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    val showStageSubjects = examTarget != "YKS" || timerExamStage.isNotBlank()
                    if (showStageSubjects) {
                        if (!isAnyDenemeSelected) {
                            ExpandableSubjectChipsRow(
                                subjects = availableSubjects,
                                selectedSubject = timerSubject,
                                lang = lang,
                                tagPrefix = "timer_subject",
                                chipCornerRadiusDp = 20,
                                horizontalSpacingDp = 8,
                                onSelectSubject = { viewModel.selectTimerSubject(it) },
                                modifier = Modifier.testTag("timer_subject_list")
                            )

                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        if (examTarget == "YKS") {
                            val isTytStage = timerExamStage.equals("TYT", ignoreCase = true)
                            val isYdtStage = timerExamStage.equals("YDT", ignoreCase = true)
                            val fullKind = when {
                                isTytStage -> "TYT"
                                isYdtStage -> "YDT"
                                else -> "AYT"
                            }
                            val fullTitleKey = when {
                                isTytStage -> "timer_tyt_full_deneme"
                                isYdtStage -> "timer_ydt_full_deneme"
                                else -> "timer_ayt_full_deneme"
                            }
                            val fullDurationKey = when {
                                isTytStage -> "timer_tyt_full_duration"
                                isYdtStage -> "timer_ydt_full_duration"
                                else -> "timer_ayt_full_duration"
                            }
                            val fullChipTag = if (isTytStage) "timer_tyt_deneme_chip" else "timer_ayt_deneme_chip"
                            val isFullSelected = isFullDenemeMode && (
                                (isTytStage && denemeType == "TYT Denemesi") ||
                                    (!isTytStage && (denemeType == "AYT Denemesi" || denemeType == "YDT Denemesi"))
                                )
                            val isBransSelected = isDenemeMode && !isFullDenemeMode

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("timer_full_deneme_row"),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (isFullSelected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                        )
                                        .clickable {
                                            performAppHaptic(view, AppHapticTone.KEY_TAP)
                                            viewModel.selectFullDenemeMode(fullKind)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .testTag(fullChipTag),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = TranslationHelper.getTranslation(fullTitleKey, lang),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (isFullSelected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = TranslationHelper.getTranslation(fullDurationKey, lang),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isFullSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                                            else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (isBransSelected) MaterialTheme.colorScheme.tertiary
                                            else MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f)
                                        )
                                        .clickable {
                                            performAppHaptic(view, AppHapticTone.KEY_TAP)
                                            viewModel.selectTimerSubject("Branş Denemesi")
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .testTag("timer_brans_chip"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = TranslationHelper.localizeSubject("Branş Denemesi", lang),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isBransSelected) MaterialTheme.colorScheme.onTertiary
                                        else MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        } else {
                            val isBransSelected = isDenemeMode && !isFullDenemeMode
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (isBransSelected) MaterialTheme.colorScheme.tertiary
                                        else MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f)
                                    )
                                    .clickable {
                                        performAppHaptic(view, AppHapticTone.KEY_TAP)
                                        viewModel.selectTimerSubject("Branş Denemesi")
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("timer_brans_chip"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = TranslationHelper.localizeSubject("Branş Denemesi", lang),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isBransSelected) MaterialTheme.colorScheme.onTertiary
                                    else MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (isFullDenemeMode) {
                        val isTytFull = denemeType == "TYT Denemesi"
                        val isYdtFull = denemeType == "YDT Denemesi"
                        val cardTitleKey = when {
                            isTytFull -> "timer_tyt_full_deneme"
                            isYdtFull -> "timer_ydt_full_deneme"
                            else -> "timer_ayt_full_deneme"
                        }
                        val cardDurKey = when {
                            isTytFull -> "timer_tyt_full_duration"
                            isYdtFull -> "timer_ydt_full_duration"
                            else -> "timer_ayt_full_duration"
                        }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("timer_full_deneme_card"),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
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
                                        text = TranslationHelper.getTranslation(cardTitleKey, lang),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = TranslationHelper.getTranslation("timer_full_deneme_fixed_note", lang),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primary)
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = TranslationHelper.getTranslation(cardDurKey, lang),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    } else if (isDenemeMode) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("timer_brans_deneme_card"),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = TranslationHelper.getTranslation("brans_denemesi_title", lang),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                ExpandableSubjectChipsRow(
                                    subjects = branchSubjects,
                                    selectedSubject = branchMockSubject,
                                    lang = lang,
                                    tagPrefix = "branch_subject",
                                    useFlowLayout = true,
                                    useTertiaryAccent = true,
                                    chipCornerRadiusDp = 14,
                                    horizontalSpacingDp = 8,
                                    onSelectSubject = { viewModel.selectBranchMockSubject(it) }
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = TranslationHelper.getTranslation("timer_duration_label", lang),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = "$timerMinutes ${TranslationHelper.getTranslation("min_short", lang)}",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    )
                                }
                                Slider(
                                    value = timerMinutes.coerceIn(5, 90).toFloat(),
                                    onValueChange = { viewModel.setCustomTimerDuration(it.toInt()) },
                                    valueRange = 5f..90f,
                                    steps = 16,
                                    colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.tertiary),
                                    modifier = Modifier.testTag("timer_brans_slider")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val minLabel = TranslationHelper.getTranslation("min_short", lang)
                                    listOf(20, 40, 60, 90).forEach { preset ->
                                        val isPreset = timerMinutes == preset
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isPreset) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surface)
                                                .clickable {
                                                    performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                                                    viewModel.setCustomTimerDuration(preset)
                                                }
                                                .padding(vertical = 6.dp)
                                                .testTag("timer_brans_preset_$preset"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$preset $minLabel",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isPreset) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = TranslationHelper.getTranslation("timer_duration_label", lang),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "$timerMinutes ${TranslationHelper.getTranslation("min_short", lang)}",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Slider(
                                    value = timerMinutes.toFloat(),
                                    onValueChange = { viewModel.setCustomTimerDuration(it.toInt()) },
                                    valueRange = 10f..180f,
                                    steps = 33,
                                    colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                    }
                }
            }

            if (isRunning || isPaused) {
                Spacer(modifier = Modifier.height(if (isCompactHeight) 8.dp else 16.dp))
                val baseLabel = if (isDenemeMode) TranslationHelper.localizeDenemeOption(denemeType, lang)
                else TranslationHelper.localizeSubject(timerSubject, lang, userTrack)
                val fullLabel = if (timerExamStage.isNotBlank() && !isDenemeMode) "$baseLabel • $timerExamStage" else baseLabel
                TimerCountdownRing(
                    remainingSecondsFlow = viewModel.timerRemainingSeconds,
                    totalSecs = totalSecs,
                    isDenemeMode = isDenemeMode,
                    ringSize = ringSize,
                    labelText = fullLabel
                )
                Spacer(modifier = Modifier.height(if (isCompactHeight) 8.dp else 16.dp))
            } else {
                Spacer(modifier = Modifier.height(if (isCompactHeight) 14.dp else 24.dp))
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!isRunning && !isPaused) {
                    Button(
                        onClick = {
                            performAppHaptic(view, AppHapticTone.CONFIRM)
                            viewModel.startCustomTimer()
                        },
                        enabled = canStartTimer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("timer_start_btn"),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDenemeMode) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (isDenemeMode) TranslationHelper.getTranslation("btn_start_deneme", lang)
                            else TranslationHelper.getTranslation("btn_start_timer", lang),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                } else if (isRunning) {
                    Button(
                        onClick = {
                            performAppHaptic(view, AppHapticTone.KEY_TAP)
                            viewModel.pauseCustomTimer()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("timer_pause_btn"),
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
                } else if (isPaused) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                performAppHaptic(view, AppHapticTone.CONFIRM)
                                viewModel.startCustomTimer()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("timer_resume_btn"),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = TranslationHelper.getTranslation("btn_continue", lang),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = {
                                performAppHaptic(view, AppHapticTone.CONFIRM)
                                viewModel.finishCustomTimerEarly()
                            },
                            modifier = Modifier
                                .weight(1.1f)
                                .height(50.dp)
                                .testTag("timer_end_btn"),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = TranslationHelper.getTranslation("btn_end", lang),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                                viewModel.resetCustomTimer()
                            },
                            modifier = Modifier
                                .size(50.dp)
                                .testTag("timer_delete_btn"),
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
        }
    }
}

@Composable
private fun TimerCountdownRing(
    remainingSecondsFlow: StateFlow<Int>,
    totalSecs: Int,
    isDenemeMode: Boolean,
    ringSize: Dp,
    labelText: String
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
            strokeWidth = 12.dp
        )

        CircularProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxSize(),
            color = if (isDenemeMode) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
            strokeWidth = 12.dp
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
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = labelText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isDenemeMode) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
            )
        }
    }
}
