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

package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class SubjectPracticeStat(
    val subject: String,
    val totalTests: Int,
    val entryCount: Int,
    val examStage: String = ""
)

data class SubjectTimeStat(
    val subject: String,
    val examStage: String,
    val totalSeconds: Long
)

data class StageStat(
    val stage: String, // "TYT", "AYT", "YDT", "GENEL"
    val totalMinutes: Int,
    val sessionCount: Int,
    val testsSolved: Int,
    val topicsReviewed: Int,
    val denemesSolved: Int
)

data class SubjectComparisonStat(
    val subject: String,
    val examStage: String,
    val currentMinutes: Int,
    val previousMinutes: Int,
    val currentTests: Int,
    val previousTests: Int,
    val currentQuestions: Int,
    val previousQuestions: Int
)

data class PeriodComparisonSummary(
    val periodKey: String, // "TODAY", "WEEK", "MONTH", "ALL"
    val primaryLabelKey: String = "",
    val currentMinutes: Int = 0,
    val referenceMinutes: Int = 0,
    val currentTests: Int = 0,
    val referenceTests: Int = 0,
    val currentQuestions: Int = 0,
    val referenceQuestions: Int = 0,
    val weeklyDailyAvgMinutes: Int = 0,
    val weeklyDailyAvgTests: Int = 0,
    val weeklyDailyAvgQuestions: Int = 0,
    val bestDayDateStr: String = "",
    val bestDayMinutes: Int = 0,
    val bestDayTests: Int = 0,
    val bestDayQuestions: Int = 0,
    val bestWeekLabel: String = "",
    val bestWeekMinutes: Int = 0,
    val bestWeekTests: Int = 0,
    val bestWeekQuestions: Int = 0,
    val subjectDeltas: List<SubjectComparisonStat> = emptyList()
)

data class DashboardStats(
    val averageDailyMinutes: Int = 0,
    val todayTotalMinutes: Int = 0,
    val totalAllTimeMinutes: Int = 0,
    val activeDaysCount: Int = 0,
    val totalTestsSolved: Int = 0,
    val totalQuestionsSolved: Int = 0,
    val totalTopicsReviewed: Int = 0,
    val totalDenemesSolved: Int = 0,
    val bestDayDateStr: String = "",
    val bestDayMinutes: Int = 0,
    val topSubjectByTime: SubjectTimeStat? = null,
    val topSubjectByTests: SubjectPracticeStat? = null,
    val practiceBySubject: List<SubjectPracticeStat> = emptyList(),
    val practiceBySubjectAndStage: List<SubjectPracticeStat> = emptyList(),
    val timeBySubjectAndStage: List<SubjectTimeStat> = emptyList(),
    val stageStats: List<StageStat> = emptyList(),
    val dailyMinutesSeries: List<Pair<String, Int>> = emptyList()
)

object StudyStatsCalculator {

    fun resolveStageLabel(rawStage: String, subject: String = ""): String {
        val s = rawStage.trim().uppercase(Locale.US)
        if (s == "KARISIK" || s == "KARIŞIK" || s == "MIXED") return "GENEL"
        if (s == "TYT" || s == "AYT" || s == "YDT") return s
        val subUpper = subject.trim().uppercase(Locale.US)
        return when {
            subUpper == "KARISIK" || subUpper == "KARIŞIK" || subUpper == "MIXED" -> "GENEL"
            subUpper.startsWith("TYT ") || subUpper == "PARAGRAF" || subUpper == "PROBLEM" -> "TYT"
            subUpper.startsWith("YDT ") -> "YDT"
            subUpper.startsWith("AYT ") -> "AYT"
            else -> "GENEL"
        }
    }

    fun currentWeekDateRangeKeys(nowMillis: Long = System.currentTimeMillis()): Pair<String, String> {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val diffFromMonday = when (dayOfWeek) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
        cal.add(Calendar.DAY_OF_YEAR, -diffFromMonday)
        val mondayKey = dateFmt.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, 6)
        val sundayKey = dateFmt.format(cal.time)
        return mondayKey to sundayKey
    }

    fun currentMonthDateRangeKeys(nowMillis: Long = System.currentTimeMillis()): Pair<String, String> {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val startCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = (startCal.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
        }
        return dateFmt.format(startCal.time) to dateFmt.format(endCal.time)
    }

    private fun inclusiveCalendarDaysBetween(startMillis: Long, endMillis: Long): Int {
        val startCal = Calendar.getInstance().apply {
            timeInMillis = startMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = Calendar.getInstance().apply {
            timeInMillis = endMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffMs = (endCal.timeInMillis - startCal.timeInMillis).coerceAtLeast(0L)
        return ((diffMs / (24L * 3600L * 1000L)).toInt() + 1).coerceAtLeast(1)
    }

    fun todayDateRangeKeys(nowMillis: Long = System.currentTimeMillis()): Pair<String, String> {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val key = dateFmt.format(Date(nowMillis))
        return key to key
    }

    fun computeToday(
        sessions: List<StudySession>,
        notes: List<DailyNote>,
        nowMillis: Long = System.currentTimeMillis()
    ): DashboardStats {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayKey = dateFmt.format(Date(nowMillis))
        val todaySessions = sessions.filter { s ->
            val key = s.dateFormatted.ifBlank { dateFmt.format(Date(s.timestamp)) }
            key == todayKey
        }
        val todayNotes = notes.filter { it.dateStr == todayKey }
        return compute(todaySessions, todayNotes, nowMillis, nowMillis)
    }

    fun computeRange(
        sessions: List<StudySession>,
        notes: List<DailyNote>,
        startDateKey: String,
        endDateKey: String,
        nowMillis: Long = System.currentTimeMillis()
    ): DashboardStats {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val filteredSessions = sessions.filter { s ->
            val key = s.dateFormatted.ifBlank { dateFmt.format(Date(s.timestamp)) }
            key >= startDateKey && key <= endDateKey
        }
        val filteredNotes = notes.filter { it.dateStr >= startDateKey && it.dateStr <= endDateKey }
        return compute(filteredSessions, filteredNotes, nowMillis, null)
    }

    fun computeComparison(
        periodKey: String, // "TODAY", "WEEK", "MONTH", "ALL"
        sessions: List<StudySession>,
        notes: List<DailyNote>,
        nowMillis: Long = System.currentTimeMillis()
    ): PeriodComparisonSummary {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        fun dayShift(days: Int, baseMs: Long = nowMillis): String {
            val c = Calendar.getInstance().apply {
                timeInMillis = baseMs
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_YEAR, days)
            }
            return dateFmt.format(c.time)
        }
        fun mondayOf(baseMs: Long): Calendar = Calendar.getInstance().apply {
            timeInMillis = baseMs
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            val diff = when (get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                Calendar.SUNDAY -> 6
                else -> 0
            }
            add(Calendar.DAY_OF_YEAR, -diff)
        }

        // Precompute per-day totals across all history for best-day / best-week records.
        val daySessionSecs = mutableMapOf<String, Long>()
        val dayAgendaMins = mutableMapOf<String, Int>()
        val dayTests = mutableMapOf<String, Int>()
        val dayQuestions = mutableMapOf<String, Int>()
        sessions.forEach { s ->
            val key = s.dateFormatted.ifBlank { dateFmt.format(Date(s.timestamp)) }
            if (s.durationSeconds > 0L) {
                daySessionSecs[key] = (daySessionSecs[key] ?: 0L) + s.durationSeconds
            }
        }
        notes.forEach { n ->
            if (n.studyDurationMinutes > 0) {
                dayAgendaMins[n.dateStr] = maxOf(dayAgendaMins[n.dateStr] ?: 0, n.studyDurationMinutes)
            }
            n.getSubjectBullets().forEach { b ->
                when (b.studyType) {
                    AgendaSubjectBullet.STUDY_TYPE_PRACTICE -> {
                        dayTests[n.dateStr] = (dayTests[n.dateStr] ?: 0) + b.testCount.coerceAtLeast(1)
                        dayQuestions[n.dateStr] = (dayQuestions[n.dateStr] ?: 0) + b.totalQuestions.coerceAtLeast(0)
                    }
                    AgendaSubjectBullet.STUDY_TYPE_TIMER -> {
                        if (b.testCount > 0) {
                            dayTests[n.dateStr] = (dayTests[n.dateStr] ?: 0) + b.testCount
                        }
                        if (b.totalQuestions > 0) {
                            dayQuestions[n.dateStr] = (dayQuestions[n.dateStr] ?: 0) + b.totalQuestions
                        }
                    }
                    AgendaSubjectBullet.STUDY_TYPE_DENEME -> {
                        if (b.totalQuestions > 0) {
                            dayQuestions[n.dateStr] = (dayQuestions[n.dateStr] ?: 0) + b.totalQuestions
                        }
                    }
                }
            }
        }
        val allDates = (daySessionSecs.keys + dayAgendaMins.keys + dayTests.keys + dayQuestions.keys).toSet()
        var bestDayKey = ""
        var bestDayMins = 0
        var bestDayT = 0
        var bestDayQ = 0

        val weekTotals = mutableMapOf<String, Triple<Int, Int, Int>>() // mondayKey -> (mins, tests, questions)
        allDates.forEach { dk ->
            val sm = (((daySessionSecs[dk] ?: 0L) + 30L) / 60L).toInt()
            val dm = maxOf(sm, dayAgendaMins[dk] ?: 0)
            val dt = dayTests[dk] ?: 0
            val dq = dayQuestions[dk] ?: 0
            if (dm > bestDayMins || (dm == bestDayMins && dq > bestDayQ) || (dm == bestDayMins && dq == bestDayQ && dt > bestDayT)) {
                if (dm > 0 || dt > 0 || dq > 0) {
                    bestDayKey = dk
                    bestDayMins = dm
                    bestDayT = dt
                    bestDayQ = dq
                }
            }
            val parsed = runCatching { dateFmt.parse(dk)?.time }.getOrNull()
            if (parsed != null) {
                val wk = dateFmt.format(mondayOf(parsed).time)
                val prev = weekTotals[wk] ?: Triple(0, 0, 0)
                weekTotals[wk] = Triple(prev.first + dm, prev.second + dt, prev.third + dq)
            }
        }
        val bestWeekEntry = weekTotals.entries.maxByOrNull { it.value.first * 1000L + it.value.third }
        val bestWeekLabel = bestWeekEntry?.key?.let { wkStart ->
            val cal = runCatching {
                Calendar.getInstance().apply {
                    time = dateFmt.parse(wkStart) ?: Date()
                    add(Calendar.DAY_OF_YEAR, 6)
                }
            }.getOrNull()
            if (cal != null) "$wkStart - ${dateFmt.format(cal.time)}" else wkStart
        } ?: ""

        fun buildSubjectDeltas(currentStats: DashboardStats, prevStats: DashboardStats): List<SubjectComparisonStat> {
            val keys = linkedSetOf<Pair<String, String>>()
            currentStats.timeBySubjectAndStage.forEach { keys.add(it.subject to it.examStage) }
            prevStats.timeBySubjectAndStage.forEach { keys.add(it.subject to it.examStage) }
            currentStats.practiceBySubjectAndStage.forEach { keys.add(it.subject to it.examStage) }
            prevStats.practiceBySubjectAndStage.forEach { keys.add(it.subject to it.examStage) }

            val curTime = currentStats.timeBySubjectAndStage.associate { (it.subject to it.examStage) to ((it.totalSeconds + 30L) / 60L).toInt() }
            val prvTime = prevStats.timeBySubjectAndStage.associate { (it.subject to it.examStage) to ((it.totalSeconds + 30L) / 60L).toInt() }
            val curTests = currentStats.practiceBySubjectAndStage.associate { (it.subject to it.examStage) to it.totalTests }
            val prvTests = prevStats.practiceBySubjectAndStage.associate { (it.subject to it.examStage) to it.totalTests }

            return keys.map { key ->
                SubjectComparisonStat(
                    subject = key.first,
                    examStage = key.second,
                    currentMinutes = curTime[key] ?: 0,
                    previousMinutes = prvTime[key] ?: 0,
                    currentTests = curTests[key] ?: 0,
                    previousTests = prvTests[key] ?: 0,
                    currentQuestions = 0,
                    previousQuestions = 0
                )
            }.filter { it.currentMinutes > 0 || it.previousMinutes > 0 || it.currentTests > 0 || it.previousTests > 0 }
                .sortedByDescending { maxOf(it.currentMinutes, it.previousMinutes) * 10 + maxOf(it.currentTests, it.previousTests) }
                .take(8)
        }

        val (weekStart, weekEnd) = currentWeekDateRangeKeys(nowMillis)
        val weekNowStats = computeRange(sessions, notes, weekStart, weekEnd, nowMillis)
        val weekMon = mondayOf(nowMillis)
        val daysInWeekSoFar = (((nowMillis - weekMon.timeInMillis).coerceAtLeast(0L)) / (24L * 3600L * 1000L)).toInt() + 1

        return when (periodKey) {
            "TODAY" -> {
                val todayStats = computeToday(sessions, notes, nowMillis)
                val yesterdayKey = dayShift(-1)
                val yesterdayStats = computeRange(sessions, notes, yesterdayKey, yesterdayKey, nowMillis)
                PeriodComparisonSummary(
                    periodKey = "TODAY",
                    primaryLabelKey = "stats_cmp_vs_yesterday",
                    currentMinutes = todayStats.totalAllTimeMinutes,
                    referenceMinutes = yesterdayStats.totalAllTimeMinutes,
                    currentTests = todayStats.totalTestsSolved,
                    referenceTests = yesterdayStats.totalTestsSolved,
                    currentQuestions = todayStats.totalQuestionsSolved,
                    referenceQuestions = yesterdayStats.totalQuestionsSolved,
                    weeklyDailyAvgMinutes = weekNowStats.totalAllTimeMinutes / daysInWeekSoFar.coerceAtLeast(1),
                    weeklyDailyAvgTests = weekNowStats.totalTestsSolved / daysInWeekSoFar.coerceAtLeast(1),
                    weeklyDailyAvgQuestions = weekNowStats.totalQuestionsSolved / daysInWeekSoFar.coerceAtLeast(1),
                    bestDayDateStr = bestDayKey,
                    bestDayMinutes = bestDayMins,
                    bestDayTests = bestDayT,
                    bestDayQuestions = bestDayQ,
                    bestWeekLabel = bestWeekLabel,
                    bestWeekMinutes = bestWeekEntry?.value?.first ?: 0,
                    bestWeekTests = bestWeekEntry?.value?.second ?: 0,
                    bestWeekQuestions = bestWeekEntry?.value?.third ?: 0,
                    subjectDeltas = buildSubjectDeltas(todayStats, yesterdayStats)
                )
            }
            "WEEK" -> {
                val prevMon = (weekMon.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -7) }
                val prevSun = (weekMon.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
                val prevWeekStats = computeRange(sessions, notes, dateFmt.format(prevMon.time), dateFmt.format(prevSun.time), nowMillis)
                PeriodComparisonSummary(
                    periodKey = "WEEK",
                    primaryLabelKey = "stats_cmp_vs_last_week",
                    currentMinutes = weekNowStats.totalAllTimeMinutes,
                    referenceMinutes = prevWeekStats.totalAllTimeMinutes,
                    currentTests = weekNowStats.totalTestsSolved,
                    referenceTests = prevWeekStats.totalTestsSolved,
                    currentQuestions = weekNowStats.totalQuestionsSolved,
                    referenceQuestions = prevWeekStats.totalQuestionsSolved,
                    bestDayDateStr = bestDayKey,
                    bestDayMinutes = bestDayMins,
                    bestDayTests = bestDayT,
                    bestDayQuestions = bestDayQ,
                    bestWeekLabel = bestWeekLabel,
                    bestWeekMinutes = bestWeekEntry?.value?.first ?: 0,
                    bestWeekTests = bestWeekEntry?.value?.second ?: 0,
                    bestWeekQuestions = bestWeekEntry?.value?.third ?: 0,
                    subjectDeltas = buildSubjectDeltas(weekNowStats, prevWeekStats)
                )
            }
            "MONTH" -> {
                val (monthStart, monthEnd) = currentMonthDateRangeKeys(nowMillis)
                val monthNowStats = computeRange(sessions, notes, monthStart, monthEnd, nowMillis)
                val prevMonthStartCal = Calendar.getInstance().apply {
                    timeInMillis = nowMillis
                    add(Calendar.MONTH, -1)
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val prevMonthEndCal = (prevMonthStartCal.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                }
                val prevMonthStats = computeRange(
                    sessions,
                    notes,
                    dateFmt.format(prevMonthStartCal.time),
                    dateFmt.format(prevMonthEndCal.time),
                    nowMillis
                )
                PeriodComparisonSummary(
                    periodKey = "MONTH",
                    primaryLabelKey = "stats_cmp_vs_last_month",
                    currentMinutes = monthNowStats.totalAllTimeMinutes,
                    referenceMinutes = prevMonthStats.totalAllTimeMinutes,
                    currentTests = monthNowStats.totalTestsSolved,
                    referenceTests = prevMonthStats.totalTestsSolved,
                    currentQuestions = monthNowStats.totalQuestionsSolved,
                    referenceQuestions = prevMonthStats.totalQuestionsSolved,
                    bestDayDateStr = monthNowStats.bestDayDateStr.ifBlank { bestDayKey },
                    bestDayMinutes = if (monthNowStats.bestDayMinutes > 0) monthNowStats.bestDayMinutes else bestDayMins,
                    bestDayTests = dayTests[monthNowStats.bestDayDateStr] ?: bestDayT,
                    bestDayQuestions = dayQuestions[monthNowStats.bestDayDateStr] ?: bestDayQ,
                    bestWeekLabel = bestWeekLabel,
                    bestWeekMinutes = bestWeekEntry?.value?.first ?: 0,
                    bestWeekTests = bestWeekEntry?.value?.second ?: 0,
                    bestWeekQuestions = bestWeekEntry?.value?.third ?: 0,
                    subjectDeltas = buildSubjectDeltas(monthNowStats, prevMonthStats)
                )
            }
            else -> {
                val allStats = compute(sessions, notes, nowMillis, null)
                PeriodComparisonSummary(
                    periodKey = "ALL",
                    primaryLabelKey = "stats_cmp_all_highlights",
                    currentMinutes = allStats.totalAllTimeMinutes,
                    currentTests = allStats.totalTestsSolved,
                    currentQuestions = allStats.totalQuestionsSolved,
                    bestDayDateStr = bestDayKey,
                    bestDayMinutes = bestDayMins,
                    bestDayTests = bestDayT,
                    bestDayQuestions = bestDayQ,
                    bestWeekLabel = bestWeekLabel,
                    bestWeekMinutes = bestWeekEntry?.value?.first ?: 0,
                    bestWeekTests = bestWeekEntry?.value?.second ?: 0,
                    bestWeekQuestions = bestWeekEntry?.value?.third ?: 0
                )
            }
        }
    }

    fun computeWeekly(
        sessions: List<StudySession>,
        notes: List<DailyNote>,
        nowMillis: Long = System.currentTimeMillis(),
        firstUsageTimestampMillis: Long? = null
    ): DashboardStats {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val (weekStart, weekEnd) = currentWeekDateRangeKeys(nowMillis)
        val weeklySessions = sessions.filter { s ->
            val key = s.dateFormatted.ifBlank { dateFmt.format(Date(s.timestamp)) }
            key >= weekStart && key <= weekEnd
        }
        val weeklyNotes = notes.filter { n ->
            n.dateStr >= weekStart && n.dateStr <= weekEnd
        }
        val weekStartCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffFromMonday = when (weekStartCal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
        val daysInWeekSoFar = diffFromMonday + 1
        val effectiveFirstUsage = firstUsageTimestampMillis?.takeIf { it > 0L }?.let { firstTs ->
            val daysSinceFirst = inclusiveCalendarDaysBetween(firstTs, nowMillis)
            val weekSpanDays = minOf(daysInWeekSoFar, daysSinceFirst).coerceAtLeast(1)
            val spanCal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, -(weekSpanDays - 1))
            }
            spanCal.timeInMillis
        }
        return compute(weeklySessions, weeklyNotes, nowMillis, effectiveFirstUsage)
    }

    fun computeMonthly(
        sessions: List<StudySession>,
        notes: List<DailyNote>,
        nowMillis: Long = System.currentTimeMillis(),
        firstUsageTimestampMillis: Long? = null
    ): DashboardStats {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val (monthStart, monthEnd) = currentMonthDateRangeKeys(nowMillis)
        val monthlySessions = sessions.filter { s ->
            val key = s.dateFormatted.ifBlank { dateFmt.format(Date(s.timestamp)) }
            key >= monthStart && key <= monthEnd
        }
        val monthlyNotes = notes.filter { n ->
            n.dateStr >= monthStart && n.dateStr <= monthEnd
        }
        val monthCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
        }
        val daysInMonthSoFar = monthCal.get(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
        val effectiveFirstUsage = firstUsageTimestampMillis?.takeIf { it > 0L }?.let { firstTs ->
            val daysSinceFirst = inclusiveCalendarDaysBetween(firstTs, nowMillis)
            val monthSpanDays = minOf(daysInMonthSoFar, daysSinceFirst).coerceAtLeast(1)
            val spanCal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, -(monthSpanDays - 1))
            }
            spanCal.timeInMillis
        }
        return compute(monthlySessions, monthlyNotes, nowMillis, effectiveFirstUsage)
    }

    fun compute(
        sessions: List<StudySession>,
        notes: List<DailyNote>,
        nowMillis: Long = System.currentTimeMillis(),
        firstUsageTimestampMillis: Long? = null
    ): DashboardStats {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStr = dateFmt.format(Date(nowMillis))

        val sessionSecondsByDate = mutableMapOf<String, Long>()
        val stageSessionSeconds = mutableMapOf<String, Long>()
        val stageSessionCount = mutableMapOf<String, Int>()
        val subjectStageSeconds = mutableMapOf<Pair<String, String>, Long>()
        val sessionDatesWithStage = mutableSetOf<Pair<String, String>>()

        sessions.forEach { s ->
            val d = s.dateFormatted.ifBlank { dateFmt.format(Date(s.timestamp)) }
            val stage = resolveStageLabel(s.examStage, s.subject)
            if (s.durationSeconds > 0L) {
                sessionSecondsByDate[d] = (sessionSecondsByDate[d] ?: 0L) + s.durationSeconds
                stageSessionSeconds[stage] = (stageSessionSeconds[stage] ?: 0L) + s.durationSeconds
                stageSessionCount[stage] = (stageSessionCount[stage] ?: 0) + 1
                val subKey = s.subject.trim().ifBlank { "Genel" } to stage
                subjectStageSeconds[subKey] = (subjectStageSeconds[subKey] ?: 0L) + s.durationSeconds
                sessionDatesWithStage.add(d to stage)
            }
        }

        val agendaMinutesByDate = mutableMapOf<String, Int>()
        val practiceTestsBySubject = mutableMapOf<String, Pair<Int, Int>>()
        val practiceTestsBySubjectStage = mutableMapOf<Pair<String, String>, Pair<Int, Int>>()
        val stageTests = mutableMapOf<String, Int>()
        val stageReviewed = mutableMapOf<String, Int>()
        val stageDenemes = mutableMapOf<String, Int>()
        val stageManualAgendaMins = mutableMapOf<String, Int>()

        var totalTests = 0
        var totalQuestions = 0
        var totalReviewed = 0
        var totalDenemes = 0

        notes.forEach { note ->
            val bullets = note.getSubjectBullets()
            if (note.studyDurationMinutes > 0 || bullets.isNotEmpty()) {
                agendaMinutesByDate[note.dateStr] = maxOf(
                    agendaMinutesByDate[note.dateStr] ?: 0,
                    note.studyDurationMinutes
                )
            }
            val stagesInNote = mutableSetOf<String>()
            bullets.forEach { b ->
                val stage = if (b.studyType == AgendaSubjectBullet.STUDY_TYPE_DENEME &&
                    b.trialType.uppercase(Locale.US) in listOf("TYT", "AYT", "YDT")
                ) {
                    b.trialType.uppercase(Locale.US)
                } else {
                    resolveStageLabel(b.examStage, b.subject)
                }
                stagesInNote.add(stage)

                when (b.studyType) {
                    AgendaSubjectBullet.STUDY_TYPE_PRACTICE -> {
                        val tests = b.testCount.coerceAtLeast(1)
                        totalTests += tests
                        totalQuestions += b.totalQuestions.coerceAtLeast(0)
                        totalReviewed += 1
                        stageTests[stage] = (stageTests[stage] ?: 0) + tests
                        stageReviewed[stage] = (stageReviewed[stage] ?: 0) + 1

                        val subj = b.subject.trim().ifBlank { "Genel" }
                        val cur = practiceTestsBySubject[subj] ?: (0 to 0)
                        practiceTestsBySubject[subj] = (cur.first + tests) to (cur.second + 1)

                        val curSt = practiceTestsBySubjectStage[subj to stage] ?: (0 to 0)
                        practiceTestsBySubjectStage[subj to stage] = (curSt.first + tests) to (curSt.second + 1)
                    }
                    AgendaSubjectBullet.STUDY_TYPE_TIMER -> {
                        if (b.testCount > 0) {
                            val tests = b.testCount
                            totalTests += tests
                            stageTests[stage] = (stageTests[stage] ?: 0) + tests

                            val subj = b.subject.trim().ifBlank { "Genel" }
                            val cur = practiceTestsBySubject[subj] ?: (0 to 0)
                            practiceTestsBySubject[subj] = (cur.first + tests) to (cur.second + 1)

                            val curSt = practiceTestsBySubjectStage[subj to stage] ?: (0 to 0)
                            practiceTestsBySubjectStage[subj to stage] = (curSt.first + tests) to (curSt.second + 1)
                        }
                        if (b.totalQuestions > 0) {
                            totalQuestions += b.totalQuestions
                        }
                    }
                    AgendaSubjectBullet.STUDY_TYPE_REVIEW -> {
                        totalReviewed += 1
                        stageReviewed[stage] = (stageReviewed[stage] ?: 0) + 1
                    }
                    AgendaSubjectBullet.STUDY_TYPE_DENEME -> {
                        totalDenemes += 1
                        totalQuestions += b.totalQuestions.coerceAtLeast(0)
                        stageDenemes[stage] = (stageDenemes[stage] ?: 0) + 1
                    }
                }
            }
            val noteSessionSecs = sessionSecondsByDate[note.dateStr] ?: 0L
            val noteSessionMins = ((noteSessionSecs + 30L) / 60L).toInt()
            val extraAgendaMins = (note.studyDurationMinutes - noteSessionMins).coerceAtLeast(0)
            if (extraAgendaMins > 0) {
                val targetStages = if (stagesInNote.isNotEmpty()) stagesInNote else setOf("GENEL")
                val share = extraAgendaMins / targetStages.size
                targetStages.forEach { st ->
                    stageManualAgendaMins[st] = (stageManualAgendaMins[st] ?: 0) + share
                }
            }
        }

        val allActiveDates = (sessionSecondsByDate.keys + agendaMinutesByDate.keys).toSet()
        var totalMinutes = 0
        var bestDayDateStr = ""
        var bestDayMinutes = 0
        allActiveDates.forEach { dateKey ->
            val sessionMins = (((sessionSecondsByDate[dateKey] ?: 0L) + 30L) / 60L).toInt()
            val agendaMins = agendaMinutesByDate[dateKey] ?: 0
            val dayMins = maxOf(sessionMins, agendaMins)
            totalMinutes += dayMins
            if (dayMins > bestDayMinutes || (dayMins == bestDayMinutes && dayMins > 0 && dateKey > bestDayDateStr)) {
                bestDayMinutes = dayMins
                bestDayDateStr = dateKey
            }
        }

        val todaySessionMins = (((sessionSecondsByDate[todayStr] ?: 0L) + 30L) / 60L).toInt()
        val todayAgendaMins = agendaMinutesByDate[todayStr] ?: 0
        val todayMinutes = maxOf(todaySessionMins, todayAgendaMins)

        val activeDays = allActiveDates.count { dateKey ->
            val sm = (((sessionSecondsByDate[dateKey] ?: 0L) + 30L) / 60L).toInt()
            val am = agendaMinutesByDate[dateKey] ?: 0
            maxOf(sm, am) > 0
        }
        val totalDaysDenominator = if (firstUsageTimestampMillis != null && firstUsageTimestampMillis > 0L) {
            maxOf(inclusiveCalendarDaysBetween(firstUsageTimestampMillis, nowMillis), activeDays, 1)
        } else {
            activeDays
        }
        val avgMinutes = if (totalDaysDenominator > 0) totalMinutes / totalDaysDenominator else 0

        val subjectStats = practiceTestsBySubject.entries
            .map { (subj, pair) -> SubjectPracticeStat(subj, pair.first, pair.second) }
            .sortedByDescending { it.totalTests }

        val subjectStageStats = practiceTestsBySubjectStage.entries
            .map { (key, pair) ->
                SubjectPracticeStat(
                    subject = key.first,
                    totalTests = pair.first,
                    entryCount = pair.second,
                    examStage = key.second
                )
            }
            .sortedByDescending { it.totalTests }

        val timeStageStats = subjectStageSeconds.entries
            .map { (key, secs) -> SubjectTimeStat(key.first, key.second, secs) }
            .sortedByDescending { it.totalSeconds }

        val stageOrder = listOf("TYT", "AYT", "YDT", "GENEL")
        val allStageKeys = (stageSessionSeconds.keys + stageTests.keys + stageReviewed.keys + stageDenemes.keys + stageManualAgendaMins.keys)
            .sortedBy { st -> stageOrder.indexOf(st).let { if (it < 0) 99 else it } }
        val stageStats = allStageKeys.map { st ->
            val sessMins = (((stageSessionSeconds[st] ?: 0L) + 30L) / 60L).toInt()
            val manualMins = stageManualAgendaMins[st] ?: 0
            StageStat(
                stage = st,
                totalMinutes = sessMins + manualMins,
                sessionCount = stageSessionCount[st] ?: 0,
                testsSolved = stageTests[st] ?: 0,
                topicsReviewed = stageReviewed[st] ?: 0,
                denemesSolved = stageDenemes[st] ?: 0
            )
        }.filter { it.totalMinutes > 0 || it.testsSolved > 0 || it.topicsReviewed > 0 || it.denemesSolved > 0 }

        val seriesCal = Calendar.getInstance()
        seriesCal.timeInMillis = nowMillis
        val seriesFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val last7Days = (6 downTo 0).map { offset ->
            seriesCal.timeInMillis = nowMillis
            seriesCal.add(Calendar.DAY_OF_YEAR, -offset)
            val key = seriesFmt.format(seriesCal.time)
            val sMins = (((sessionSecondsByDate[key] ?: 0L) + 30L) / 60L).toInt()
            val aMins = agendaMinutesByDate[key] ?: 0
            key to maxOf(sMins, aMins)
        }

        return DashboardStats(
            averageDailyMinutes = avgMinutes,
            todayTotalMinutes = todayMinutes,
            totalAllTimeMinutes = totalMinutes,
            activeDaysCount = activeDays,
            totalTestsSolved = totalTests,
            totalQuestionsSolved = totalQuestions,
            totalTopicsReviewed = totalReviewed,
            totalDenemesSolved = totalDenemes,
            bestDayDateStr = bestDayDateStr,
            bestDayMinutes = bestDayMinutes,
            topSubjectByTime = timeStageStats.firstOrNull(),
            topSubjectByTests = subjectStageStats.firstOrNull(),
            practiceBySubject = subjectStats,
            practiceBySubjectAndStage = subjectStageStats,
            timeBySubjectAndStage = timeStageStats,
            stageStats = stageStats,
            dailyMinutesSeries = last7Days
        )
    }
}

enum class PeriodReportType {
    WEEKLY,
    MONTHLY
}

data class PeriodicReportSummary(
    val periodKey: String,
    val periodType: PeriodReportType,
    val startDateStr: String,
    val endDateStr: String,
    val stats: DashboardStats,
    val pomodoroBlocks: Int = 0
)

object StudyReportEvaluator {

    private fun dateKeyOfSession(session: StudySession): String {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return session.dateFormatted.ifBlank { dateFmt.format(Date(session.timestamp)) }
    }

    fun computeRangeStats(
        sessions: List<StudySession>,
        notes: List<DailyNote>,
        startDateStr: String,
        endDateStr: String,
        referenceNowMillis: Long = System.currentTimeMillis()
    ): Pair<DashboardStats, Int> {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val filteredSessions = sessions.filter { s ->
            val key = dateKeyOfSession(s)
            key >= startDateStr && key <= endDateStr
        }
        val filteredNotes = notes.filter { n ->
            n.dateStr >= startDateStr && n.dateStr <= endDateStr
        }
        val rangeStartMillis = try {
            dateFmt.parse(startDateStr)?.time
        } catch (_: Exception) {
            null
        }
        val rangeEndMillis = try {
            dateFmt.parse(endDateStr)?.time?.coerceAtMost(referenceNowMillis)
        } catch (_: Exception) {
            referenceNowMillis
        } ?: referenceNowMillis

        val stats = StudyStatsCalculator.compute(
            sessions = filteredSessions,
            notes = filteredNotes,
            nowMillis = rangeEndMillis,
            firstUsageTimestampMillis = rangeStartMillis
        )
        val pomos = filteredSessions
            .filter { it.sessionType == "POMODORO" }
            .sumOf { it.blocksCompleted }
        return stats to pomos
    }

    fun evaluatePendingReport(
        sessions: List<StudySession>,
        notes: List<DailyNote>,
        lastReportedWeekKey: String,
        lastReportedMonthKey: String,
        nowMillis: Long = System.currentTimeMillis()
    ): PeriodicReportSummary? {
        if (sessions.isEmpty() && notes.isEmpty()) return null
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val calNow = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        // 1. Month-end report (triggered on last day of active month, or in the following month if missed)
        val isLastDayOfMonth = calNow.get(Calendar.DAY_OF_MONTH) == calNow.getActualMaximum(Calendar.DAY_OF_MONTH)
        val targetMonthCal = (calNow.clone() as Calendar).apply {
            if (!isLastDayOfMonth) {
                add(Calendar.MONTH, -1)
            }
        }
        val mStartCal = (targetMonthCal.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val mEndCal = (targetMonthCal.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
        }
        val mStartStr = dateFmt.format(mStartCal.time)
        val mEndStr = dateFmt.format(mEndCal.time)
        val mKey = "M_${mStartStr.substring(0, 7)}"
        if (lastReportedMonthKey != mKey) {
            val (mStats, mPomos) = computeRangeStats(sessions, notes, mStartStr, mEndStr, nowMillis)
            if (hasAnyReportData(mStats, mPomos)) {
                return PeriodicReportSummary(
                    periodKey = mKey,
                    periodType = PeriodReportType.MONTHLY,
                    startDateStr = mStartStr,
                    endDateStr = mEndStr,
                    stats = mStats,
                    pomodoroBlocks = mPomos
                )
            }
        }

        // 2. Weekly completion report (most recently finished Monday..Sunday week)
        val currentWeekMonday = (calNow.clone() as Calendar).apply {
            firstDayOfWeek = Calendar.MONDAY
            val diff = when (get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                Calendar.SUNDAY -> 6
                else -> 0
            }
            add(Calendar.DAY_OF_YEAR, -diff)
        }
        val prevWeekMonday = (currentWeekMonday.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -7)
        }
        val prevWeekSunday = (currentWeekMonday.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -1)
        }
        val wStartStr = dateFmt.format(prevWeekMonday.time)
        val wEndStr = dateFmt.format(prevWeekSunday.time)
        val wKey = "W_${wStartStr}_$wEndStr"
        if (lastReportedWeekKey != wKey) {
            val (wStats, wPomos) = computeRangeStats(sessions, notes, wStartStr, wEndStr, nowMillis)
            if (hasAnyReportData(wStats, wPomos)) {
                return PeriodicReportSummary(
                    periodKey = wKey,
                    periodType = PeriodReportType.WEEKLY,
                    startDateStr = wStartStr,
                    endDateStr = wEndStr,
                    stats = wStats,
                    pomodoroBlocks = wPomos
                )
            }
        }

        return null
    }

    private fun hasAnyReportData(stats: DashboardStats, pomodoroBlocks: Int): Boolean {
        return stats.totalAllTimeMinutes > 0 ||
            stats.totalTestsSolved > 0 ||
            stats.totalTopicsReviewed > 0 ||
            stats.totalDenemesSolved > 0 ||
            pomodoroBlocks > 0
    }
}

