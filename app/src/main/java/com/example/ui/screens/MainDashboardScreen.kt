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
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material.icons.filled.Whatshot
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Surface
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.data.model.AgendaSubjectBullet
import com.example.data.model.PeriodReportType
import com.example.data.model.PeriodicReportSummary
import com.example.ui.viewmodel.DashboardStats
import com.example.ui.viewmodel.StudyViewModel
import com.example.util.AppHapticTone
import com.example.util.StudyPdfReportData
import com.example.util.StudyPdfReportHelper
import com.example.util.TranslationHelper
import com.example.util.performAppHaptic
import com.example.widget.ExamWidgetUpdater
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import androidx.compose.runtime.snapshotFlow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun MainDashboardScreen(
    viewModel: StudyViewModel,
    onNavigateToSettings: () -> Unit,
    onNavigateToAgenda: () -> Unit,
    onNavigateToTodo: () -> Unit = {},
    onNavigateToWeeklyPlan: () -> Unit = {},
    onNavigateToBookshelf: () -> Unit = {},
    onNavigateToStats: () -> Unit = {},
    isParentPairingEnabled: Boolean = false,
    onNavigateToParentPairing: () -> Unit = {},
    onScrollDirectionChange: (isScrollingDown: Boolean) -> Unit = {}
) {
    val lang by viewModel.userLanguage.collectAsState()
    val userName by viewModel.userName.collectAsState()
    val userTrack by viewModel.userTrack.collectAsState()
    val examTarget by viewModel.examTarget.collectAsState()
    val todayQuote by viewModel.todayQuote.collectAsState()
    val usageDaysCount by viewModel.usageDaysCount.collectAsState()
    val isTodayQuoteDemoted by viewModel.isTodayQuoteDemoted.collectAsState()
    val savedBooks by viewModel.savedBooks.collectAsState()
    val todoTasks by viewModel.todoTasks.collectAsState()
    val weeklyPlans by viewModel.weeklyPlans.collectAsState()
    val toastEvent by viewModel.toastEvent.collectAsState()

    val context = LocalContext.current
    val view = LocalView.current

    LaunchedEffect(toastEvent) {
        toastEvent?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearToastEvent()
        }
    }

    // Lightweight day-level StateFlows (ZERO per-second recomposition!)
    val tytDays by viewModel.tytDaysRemaining.collectAsState()
    val aytDays by viewModel.aytDaysRemaining.collectAsState()
    val lgsDays by viewModel.lgsDaysRemaining.collectAsState()
    val kpssDays by viewModel.kpssDaysRemaining.collectAsState()
    val msuDays by viewModel.msuDaysRemaining.collectAsState()
    val customTimers by viewModel.customTimers.collectAsState()
    val allNotes by viewModel.allNotes.collectAsState()
    val allSessions by viewModel.allSessions.collectAsState()
    val weeklyDashboardStats by viewModel.weeklyDashboardStats.collectAsState()
    val pendingPeriodicReport by viewModel.pendingPeriodicReport.collectAsState()

    var showOptionsMenu by remember { mutableStateOf(false) }
    var showCalculatorDialog by remember { mutableStateOf(false) }

    val latestAgendaPreview = remember(allNotes, lang, userTrack) {
        val isTr = lang == "TR"
        val latestNote = allNotes
            .sortedByDescending { it.dateStr }
            .firstOrNull { n ->
                n.getSubjectBullets().isNotEmpty() || n.noteText.isNotBlank() || n.studyDurationMinutes > 0
            }
        if (latestNote == null) {
            null
        } else {
            val bullets = latestNote.getSubjectBullets()
            val lastBullet = bullets.lastOrNull()
            when {
                lastBullet != null -> {
                    val stagePrefix = if (lastBullet.examStage.isNotBlank()) "[${lastBullet.examStage}] " else ""
                    val subj = TranslationHelper.localizeSubject(lastBullet.subject, lang, userTrack)
                    val suffix = when (lastBullet.studyType) {
                        AgendaSubjectBullet.STUDY_TYPE_PRACTICE ->
                            " (${lastBullet.testCount.coerceAtLeast(1)} ${TranslationHelper.getTranslation("agenda_test_unit", lang)})"
                        AgendaSubjectBullet.STUDY_TYPE_DENEME ->
                            if (lastBullet.totalQuestions > 0) " (${String.format(Locale.US, "%.2f", lastBullet.computeNet())} Net)" else ""
                        else -> ""
                    }
                    "$stagePrefix$subj: ${lastBullet.topic}$suffix"
                }
                latestNote.noteText.isNotBlank() -> latestNote.noteText.trim()
                else -> ExamWidgetUpdater.formatMinutesCompact(latestNote.studyDurationMinutes, isTr)
            }
        }
    }

    val examList = remember(examTarget, userTrack, tytDays, aytDays, lgsDays, kpssDays, msuDays, customTimers, lang) {
        val list = mutableListOf<ExamTickerItem>()
        val isTr = lang == "TR"
        when (examTarget) {
            "LGS" -> {
                list.add(ExamTickerItem(if (isTr) "LGS 2027" else "LGS 2027 Exam", lgsDays, "LGS"))
            }
            "KPSS" -> {
                list.add(ExamTickerItem(if (isTr) "KPSS Lisans 2027" else "KPSS 2027 Exam", kpssDays, "KPSS"))
            }
            else -> {
                list.add(ExamTickerItem("TYT 2027", tytDays, "YKS"))
                list.add(ExamTickerItem("AYT 2027", aytDays, "YKS"))
                if (userTrack.trim().equals("Dil", ignoreCase = true)) {
                    list.add(ExamTickerItem("YDT 2027", aytDays, "YKS"))
                }
                list.add(ExamTickerItem("MSÜ 2027", msuDays, "MSÜ"))
            }
        }

        val now = System.currentTimeMillis()
        customTimers.forEach { timer ->
            val diff = (timer.targetTimestamp - now).coerceAtLeast(0)
            val d = diff / (24L * 3600L * 1000L)
            list.add(ExamTickerItem(timer.title, d, "CUSTOM"))
        }
        list
    }

    val savedExamIndex by viewModel.selectedDashboardExamIndex.collectAsState()
    val savedExamTitle by viewModel.selectedDashboardExamTitle.collectAsState()
    val currentExamIndex = remember(examList, savedExamIndex, savedExamTitle) {
        if (examList.isEmpty()) 0
        else {
            val titleMatch = if (savedExamTitle.isNotBlank()) {
                examList.indexOfFirst { it.title == savedExamTitle }
            } else -1
            if (titleMatch >= 0) titleMatch else savedExamIndex.coerceIn(0, examList.lastIndex)
        }
    }
    val currentExam = examList.getOrElse(currentExamIndex) { ExamTickerItem("TYT 2027", tytDays, "YKS") }

    val listState = rememberLazyListState()
    LaunchedEffect(listState) {
        var prevIndex = listState.firstVisibleItemIndex
        var prevOffset = listState.firstVisibleItemScrollOffset
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collect { (idx, off) ->
                if (idx == 0 && off < 16) {
                    onScrollDirectionChange(false)
                } else {
                    val scrollingDown = if (idx != prevIndex) idx > prevIndex else off > prevOffset + 6
                    val scrollingUp = if (idx != prevIndex) idx < prevIndex else off < prevOffset - 6
                    if (scrollingDown) onScrollDirectionChange(true)
                    else if (scrollingUp) onScrollDirectionChange(false)
                }
                prevIndex = idx
                prevOffset = off
            }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 0. TOP GREETING & 3-DOT MENU
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val greetingPrefix = TranslationHelper.getTranslation("welcome_user", lang)
                        val studentFallback = TranslationHelper.getTranslation("default_student", lang)
                        Text(
                            text = "$greetingPrefix, ${userName.ifBlank { studentFallback }}",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitle = when (examTarget) {
                            "LGS" -> TranslationHelper.getTranslation("prep_lgs", lang)
                            "KPSS" -> TranslationHelper.getTranslation("prep_kpss", lang)
                            else -> "${TranslationHelper.localizeTrack(userTrack, lang)} • ${TranslationHelper.getTranslation("prep_yks_suffix", lang)}"
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Box {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { showOptionsMenu = true }
                                .testTag("dashboard_more_menu_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = TranslationHelper.getTranslation("more_options", lang),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        DropdownMenu(
                            expanded = showOptionsMenu,
                            onDismissRequest = { showOptionsMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(TranslationHelper.getTranslation("calculator", lang), fontWeight = FontWeight.Medium) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Calculate,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                onClick = {
                                    showOptionsMenu = false
                                    showCalculatorDialog = true
                                }
                            )
                            if (isParentPairingEnabled) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            TranslationHelper.getTranslation("parent_pairing_title", lang),
                                            fontWeight = FontWeight.Medium
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.SupervisorAccount,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary
                                        )
                                    },
                                    onClick = {
                                        showOptionsMenu = false
                                        onNavigateToParentPairing()
                                    },
                                    modifier = Modifier.testTag("menu_parent_pairing")
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(TranslationHelper.getTranslation("settings_title", lang), fontWeight = FontWeight.Medium) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Settings,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                onClick = {
                                    showOptionsMenu = false
                                    onNavigateToSettings()
                                }
                            )
                        }
                    }
                }
            }

            // 1. COMPACT EXAM ŞAFAK TICKER (UNDER GREETING)
            item(key = "safak_ticker") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("top_safak_exam_banner"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (examList.isNotEmpty()) {
                                    performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                                    val nextIdx = if (currentExamIndex > 0) currentExamIndex - 1 else examList.lastIndex
                                    viewModel.selectDashboardExam(nextIdx, examList[nextIdx].title)
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .testTag("safak_arrow_prev")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = TranslationHelper.getTranslation("prev_exam", lang),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Whatshot,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = ExamWidgetUpdater.formatCountdownText(
                                        examTitleOrKey = currentExam.title,
                                        daysRemaining = currentExam.daysRemaining,
                                        isTr = lang == "TR"
                                    ),
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 22.sp,
                                        letterSpacing = 0.3.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = currentExam.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "• ${currentExamIndex + 1}/${examList.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                if (examList.isNotEmpty()) {
                                    performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                                    val nextIdx = if (currentExamIndex < examList.lastIndex) currentExamIndex + 1 else 0
                                    viewModel.selectDashboardExam(nextIdx, examList[nextIdx].title)
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .testTag("safak_arrow_next")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = TranslationHelper.getTranslation("next_exam", lang),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            }

            // 2. MOTIVATIONAL QUOTE CARD (TOP BY DEFAULT; SWIPE RIGHT TO DEMOTE BELOW STATS FOR TODAY)
            if (!isTodayQuoteDemoted) {
                item(key = "quote_card") {
                    DashboardQuoteCard(
                        quoteText = todayQuote.text,
                        quoteAuthor = todayQuote.author,
                        usageDaysCount = usageDaysCount,
                        lang = lang,
                        canSwipeRightToDemote = true,
                        onSwipeDemote = {
                            performAppHaptic(view, AppHapticTone.CONFIRM)
                            viewModel.demoteQuoteForToday()
                        }
                    )
                }
            }

            // 3. HOME STUDY STATISTICS CARD (Bookshelf lives exclusively inside Akış tab)
            item(key = "home_stats_card", contentType = "stats_card") {
                HomeStudyStatsCard(
                    stats = weeklyDashboardStats,
                    lang = lang,
                    userTrack = userTrack,
                    onOpenDetails = {
                        performAppHaptic(view, AppHapticTone.KEY_TAP)
                        onNavigateToStats()
                    }
                )
            }

            // 5. DEMOTED MOTIVATIONAL QUOTE CARD AT BOTTOM (RE-PINNED TOP ON NEW DAY)
            if (isTodayQuoteDemoted) {
                item(key = "quote_card_demoted") {
                    DashboardQuoteCard(
                        quoteText = todayQuote.text,
                        quoteAuthor = todayQuote.author,
                        usageDaysCount = usageDaysCount,
                        lang = lang,
                        canSwipeRightToDemote = false,
                        onSwipeDemote = {}
                    )
                }
            }
        }
    }

    if (showCalculatorDialog) {
        CalculatorDialog(lang = lang, onDismiss = { showCalculatorDialog = false })
    }

    pendingPeriodicReport?.let { report ->
        PeriodicReportDialog(
            report = report,
            lang = lang,
            userTrack = userTrack,
            onSharePdf = {
                try {
                    val periodTitle = if (report.periodType == PeriodReportType.MONTHLY) {
                        TranslationHelper.getTranslation("report_monthly_title", lang)
                    } else {
                        TranslationHelper.getTranslation("report_weekly_title", lang)
                    }
                    val pdfFile = StudyPdfReportHelper.createTempPdfFile(
                        context = context,
                        data = StudyPdfReportData(
                            userName = userName,
                            examTarget = examTarget,
                            userTrack = userTrack,
                            lang = lang,
                            stats = report.stats,
                            sessions = allSessions,
                            notes = allNotes,
                            periodTitle = "$periodTitle (${report.startDateStr} - ${report.endDateStr})"
                        )
                    )
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        pdfFile
                    )
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, periodTitle))
                } catch (_: Exception) {
                }
                viewModel.dismissPeriodicReport(report)
            },
            onDismiss = { viewModel.dismissPeriodicReport(report) }
        )
    }
}

@Composable
private fun DashboardQuoteCard(
    quoteText: String,
    quoteAuthor: String,
    usageDaysCount: Int,
    lang: String,
    canSwipeRightToDemote: Boolean,
    onSwipeDemote: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dragOffsetX = remember { Animatable(0f) }
    val demoteThresholdPx = with(density) { 88.dp.toPx() }
    val maxSlidePx = with(density) { 160.dp.toPx() }
    val dragState = rememberDraggableState { delta ->
        if (canSwipeRightToDemote) {
            coroutineScope.launch {
                val next = (dragOffsetX.value + delta).coerceIn(0f, maxSlidePx)
                dragOffsetX.snapTo(next)
            }
        }
    }
    val swipeCd = TranslationHelper.getTranslation("quote_swipe_action_cd", lang)
    val dragAlpha = if (canSwipeRightToDemote) {
        (1f - (dragOffsetX.value / (maxSlidePx * 1.4f))).coerceIn(0.45f, 1f)
    } else 1f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .offset { IntOffset(dragOffsetX.value.roundToInt(), 0) }
            .alpha(dragAlpha)
            .then(
                if (canSwipeRightToDemote) {
                    Modifier.draggable(
                        state = dragState,
                        orientation = Orientation.Horizontal,
                        onDragStopped = {
                            if (dragOffsetX.value >= demoteThresholdPx) {
                                coroutineScope.launch { dragOffsetX.snapTo(0f) }
                                onSwipeDemote()
                            } else {
                                coroutineScope.launch {
                                    dragOffsetX.animateTo(
                                        0f,
                                        spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                                    )
                                }
                            }
                        }
                    )
                } else Modifier
            )
            .semantics {
                if (canSwipeRightToDemote) contentDescription = swipeCd
            }
            .testTag("dashboard_quote_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.FormatQuote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${TranslationHelper.getTranslation("quote_title_prefix", lang)} (${TranslationHelper.getTranslation("day_word", lang)} $usageDaysCount)",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "\"$quoteText\"",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "— $quoteAuthor",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                )
            }
        }
    }
}

@Composable
private fun PeriodicReportDialog(
    report: PeriodicReportSummary,
    lang: String,
    userTrack: String = "",
    onSharePdf: () -> Unit,
    onDismiss: () -> Unit
) {
    val hrS = TranslationHelper.getTranslation("hr_short", lang)
    val minS = TranslationHelper.getTranslation("min_short", lang)
    fun fmtMins(mins: Int): String {
        if (mins <= 0) return "0 $minS"
        val h = mins / 60
        val m = mins % 60
        return if (h > 0) "$h $hrS $m $minS" else "$m $minS"
    }
    val title = if (report.periodType == PeriodReportType.MONTHLY) {
        TranslationHelper.getTranslation("report_monthly_title", lang)
    } else {
        TranslationHelper.getTranslation("report_weekly_title", lang)
    }
    val topSubject = report.stats.topSubjectByTime ?: report.stats.timeBySubjectAndStage.firstOrNull()
    val topTestsSubject = report.stats.topSubjectByTests ?: report.stats.practiceBySubjectAndStage.firstOrNull()

    AlertDialog(
        modifier = Modifier.testTag("periodic_report_dialog"),
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = String.format(
                        Locale.US,
                        TranslationHelper.getTranslation("report_period_range_fmt", lang),
                        report.startDateStr,
                        report.endDateStr
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatKpiBox(
                        label = TranslationHelper.getTranslation("stats_total_time", lang),
                        value = fmtMins(report.stats.totalAllTimeMinutes),
                        modifier = Modifier.weight(1f),
                        highlight = true
                    )
                    StatKpiBox(
                        label = TranslationHelper.getTranslation("stats_total_tests", lang),
                        value = "${report.stats.totalTestsSolved}",
                        modifier = Modifier.weight(1f),
                        highlight = false
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatKpiBox(
                        label = TranslationHelper.getTranslation("stats_total_reviewed", lang),
                        value = "${report.stats.totalTopicsReviewed}",
                        modifier = Modifier.weight(1f),
                        highlight = false
                    )
                    StatKpiBox(
                        label = TranslationHelper.getTranslation("stats_total_denemes", lang),
                        value = "${report.stats.totalDenemesSolved}",
                        modifier = Modifier.weight(1f),
                        highlight = false
                    )
                }
                if (report.stats.bestDayMinutes > 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = TranslationHelper.getTranslation("stats_best_day", lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = report.stats.bestDayDateStr,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = fmtMins(report.stats.bestDayMinutes),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (topSubject != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = TranslationHelper.getTranslation("stats_longest_subject", lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = TranslationHelper.localizeSubject(topSubject.subject, lang, userTrack),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = fmtMins((topSubject.totalSeconds / 60L).toInt().coerceAtLeast(1)),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (topTestsSubject != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = TranslationHelper.getTranslation("stats_most_tests_subject", lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = TranslationHelper.localizeSubject(topTestsSubject.subject, lang, userTrack),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = String.format(
                                Locale.US,
                                TranslationHelper.getTranslation("stats_tests_fmt", lang),
                                topTestsSubject.totalTests
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("periodic_report_dismiss_btn")
            ) {
                Text(TranslationHelper.getTranslation("report_dismiss_btn", lang))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onSharePdf,
                modifier = Modifier.testTag("periodic_report_pdf_btn")
            ) {
                Text(TranslationHelper.getTranslation("stats_export_pdf_btn", lang))
            }
        }
    )
}

@Composable
fun AddCustomTimerDialog(
    lang: String,
    onDismiss: () -> Unit,
    onAddTimer: (String, Long) -> Unit
) {
    var titleInput by remember { mutableStateOf("") }
    val context = LocalContext.current
    val calendar = remember { Calendar.getInstance() }

    var selectedYear by remember { mutableIntStateOf(calendar.get(Calendar.YEAR)) }
    var selectedMonth by remember { mutableIntStateOf(calendar.get(Calendar.MONTH)) }
    var selectedDay by remember { mutableIntStateOf(calendar.get(Calendar.DAY_OF_MONTH)) }
    var selectedHour by remember { mutableIntStateOf(12) }
    var selectedMinute by remember { mutableIntStateOf(0) }

    var dateText by remember { mutableStateOf(TranslationHelper.getTranslation("pick_date", lang)) }
    var timeText by remember { mutableStateOf(TranslationHelper.getTranslation("pick_time", lang)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(TranslationHelper.getTranslation("add_timer_dialog_title", lang)) },
        text = {
            Column {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text(TranslationHelper.getTranslation("add_timer_name_hint", lang)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            DatePickerDialog(
                                context,
                                { _, year, month, dayOfMonth ->
                                    selectedYear = year
                                    selectedMonth = month
                                    selectedDay = dayOfMonth
                                    dateText = "$dayOfMonth/${month + 1}/$year"
                                },
                                selectedYear, selectedMonth, selectedDay
                            ).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(dateText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, hourOfDay, minute ->
                                    selectedHour = hourOfDay
                                    selectedMinute = minute
                                    timeText = String.format(Locale.US, "%02d:%02d", hourOfDay, minute)
                                },
                                selectedHour, selectedMinute, true
                            ).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(timeText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (titleInput.isBlank()) {
                        Toast.makeText(
                            context,
                            TranslationHelper.getTranslation("enter_timer_name_warn", lang),
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        val cal = Calendar.getInstance().apply {
                            set(selectedYear, selectedMonth, selectedDay, selectedHour, selectedMinute, 0)
                        }
                        onAddTimer(titleInput.trim(), cal.timeInMillis)
                    }
                }
            ) {
                Text(TranslationHelper.getTranslation("add", lang))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(TranslationHelper.getTranslation("cancel", lang))
            }
        }
    )
}

@Composable
fun CalculatorDialog(lang: String, onDismiss: () -> Unit) {
    var display by remember { mutableStateOf("0") }
    var operand1 by remember { mutableStateOf<Double?>(null) }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var shouldClearOnNextDigit by remember { mutableStateOf(false) }
    val errorStr = remember(lang) { TranslationHelper.getTranslation("calc_error", lang) }

    fun formatNumber(value: Double): String {
        return if (value == value.toLong().toDouble()) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
        }
    }

    fun onDigit(digit: String) {
        if (shouldClearOnNextDigit || display == "0") {
            display = digit
            shouldClearOnNextDigit = false
        } else {
            if (display.length < 12) {
                display += digit
            }
        }
    }

    fun onDecimal() {
        if (shouldClearOnNextDigit) {
            display = "0."
            shouldClearOnNextDigit = false
        } else if (!display.contains(".")) {
            display += "."
        }
    }

    fun onOperator(op: String) {
        val currentVal = display.toDoubleOrNull() ?: 0.0
        val op1 = operand1
        if (op1 == null) {
            operand1 = currentVal
        } else if (pendingOp != null && !shouldClearOnNextDigit) {
            val result = when (pendingOp) {
                "+" -> op1 + currentVal
                "-" -> op1 - currentVal
                "×" -> op1 * currentVal
                "÷" -> if (currentVal != 0.0) op1 / currentVal else Double.NaN
                else -> currentVal
            }
            operand1 = result
            display = if (result.isNaN()) errorStr else formatNumber(result)
        }
        pendingOp = op
        shouldClearOnNextDigit = true
    }

    fun onEqual() {
        val op1 = operand1
        val op = pendingOp
        if (op1 != null && op != null) {
            val currentVal = display.toDoubleOrNull() ?: 0.0
            val result = when (op) {
                "+" -> op1 + currentVal
                "-" -> op1 - currentVal
                "×" -> op1 * currentVal
                "÷" -> if (currentVal != 0.0) op1 / currentVal else Double.NaN
                else -> currentVal
            }
            display = if (result.isNaN()) errorStr else formatNumber(result)
            operand1 = null
            pendingOp = null
            shouldClearOnNextDigit = true
        }
    }

    fun onClear() {
        display = "0"
        operand1 = null
        pendingOp = null
        shouldClearOnNextDigit = false
    }

    fun onBackspace() {
        if (!shouldClearOnNextDigit && display.length > 1) {
            display = display.dropLast(1)
        } else {
            display = "0"
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(onBack = onDismiss)
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("calculator_fullscreen_page"),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("calculator_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = TranslationHelper.getTranslation("back", lang)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.Calculate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = TranslationHelper.getTranslation("calculator", lang),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                val buttons = remember {
                    listOf(
                        listOf("C", "⌫", "%", "÷"),
                        listOf("7", "8", "9", "×"),
                        listOf("4", "5", "6", "-"),
                        listOf("1", "2", "3", "+"),
                        listOf("0", "00", ".", "=")
                    )
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val isLandscape = maxWidth > maxHeight && maxWidth >= 500.dp

                    val handleCalcTap: (String) -> Unit = { label ->
                        when (label) {
                            "C" -> onClear()
                            "⌫" -> onBackspace()
                            "%" -> {
                                val v = display.toDoubleOrNull() ?: 0.0
                                display = formatNumber(v / 100.0)
                            }
                            "=" -> onEqual()
                            "+", "-", "×", "÷" -> onOperator(label)
                            "." -> onDecimal()
                            "00" -> {
                                onDigit("0")
                                onDigit("0")
                            }
                            else -> onDigit(label)
                        }
                    }

                    @Composable
                    fun DisplayCard(modifier: Modifier = Modifier, fontSizeSp: Int = 44) {
                        Box(
                            modifier = modifier
                                .clip(RoundedCornerShape(24.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                                .padding(horizontal = 20.dp, vertical = 20.dp),
                            contentAlignment = Alignment.BottomEnd
                        ) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                val previewOp1 = operand1
                                if (pendingOp != null && previewOp1 != null) {
                                    Text(
                                        text = "${formatNumber(previewOp1)} $pendingOp",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                                Text(
                                    text = display,
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = fontSizeSp.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("calculator_display")
                                )
                            }
                        }
                    }

                    @Composable
                    fun Keypad(modifier: Modifier = Modifier) {
                        Column(
                            modifier = modifier,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            buttons.forEach { row ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    row.forEach { label ->
                                        val isOp = label == "÷" || label == "×" || label == "-" || label == "+" || label == "="
                                        val isAction = label == "C" || label == "⌫" || label == "%"
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(
                                                    when {
                                                        label == "=" -> MaterialTheme.colorScheme.primary
                                                        isOp -> MaterialTheme.colorScheme.primaryContainer
                                                        isAction -> MaterialTheme.colorScheme.surfaceVariant
                                                        else -> MaterialTheme.colorScheme.surface
                                                    }
                                                )
                                                .clickable { handleCalcTap(label) }
                                                .testTag("calc_btn_$label"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                                color = when {
                                                    label == "=" -> MaterialTheme.colorScheme.onPrimary
                                                    isOp -> MaterialTheme.colorScheme.onPrimaryContainer
                                                    isAction -> MaterialTheme.colorScheme.error
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (isLandscape) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            DisplayCard(
                                modifier = Modifier
                                    .weight(0.42f)
                                    .fillMaxHeight(),
                                fontSizeSp = 40
                            )
                            Keypad(
                                modifier = Modifier
                                    .weight(0.58f)
                                    .fillMaxHeight()
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            DisplayCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.28f),
                                fontSizeSp = 48
                            )
                            Keypad(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.72f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HomeStudyStatsCard(
    stats: DashboardStats,
    lang: String,
    userTrack: String = "",
    onOpenDetails: () -> Unit = {}
) {
    val hrS = TranslationHelper.getTranslation("hr_short", lang)
    val minS = TranslationHelper.getTranslation("min_short", lang)

    fun formatMins(totalMinutes: Int): String {
        if (totalMinutes <= 0) return "0 $minS"
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return when {
            h > 0 && m > 0 -> "$h $hrS $m $minS"
            h > 0 -> "$h $hrS"
            else -> "$m $minS"
        }
    }

    val isTr = lang == "TR"
    val hasAnyActivity = stats.activeDaysCount > 0 ||
        stats.totalAllTimeMinutes > 0 ||
        stats.totalTestsSolved > 0 ||
        stats.totalTopicsReviewed > 0 ||
        stats.totalDenemesSolved > 0

    val dayLabels = remember(stats.dailyMinutesSeries, isTr) {
        val cal = Calendar.getInstance()
        stats.dailyMinutesSeries.map { (key, mins) ->
            val label = if (key.length == 10 && key[4] == '-' && key[7] == '-') {
                val y = key.substring(0, 4).toIntOrNull()
                val m = key.substring(5, 7).toIntOrNull()
                val d = key.substring(8, 10).toIntOrNull()
                if (y != null && m != null && d != null) {
                    cal.set(y, m - 1, d)
                    when (cal.get(Calendar.DAY_OF_WEEK)) {
                        Calendar.MONDAY -> if (isTr) "Pt" else "M"
                        Calendar.TUESDAY -> if (isTr) "Sa" else "T"
                        Calendar.WEDNESDAY -> if (isTr) "Ça" else "W"
                        Calendar.THURSDAY -> if (isTr) "Pe" else "T"
                        Calendar.FRIDAY -> if (isTr) "Cu" else "F"
                        Calendar.SATURDAY -> if (isTr) "Ct" else "S"
                        else -> if (isTr) "Pz" else "S"
                    }
                } else ""
            } else ""
            Triple(key, label, mins)
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable { onOpenDetails() }
            .testTag("dashboard_stats_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BarChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = TranslationHelper.getTranslation("stats_card_title", lang),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                            ) {
                                Text(
                                    text = TranslationHelper.getTranslation("stats_weekly_badge", lang),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "${stats.activeDaysCount} ${TranslationHelper.getTranslation("stats_active_days", lang)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onOpenDetails,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("dashboard_stats_detail_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = TranslationHelper.getTranslation("stats_view_details", lang),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            if (!hasAnyActivity) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = TranslationHelper.getTranslation("stats_card_subtitle", lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary KPI Grid: Bugün (highlighted), Günlük Ort., Toplam Süre
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatKpiBox(
                    label = TranslationHelper.getTranslation("stats_today_total", lang),
                    value = formatMins(stats.todayTotalMinutes),
                    modifier = Modifier.weight(1f),
                    highlight = true
                )
                StatKpiBox(
                    label = TranslationHelper.getTranslation("stats_avg_daily", lang),
                    value = formatMins(stats.averageDailyMinutes),
                    modifier = Modifier.weight(1f),
                    highlight = false
                )
                StatKpiBox(
                    label = TranslationHelper.getTranslation("stats_total_time", lang),
                    value = formatMins(stats.totalAllTimeMinutes),
                    modifier = Modifier.weight(1f),
                    highlight = false
                )
            }

            // Secondary Metric Strip: Test / Tekrar / Deneme
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactStatPill(
                    label = TranslationHelper.getTranslation("stats_total_tests", lang),
                    value = "${stats.totalTestsSolved}",
                    modifier = Modifier.weight(1f)
                )
                CompactStatPill(
                    label = TranslationHelper.getTranslation("stats_home_reviews", lang),
                    value = "${stats.totalTopicsReviewed}",
                    modifier = Modifier.weight(1f)
                )
                CompactStatPill(
                    label = TranslationHelper.getTranslation("stats_home_mocks", lang),
                    value = "${stats.totalDenemesSolved}",
                    modifier = Modifier.weight(1f)
                )
            }

            // Lightweight single-Canvas 7-Day Activity Strip
            if (dayLabels.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                val maxDayMins = remember(dayLabels) {
                    dayLabels.maxOfOrNull { it.third }?.coerceAtLeast(1) ?: 1
                }
                val primaryColor = MaterialTheme.colorScheme.primary
                val pastBarColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
                val emptyBarColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = TranslationHelper.getTranslation("stats_home_weekly_chart", lang),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (stats.bestDayMinutes > 0) {
                            Text(
                                text = "${TranslationHelper.getTranslation("stats_home_best_day", lang)}: ${formatMins(stats.bestDayMinutes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                    ) {
                        val count = dayLabels.size
                        if (count > 0) {
                            val gap = 6.dp.toPx()
                            val slotW = (size.width - gap * (count - 1)) / count.toFloat()
                            val barW = slotW * 0.62f
                            val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            for (idx in 0 until count) {
                                val mins = dayLabels[idx].third
                                val isToday = idx == count - 1
                                val ratio = if (mins > 0) (mins.toFloat() / maxDayMins.toFloat()).coerceIn(0.18f, 1f) else 0.10f
                                val barH = size.height * ratio
                                val left = idx * (slotW + gap) + (slotW - barW) / 2f
                                val top = size.height - barH
                                val color = when {
                                    isToday && mins > 0 -> primaryColor
                                    mins > 0 -> pastBarColor
                                    else -> emptyBarColor
                                }
                                drawRoundRect(
                                    color = color,
                                    topLeft = Offset(left, top),
                                    size = Size(barW, barH),
                                    cornerRadius = radius
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        dayLabels.forEachIndexed { idx, (_, shortLabel, _) ->
                            val isToday = idx == dayLabels.lastIndex
                            Text(
                                text = shortLabel,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Medium
                                ),
                                color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Top Subject highlight & up to 3 subject progress rows
            val topSubjects = remember(stats.practiceBySubject) { stats.practiceBySubject.take(3) }
            if (topSubjects.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Quiz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = TranslationHelper.getTranslation("stats_practice_by_subject", lang),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                val maxTests = topSubjects.maxOf { it.totalTests }.coerceAtLeast(1)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    topSubjects.forEach { subjStat ->
                        val ratio = (subjStat.totalTests.toFloat() / maxTests.toFloat()).coerceIn(0.06f, 1f)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = TranslationHelper.localizeSubject(subjStat.subject, lang, userTrack),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        TranslationHelper.getTranslation("stats_tests_fmt", lang),
                                        subjStat.totalTests
                                    ),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun StatKpiBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (highlight) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = if (highlight) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

data class ExamTickerItem(
    val title: String,
    val daysRemaining: Long,
    val category: String
)
