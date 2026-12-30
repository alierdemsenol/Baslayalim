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

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AvTimer
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.SavedBookEntry
import com.example.data.model.SavedBookHelper
import com.example.data.model.StudyStatsCalculator
import com.example.data.model.SubjectComparisonStat
import com.example.ui.viewmodel.StudyViewModel
import com.example.util.AppHapticTone
import com.example.util.StudyPdfReportData
import com.example.util.StudyPdfReportHelper
import com.example.util.TranslationHelper
import com.example.util.performAppHaptic
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class StatsPeriod { TODAY, WEEK, MONTH, ALL }

@Composable
fun StatisticsScreen(
    viewModel: StudyViewModel,
    onBack: () -> Unit = {}
) {
    BackHandler { onBack() }

    val lang by viewModel.userLanguage.collectAsStateWithLifecycle()
    val userTrack by viewModel.userTrack.collectAsStateWithLifecycle()
    val examTarget by viewModel.examTarget.collectAsStateWithLifecycle()
    val ydtLanguage by viewModel.ydtLanguage.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val allSessions by viewModel.allSessions.collectAsStateWithLifecycle()
    val allNotes by viewModel.allNotes.collectAsStateWithLifecycle()
    val savedBooks by viewModel.savedBooks.collectAsStateWithLifecycle()
    val todayStats by viewModel.todayDashboardStats.collectAsStateWithLifecycle()
    val allTimeStats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val weeklyStats by viewModel.weeklyDashboardStats.collectAsStateWithLifecycle()
    val monthlyStats by viewModel.monthlyDashboardStats.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val completedBooks = remember(savedBooks) {
        savedBooks.filter { it.isCompleted }.sortedByDescending { it.completedAt }
    }

    var selectedPeriod by remember { mutableStateOf(StatsPeriod.TODAY) }
    var isPeriodDropdownOpen by remember { mutableStateOf(false) }
    var showStatsMenu by remember { mutableStateOf(false) }
    var showAddPastSessionDialog by remember { mutableStateOf(false) }
    var showPdfExportDialog by remember { mutableStateOf(false) }
    var selectedStageFilter by remember { mutableStateOf("ALL") }
    var isSessionsExpanded by remember { mutableStateOf(false) }
    var isNotesExpanded by remember { mutableStateOf(false) }
    var editingCompletedBook by remember { mutableStateOf<SavedBookEntry?>(null) }
    var mergingCompletedBook by remember { mutableStateOf<SavedBookEntry?>(null) }
    var expandedCompletedBookKey by remember { mutableStateOf<String?>(null) }

    val activeStats = when (selectedPeriod) {
        StatsPeriod.TODAY -> todayStats
        StatsPeriod.WEEK -> weeklyStats
        StatsPeriod.MONTH -> monthlyStats
        StatsPeriod.ALL -> allTimeStats
    }

    val activeComparison = remember(selectedPeriod, allSessions, allNotes) {
        StudyStatsCalculator.computeComparison(
            periodKey = selectedPeriod.name,
            sessions = allSessions,
            notes = allNotes
        )
    }

    val activeDateKeys = remember(selectedPeriod) {
        when (selectedPeriod) {
            StatsPeriod.TODAY -> StudyStatsCalculator.todayDateRangeKeys()
            StatsPeriod.WEEK -> StudyStatsCalculator.currentWeekDateRangeKeys()
            StatsPeriod.MONTH -> StudyStatsCalculator.currentMonthDateRangeKeys()
            StatsPeriod.ALL -> null
        }
    }

    val periodSessions = remember(allSessions, activeDateKeys) {
        if (activeDateKeys == null) allSessions
        else {
            val (startKey, endKey) = activeDateKeys
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            allSessions.filter { s ->
                val dayKey = s.dateFormatted.ifBlank { fmt.format(Date(s.timestamp)) }
                dayKey in startKey..endKey
            }
        }
    }

    val periodNotes = remember(allNotes, activeDateKeys) {
        if (activeDateKeys == null) allNotes
        else {
            val (startKey, endKey) = activeDateKeys
            allNotes.filter { it.dateStr in startKey..endKey }
        }
    }

    fun periodLabel(period: StatsPeriod): String = when (period) {
        StatsPeriod.TODAY -> TranslationHelper.getTranslation("stats_period_today", lang)
        StatsPeriod.WEEK -> TranslationHelper.getTranslation("stats_period_week", lang)
        StatsPeriod.MONTH -> TranslationHelper.getTranslation("stats_period_month", lang)
        StatsPeriod.ALL -> TranslationHelper.getTranslation("stats_period_all", lang)
    }

    val buildPdfData = {
        StudyPdfReportData(
            userName = userName,
            examTarget = examTarget,
            userTrack = userTrack,
            lang = lang,
            stats = activeStats,
            sessions = periodSessions,
            notes = periodNotes,
            periodTitle = "${TranslationHelper.getTranslation("stats_detailed_title", lang)} — ${periodLabel(selectedPeriod)}",
            comparison = activeComparison
        )
    }

    val savePdfFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    StudyPdfReportHelper.writePdfReport(out, buildPdfData())
                }
                Toast.makeText(
                    context,
                    TranslationHelper.getTranslation("stats_pdf_saved_toast", lang),
                    Toast.LENGTH_SHORT
                ).show()
            } catch (_: Exception) {
                Toast.makeText(
                    context,
                    TranslationHelper.getTranslation("error_generic", lang),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val hrS = TranslationHelper.getTranslation("hr_short", lang)
    val minS = TranslationHelper.getTranslation("min_short", lang)

    fun formatMinutes(mins: Int): String {
        if (mins <= 0) return "0 $minS"
        val h = mins / 60
        val m = mins % 60
        return when {
            h > 0 && m > 0 -> "$h $hrS $m $minS"
            h > 0 -> "$h $hrS"
            else -> "$m $minS"
        }
    }

    fun formatDelta(diff: Int, unit: String): String = when {
        diff > 0 -> "+$diff $unit"
        diff < 0 -> "$diff $unit"
        else -> TranslationHelper.getTranslation("stats_cmp_equal", lang)
    }

    val totalPomodoros = remember(periodSessions) {
        periodSessions.filter { it.sessionType == "POMODORO" }.sumOf { it.blocksCompleted }
    }

    val filteredTimeStats = remember(activeStats.timeBySubjectAndStage, selectedStageFilter) {
        if (selectedStageFilter == "ALL") {
            activeStats.timeBySubjectAndStage
        } else {
            activeStats.timeBySubjectAndStage.filter { it.examStage == selectedStageFilter }
        }
    }
    val filteredTotalSessionSeconds = remember(filteredTimeStats) {
        filteredTimeStats.sumOf { it.totalSeconds }
    }

    val filteredPracticeStats = remember(activeStats.practiceBySubjectAndStage, selectedStageFilter) {
        if (selectedStageFilter == "ALL") {
            activeStats.practiceBySubjectAndStage
        } else {
            activeStats.practiceBySubjectAndStage.filter { it.examStage == selectedStageFilter }
        }
    }

    val filteredSubjectDeltas = remember(activeComparison.subjectDeltas, selectedStageFilter) {
        if (selectedStageFilter == "ALL") {
            activeComparison.subjectDeltas
        } else {
            activeComparison.subjectDeltas.filter { it.examStage == selectedStageFilter }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("detailed_statistics_screen"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Header
            item(key = "stats_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("stats_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = TranslationHelper.getTranslation("back", lang),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = TranslationHelper.getTranslation("stats_detailed_title", lang),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showStatsMenu = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("stats_more_menu_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = TranslationHelper.getTranslation("more_options", lang),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        DropdownMenu(
                            expanded = showStatsMenu,
                            onDismissRequest = { showStatsMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(TranslationHelper.getTranslation("stats_export_pdf_btn", lang)) },
                                leadingIcon = { Icon(Icons.Filled.PictureAsPdf, contentDescription = null) },
                                onClick = {
                                    performAppHaptic(view, AppHapticTone.KEY_TAP)
                                    showStatsMenu = false
                                    showPdfExportDialog = true
                                },
                                modifier = Modifier.testTag("stats_menu_export_pdf")
                            )
                            DropdownMenuItem(
                                text = { Text(TranslationHelper.getTranslation("stats_add_past_title", lang)) },
                                leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                                onClick = {
                                    showStatsMenu = false
                                    showAddPastSessionDialog = true
                                },
                                modifier = Modifier.testTag("stats_menu_add_past")
                            )
                        }
                    }
                }
            }

            // 1b. Collapsible Period Dropdown (Bugün -> Bu Hafta -> Bu Ay -> Tümü)
            item(key = "stats_period_dropdown") {
                val periodItems = listOf(
                    StatsPeriod.TODAY,
                    StatsPeriod.WEEK,
                    StatsPeriod.MONTH,
                    StatsPeriod.ALL
                )
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        onClick = {
                            performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                            isPeriodDropdownOpen = true
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("stats_period_dropdown_btn")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = periodLabel(selectedPeriod),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = if (isPeriodDropdownOpen) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                contentDescription = TranslationHelper.getTranslation("stats_period_dropdown_cd", lang),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = isPeriodDropdownOpen,
                        onDismissRequest = { isPeriodDropdownOpen = false },
                        modifier = Modifier.fillMaxWidth(0.88f)
                    ) {
                        periodItems.forEach { period ->
                            val isSel = selectedPeriod == period
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = periodLabel(period),
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                trailingIcon = if (isSel) {
                                    { Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) }
                                } else null,
                                onClick = {
                                    performAppHaptic(view, AppHapticTone.KEY_TAP)
                                    selectedPeriod = period
                                    isPeriodDropdownOpen = false
                                },
                                modifier = Modifier.testTag("stats_period_${period.name}")
                            )
                        }
                    }
                }
            }

            // 1c. Classic Stage Filter Chips directly underneath the dropdown
            if (examTarget == "YKS" || activeStats.stageStats.isNotEmpty()) {
                item(key = "stats_stage_filter_chips") {
                    val stageOptions = remember(userTrack, lang) {
                        val second = if (userTrack.equals("Dil", ignoreCase = true)) "YDT" else "AYT"
                        listOf(
                            "ALL" to TranslationHelper.getTranslation("stats_filter_all", lang),
                            "TYT" to "TYT",
                            second to second,
                            "GENEL" to TranslationHelper.getTranslation("stage_general", lang)
                        )
                    }
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(stageOptions, key = { it.first }) { (code, label) ->
                            val isSel = selectedStageFilter == code
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isSel) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable {
                                        performAppHaptic(view, AppHapticTone.KEY_TAP)
                                        selectedStageFilter = code
                                    }
                                    .padding(horizontal = 16.dp)
                                    .testTag("stats_stage_filter_$code"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSel) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 2. Test Çözümü & Harcanan Süreler (Primary KPIs + Total Questions)
            item(key = "stats_kpi_row_1") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.AvTimer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = formatMinutes(activeStats.totalAllTimeMinutes),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = TranslationHelper.getTranslation("stats_total_time", lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stats_total_questions_card"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Quiz,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${activeStats.totalQuestionsSolved}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = TranslationHelper.getTranslation("stats_total_questions", lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            item(key = "stats_kpi_row_2") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DetailMiniStatBox(
                            label = TranslationHelper.getTranslation("stats_total_tests", lang),
                            value = "${activeStats.totalTestsSolved}",
                            modifier = Modifier.weight(1f)
                        )
                        DetailMiniStatBox(
                            label = TranslationHelper.getTranslation("stats_topics_reviewed", lang),
                            value = "${activeStats.totalTopicsReviewed}",
                            modifier = Modifier.weight(1f)
                        )
                        DetailMiniStatBox(
                            label = TranslationHelper.getTranslation("stats_total_denemes", lang),
                            value = "${activeStats.totalDenemesSolved}",
                            modifier = Modifier.weight(1f)
                        )
                        DetailMiniStatBox(
                            label = TranslationHelper.getTranslation("badge_pomodoro", lang),
                            value = "$totalPomodoros",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (selectedPeriod != StatsPeriod.TODAY) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DetailMiniStatBox(
                                label = TranslationHelper.getTranslation("stats_avg_daily", lang),
                                value = formatMinutes(activeStats.averageDailyMinutes),
                                modifier = Modifier.weight(1f)
                            )
                            DetailMiniStatBox(
                                label = TranslationHelper.getTranslation("stats_active_days", lang),
                                value = "${activeStats.activeDaysCount}",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = TranslationHelper.getTranslation("stats_avg_zero_hint", lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 3. Karşılaştırma & İlerleme
            item(key = "stats_comparison_card") {
                val testUnit = TranslationHelper.getTranslation("agenda_test_unit", lang)
                val qUnit = if (lang == "TR") "Soru" else "Q"
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stats_comparison_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = TranslationHelper.getTranslation("stats_cmp_title", lang),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = TranslationHelper.getTranslation("stats_cmp_motivation", lang),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )

                        if (activeComparison.periodKey != "ALL") {
                            val hasPrev = activeComparison.referenceMinutes > 0 ||
                                activeComparison.referenceTests > 0 ||
                                activeComparison.referenceQuestions > 0
                            val refLabel = TranslationHelper.getTranslation(activeComparison.primaryLabelKey, lang)
                            if (hasPrev) {
                                val minDiff = activeComparison.currentMinutes - activeComparison.referenceMinutes
                                val testDiff = activeComparison.currentTests - activeComparison.referenceTests
                                val qDiff = activeComparison.currentQuestions - activeComparison.referenceQuestions
                                HighlightMetricRow(
                                    label = refLabel,
                                    value = "${formatDelta(minDiff, minS)} • ${formatDelta(testDiff, testUnit)} • ${formatDelta(qDiff, qUnit)}",
                                    tag = "stats_cmp_primary_row"
                                )
                            } else {
                                Text(
                                    text = "$refLabel: ${TranslationHelper.getTranslation("stats_cmp_no_prev", lang)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (activeComparison.periodKey == "TODAY" &&
                            (activeComparison.weeklyDailyAvgMinutes > 0 || activeComparison.weeklyDailyAvgTests > 0 || activeComparison.weeklyDailyAvgQuestions > 0)
                        ) {
                            HighlightMetricRow(
                                label = TranslationHelper.getTranslation("stats_cmp_vs_week_avg", lang),
                                value = "${formatMinutes(activeComparison.weeklyDailyAvgMinutes)} • ${activeComparison.weeklyDailyAvgTests} $testUnit • ${activeComparison.weeklyDailyAvgQuestions} $qUnit",
                                tag = "stats_cmp_week_avg_row"
                            )
                        }

                        if (activeComparison.bestDayMinutes > 0 && activeComparison.bestDayDateStr.isNotBlank()) {
                            HighlightMetricRow(
                                label = TranslationHelper.getTranslation("stats_cmp_best_day", lang),
                                value = "${formatMinutes(activeComparison.bestDayMinutes)} • ${activeComparison.bestDayQuestions} $qUnit (${activeComparison.bestDayDateStr})",
                                tag = "stats_cmp_best_day_row"
                            )
                        }

                        if (activeComparison.bestWeekMinutes > 0 && activeComparison.bestWeekLabel.isNotBlank() &&
                            (selectedPeriod == StatsPeriod.WEEK || selectedPeriod == StatsPeriod.ALL)
                        ) {
                            HighlightMetricRow(
                                label = TranslationHelper.getTranslation("stats_cmp_best_week", lang),
                                value = "${formatMinutes(activeComparison.bestWeekMinutes)} • ${activeComparison.bestWeekQuestions} $qUnit",
                                tag = "stats_cmp_best_week_row"
                            )
                        }

                        if (filteredSubjectDeltas.isNotEmpty() && selectedPeriod != StatsPeriod.ALL) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = TranslationHelper.getTranslation("stats_cmp_subject_title", lang),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            filteredSubjectDeltas.take(5).forEach { delta ->
                                SubjectDeltaRow(
                                    delta = delta,
                                    lang = lang,
                                    userTrack = userTrack,
                                    minS = minS,
                                    testUnit = testUnit
                                )
                            }
                        }
                    }
                }
            }

            // 4a. Stage Summary Breakdown (TYT / AYT / YDT / Genel)
            if (activeStats.stageStats.isNotEmpty()) {
                item(key = "stats_stage_breakdown_card") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stats_stage_breakdown_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = TranslationHelper.getTranslation("stats_stage_breakdown_title", lang),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            activeStats.stageStats.forEach { st ->
                                val stLabel = if (st.stage == "GENEL") TranslationHelper.getTranslation("stage_general", lang) else st.stage
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                when (st.stage) {
                                                    "TYT" -> MaterialTheme.colorScheme.primaryContainer
                                                    "AYT", "YDT" -> MaterialTheme.colorScheme.tertiaryContainer
                                                    else -> MaterialTheme.colorScheme.secondaryContainer
                                                }
                                            )
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = stLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = when (st.stage) {
                                                "TYT" -> MaterialTheme.colorScheme.onPrimaryContainer
                                                "AYT", "YDT" -> MaterialTheme.colorScheme.onTertiaryContainer
                                                else -> MaterialTheme.colorScheme.onSecondaryContainer
                                            }
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = formatMinutes(st.totalMinutes),
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${st.testsSolved} ${TranslationHelper.getTranslation("agenda_test_unit", lang)} • ${st.topicsReviewed} ${TranslationHelper.getTranslation("agenda_type_review", lang)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4b. Subject Time Distribution Card
            item(key = "stats_subject_time_card") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stats_subject_time_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.PieChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = TranslationHelper.getTranslation("stats_subject_distribution", lang),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (filteredTimeStats.isEmpty()) {
                            Text(
                                text = TranslationHelper.getTranslation("stats_no_sessions_yet", lang),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val maxSecs = filteredTimeStats.maxOf { it.totalSeconds }.toFloat().coerceAtLeast(1f)
                            filteredTimeStats.forEach { stat ->
                                val mins = stat.totalSeconds / 60
                                val pct = if (filteredTotalSessionSeconds > 0) {
                                    stat.totalSeconds.toFloat() / filteredTotalSessionSeconds.toFloat()
                                } else 0f
                                val stageBadge = if (stat.examStage == "GENEL") {
                                    TranslationHelper.getTranslation("stage_general", lang)
                                } else stat.examStage

                                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(
                                                        when (stat.examStage) {
                                                            "TYT" -> MaterialTheme.colorScheme.primaryContainer
                                                            "AYT", "YDT" -> MaterialTheme.colorScheme.tertiaryContainer
                                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                                        }
                                                    )
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = stageBadge,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                    color = when (stat.examStage) {
                                                        "TYT" -> MaterialTheme.colorScheme.onPrimaryContainer
                                                        "AYT", "YDT" -> MaterialTheme.colorScheme.onTertiaryContainer
                                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                    }
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = TranslationHelper.localizeSubject(stat.subject, lang, userTrack),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "$mins $minS (%${(pct * 100).toInt()})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { (stat.totalSeconds.toFloat() / maxSecs).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4c. Question Practice by Subject Card
            item(key = "stats_subject_practice_card") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Quiz,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = TranslationHelper.getTranslation("stats_practice_by_subject", lang),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (filteredPracticeStats.isEmpty()) {
                            Text(
                                text = TranslationHelper.getTranslation("stats_no_practice_yet", lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val maxTests = filteredPracticeStats.maxOf { it.totalTests }.coerceAtLeast(1)
                            filteredPracticeStats.forEach { subjStat ->
                                val ratio = (subjStat.totalTests.toFloat() / maxTests.toFloat()).coerceIn(0.05f, 1f)
                                val stLabel = if (subjStat.examStage == "GENEL") {
                                    TranslationHelper.getTranslation("stage_general", lang)
                                } else subjStat.examStage
                                Column(modifier = Modifier.padding(vertical = 5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (stLabel.isNotBlank()) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(
                                                            when (subjStat.examStage) {
                                                                "TYT" -> MaterialTheme.colorScheme.primaryContainer
                                                                "AYT", "YDT" -> MaterialTheme.colorScheme.tertiaryContainer
                                                                else -> MaterialTheme.colorScheme.surfaceVariant
                                                            }
                                                        )
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = stLabel,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                        color = when (subjStat.examStage) {
                                                            "TYT" -> MaterialTheme.colorScheme.onPrimaryContainer
                                                            "AYT", "YDT" -> MaterialTheme.colorScheme.onTertiaryContainer
                                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                        }
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(6.dp))
                                            }
                                            Text(
                                                text = TranslationHelper.localizeSubject(subjStat.subject, lang, userTrack),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = String.format(
                                                Locale.US,
                                                TranslationHelper.getTranslation("stats_tests_fmt", lang),
                                                subjStat.totalTests
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { ratio },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = MaterialTheme.colorScheme.tertiary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Rekorlar (moved lower below breakdowns)
            item(key = "stats_highlights_card") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stats_highlights_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = TranslationHelper.getTranslation("stats_highlights_title", lang),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        val noneText = TranslationHelper.getTranslation("stats_record_none", lang)
                        val bestDayValue = if (activeStats.bestDayMinutes > 0 && activeStats.bestDayDateStr.isNotBlank()) {
                            "${formatMinutes(activeStats.bestDayMinutes)} (${activeStats.bestDayDateStr})"
                        } else noneText

                        val topTime = activeStats.topSubjectByTime
                        val topTimeValue = if (topTime != null && topTime.totalSeconds > 0L) {
                            val stagePrefix = if (topTime.examStage.isNotBlank() && topTime.examStage != "GENEL") "${topTime.examStage} " else ""
                            "$stagePrefix${TranslationHelper.localizeSubject(topTime.subject, lang, userTrack)} • ${formatMinutes((topTime.totalSeconds / 60L).toInt().coerceAtLeast(1))}"
                        } else noneText

                        val topTests = activeStats.topSubjectByTests
                        val topTestsValue = if (topTests != null && topTests.totalTests > 0) {
                            val stagePrefix = if (topTests.examStage.isNotBlank() && topTests.examStage != "GENEL") "${topTests.examStage} " else ""
                            "$stagePrefix${TranslationHelper.localizeSubject(topTests.subject, lang, userTrack)} • ${topTests.totalTests} ${TranslationHelper.getTranslation("agenda_test_unit", lang)}"
                        } else noneText

                        HighlightMetricRow(
                            label = TranslationHelper.getTranslation("stats_best_day", lang),
                            value = bestDayValue,
                            tag = "stats_best_day_row"
                        )
                        HighlightMetricRow(
                            label = TranslationHelper.getTranslation("stats_longest_subject", lang),
                            value = topTimeValue,
                            tag = "stats_longest_subject_row"
                        )
                        HighlightMetricRow(
                            label = TranslationHelper.getTranslation("stats_most_tests_subject", lang),
                            value = topTestsValue,
                            tag = "stats_most_tests_row"
                        )
                    }
                }
            }

            // 6. Bitirilen Kitaplar (v0.1.2 dates & 3-dot menu preserved)
            item(key = "stats_completed_books_card") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stats_completed_books_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = TranslationHelper.getTranslation("stats_completed_books_title", lang),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "${completedBooks.size}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (completedBooks.isEmpty()) {
                            Text(
                                text = TranslationHelper.getTranslation("stats_completed_books_empty", lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val completedDateFmt = remember { SimpleDateFormat("dd.MM.yyyy", Locale.US) }
                            completedBooks.forEachIndexed { idx, book ->
                                val stLabel = if (book.examStage.isNotBlank()) book.examStage else ""
                                val addedText = if (book.addedAt > 0L) {
                                    String.format(
                                        TranslationHelper.getTranslation("bookshelf_added_date_fmt", lang),
                                        completedDateFmt.format(Date(book.addedAt))
                                    )
                                } else ""
                                val completedText = if (book.completedAt > 0L) {
                                    String.format(
                                        TranslationHelper.getTranslation("bookshelf_completed_date_fmt", lang),
                                        completedDateFmt.format(Date(book.completedAt))
                                    )
                                } else ""
                                val rowKey = "${book.examStage}|${book.subject}|${book.publisher}|${book.bookName}|$idx"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = book.displayFullTitle(),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val subjLoc = TranslationHelper.localizeSubject(book.subject, lang, userTrack)
                                        val metaLine = listOf(stLabel, subjLoc).filter { it.isNotBlank() }.joinToString(" • ")
                                        if (metaLine.isNotBlank()) {
                                            Text(
                                                text = metaLine,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        val datesLine = listOf(addedText, completedText).filter { it.isNotBlank() }.joinToString(" • ")
                                        if (datesLine.isNotBlank()) {
                                            Text(
                                                text = datesLine,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Box {
                                        IconButton(
                                            onClick = {
                                                performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                                                expandedCompletedBookKey = rowKey
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("stats_completed_book_menu_$idx")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.MoreVert,
                                                contentDescription = TranslationHelper.getTranslation("more_options", lang),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = expandedCompletedBookKey == rowKey,
                                            onDismissRequest = { expandedCompletedBookKey = null }
                                        ) {
                                            DropdownMenuItem(
                                                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                                text = { Text(TranslationHelper.getTranslation("edit", lang)) },
                                                modifier = Modifier.testTag("stats_completed_edit_btn"),
                                                onClick = {
                                                    performAppHaptic(view, AppHapticTone.KEY_TAP)
                                                    expandedCompletedBookKey = null
                                                    editingCompletedBook = book
                                                }
                                            )
                                            DropdownMenuItem(
                                                leadingIcon = { Icon(Icons.Filled.MergeType, contentDescription = null) },
                                                text = { Text(TranslationHelper.getTranslation("bookshelf_merge_btn", lang)) },
                                                enabled = savedBooks.size >= 2,
                                                modifier = Modifier.testTag("stats_completed_merge_btn"),
                                                onClick = {
                                                    performAppHaptic(view, AppHapticTone.KEY_TAP)
                                                    expandedCompletedBookKey = null
                                                    mergingCompletedBook = book
                                                }
                                            )
                                            DropdownMenuItem(
                                                leadingIcon = { Icon(Icons.Filled.Restore, contentDescription = null) },
                                                text = { Text(TranslationHelper.getTranslation("bookshelf_restore_to_shelf", lang)) },
                                                modifier = Modifier.testTag("stats_completed_restore_btn"),
                                                onClick = {
                                                    performAppHaptic(view, AppHapticTone.CONFIRM)
                                                    expandedCompletedBookKey = null
                                                    viewModel.uncompleteBook(book)
                                                    Toast.makeText(
                                                        context,
                                                        String.format(
                                                            TranslationHelper.getTranslation("bookshelf_restored_toast_fmt", lang),
                                                            book.displayFullTitle()
                                                        ),
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. Oturum Geçmişleri (collapsed by default)
            item(key = "stats_sessions_header") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                            isSessionsExpanded = !isSessionsExpanded
                        }
                        .testTag("stats_sessions_toggle"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${TranslationHelper.getTranslation("stats_sessions_title", lang)} (${periodSessions.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Icon(
                            imageVector = if (isSessionsExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                            contentDescription = TranslationHelper.getTranslation("stats_sessions_title", lang),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (isSessionsExpanded) {
                if (periodSessions.isEmpty()) {
                    item(key = "stats_sessions_empty") {
                        Text(
                            text = TranslationHelper.getTranslation("stats_no_sessions_yet", lang),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(periodSessions, key = { "sess_${it.id}_${it.timestamp}" }) { session ->
                        val mins = session.durationSeconds / 60
                        val dateLoc = if (lang == "TR") Locale("tr", "TR") else Locale.ENGLISH
                        val formattedDate = SimpleDateFormat("dd MMM yyyy - HH:mm", dateLoc).format(Date(session.timestamp))

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(
                                                    if (session.sessionType == "POMODORO") MaterialTheme.colorScheme.primaryContainer
                                                    else MaterialTheme.colorScheme.secondaryContainer
                                                )
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = session.sessionType,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (session.sessionType == "POMODORO") MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSecondaryContainer,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = TranslationHelper.localizeSubject(session.subject, lang, userTrack),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    val stageSuffix = if (session.examStage.isNotBlank()) " • ${session.examStage}" else ""
                                    Text(
                                        text = "$formattedDate • $mins $minS$stageSuffix",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                IconButton(
                                    onClick = { viewModel.deleteSession(session) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = TranslationHelper.getTranslation("delete", lang),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 8. Gün Sonları (collapsed by default — at the very bottom)
            item(key = "stats_notes_header") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                            isNotesExpanded = !isNotesExpanded
                        }
                        .testTag("stats_notes_toggle"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${TranslationHelper.getTranslation("stats_notes_section_title", lang)} (${periodNotes.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = if (isNotesExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                            contentDescription = TranslationHelper.getTranslation("stats_notes_section_title", lang),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (isNotesExpanded) {
                if (periodNotes.isEmpty()) {
                    item(key = "stats_notes_empty") {
                        Text(
                            text = TranslationHelper.getTranslation("stats_no_notes_yet", lang),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(periodNotes, key = { "note_${it.dateStr}" }) { note ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = note.dateStr,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (note.mood.isNotBlank()) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = TranslationHelper.localizeMood(note.mood, lang),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                    if (note.noteText.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = note.noteText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { viewModel.deleteNote(note) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = TranslationHelper.getTranslation("delete", lang),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "stats_license_footer") {
                Text(
                    text = TranslationHelper.getTranslation("license_footer_note", lang),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 12.dp)
                        .testTag("stats_license_footer")
                )
            }
        }
    }

    editingCompletedBook?.let { target ->
        BookFormDialog(
            title = TranslationHelper.getTranslation("bookshelf_edit_book_title", lang),
            initialStage = target.examStage,
            initialSubject = target.subject,
            initialBookName = target.bookName,
            initialPublisher = target.publisher,
            isEditing = true,
            examTarget = examTarget,
            userTrack = userTrack,
            ydtLanguage = ydtLanguage,
            viewModel = viewModel,
            lang = lang,
            dialogTag = "stats_completed_edit_dialog",
            nameInputTag = "stats_completed_edit_name_input",
            confirmBtnTag = "stats_completed_edit_confirm_btn",
            onDismiss = { editingCompletedBook = null },
            onDelete = {
                performAppHaptic(view, AppHapticTone.CONFIRM)
                viewModel.deleteBookFromLibrary(target)
                editingCompletedBook = null
            },
            onMergeRequest = if (savedBooks.size >= 2) {
                {
                    performAppHaptic(view, AppHapticTone.KEY_TAP)
                    mergingCompletedBook = target
                    editingCompletedBook = null
                }
            } else null,
            onSave = { stage, subject, updatedName, updatedPublisher ->
                performAppHaptic(view, AppHapticTone.CONFIRM)
                viewModel.updateBookInLibrary(
                    oldEntry = target,
                    newBookNameInput = updatedName,
                    newStage = stage,
                    newSubject = subject,
                    newPublisher = updatedPublisher
                )
                editingCompletedBook = null
            }
        )
    }

    mergingCompletedBook?.let { sourceInit ->
        if (savedBooks.size >= 2) {
            MergeBooksDialog(
                books = remember(savedBooks) { SavedBookHelper.sortBooksByBranch(savedBooks) },
                initialSource = sourceInit,
                lang = lang,
                onDismiss = { mergingCompletedBook = null },
                onConfirmMerge = { source, target ->
                    performAppHaptic(view, AppHapticTone.CONFIRM)
                    viewModel.mergeBooks(source, target)
                    mergingCompletedBook = null
                }
            )
        }
    }

    if (showAddPastSessionDialog) {
        var subjectInput by remember { mutableStateOf("Matematik") }
        var durationInput by remember { mutableStateOf("30") }
        val todayStr = remember {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
        }
        var dateStrInput by remember { mutableStateOf(todayStr) }

        AlertDialog(
            onDismissRequest = { showAddPastSessionDialog = false },
            title = { Text(TranslationHelper.getTranslation("stats_add_past_title", lang)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = subjectInput,
                        onValueChange = { subjectInput = it },
                        label = { Text(TranslationHelper.getTranslation("agenda_subject_label", lang)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = durationInput,
                        onValueChange = { durationInput = it.filter { c -> c.isDigit() } },
                        label = { Text(TranslationHelper.getTranslation("stats_duration_min_label", lang)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = dateStrInput,
                        onValueChange = { dateStrInput = it },
                        label = { Text(TranslationHelper.getTranslation("stats_date_format_label", lang)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val dur = durationInput.toLongOrNull() ?: 0L
                        if (subjectInput.isNotBlank() && dur > 0) {
                            viewModel.insertPastSession(subjectInput.trim(), dur, dateStrInput)
                            showAddPastSessionDialog = false
                        } else {
                            Toast.makeText(
                                context,
                                TranslationHelper.getTranslation("stats_past_invalid_warn", lang),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                ) {
                    Text(TranslationHelper.getTranslation("add", lang))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddPastSessionDialog = false }) {
                    Text(TranslationHelper.getTranslation("cancel", lang))
                }
            }
        )
    }

    if (showPdfExportDialog) {
        AlertDialog(
            modifier = Modifier.testTag("stats_pdf_export_dialog"),
            onDismissRequest = { showPdfExportDialog = false },
            title = { Text(TranslationHelper.getTranslation("stats_pdf_export_title", lang)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                            savePdfFileLauncher.launch("baslayalim_rapor_$stamp.pdf")
                            showPdfExportDialog = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("stats_pdf_save_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(TranslationHelper.getTranslation("stats_pdf_save_btn", lang))
                    }
                    OutlinedButton(
                        onClick = {
                            try {
                                val file = StudyPdfReportHelper.createTempPdfFile(context, buildPdfData())
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    file
                                )
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/pdf"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(
                                    Intent.createChooser(
                                        shareIntent,
                                        TranslationHelper.getTranslation("stats_pdf_share_btn", lang)
                                    )
                                )
                            } catch (_: Exception) {
                                Toast.makeText(
                                    context,
                                    TranslationHelper.getTranslation("error_generic", lang),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            showPdfExportDialog = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("stats_pdf_share_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(TranslationHelper.getTranslation("stats_pdf_share_btn", lang))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPdfExportDialog = false }) {
                    Text(TranslationHelper.getTranslation("close", lang))
                }
            }
        )
    }
}

@Composable
private fun SubjectDeltaRow(
    delta: SubjectComparisonStat,
    lang: String,
    userTrack: String,
    minS: String,
    testUnit: String
) {
    val diffMin = delta.currentMinutes - delta.previousMinutes
    val diffTest = delta.currentTests - delta.previousTests
    val stagePrefix = if (delta.examStage.isNotBlank() && delta.examStage != "GENEL") "${delta.examStage} " else ""
    val minPart = if (diffMin >= 0) "+$diffMin $minS" else "$diffMin $minS"
    val testPart = if (diffTest != 0) " • ${if (diffTest > 0) "+$diffTest" else "$diffTest"} $testUnit" else ""
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$stagePrefix${TranslationHelper.localizeSubject(delta.subject, lang, userTrack)}",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "$minPart$testPart",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (diffMin > 0 || diffTest > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HighlightMetricRow(
    label: String,
    value: String,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(tag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(0.58f),
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DetailMiniStatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
