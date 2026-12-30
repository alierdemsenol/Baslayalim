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

package com.example.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.model.AgendaSubjectBullet
import com.example.data.model.DailyNote
import com.example.data.model.DashboardStats
import com.example.data.model.PeriodComparisonSummary
import com.example.data.model.StudySession
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class StudyPdfReportData(
    val userName: String,
    val examTarget: String,
    val userTrack: String,
    val lang: String,
    val stats: DashboardStats,
    val sessions: List<StudySession>,
    val notes: List<DailyNote>,
    val periodTitle: String? = null,
    val comparison: PeriodComparisonSummary? = null
)

object StudyPdfReportHelper {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN * 2)

    private val PINK = Color.parseColor("#E82555")
    private val PINK_TINT = Color.parseColor("#FFF0F5")
    private val BORDER_PINK = Color.parseColor("#F5C4D6")
    private val DARK_TEXT = Color.parseColor("#1D1519")
    private val MUTED_TEXT = Color.parseColor("#6B525E")
    private val TRACK_BG = Color.parseColor("#F9EBF1")

    fun createPdfDocument(data: StudyPdfReportData): PdfDocument {
        val doc = PdfDocument()
        val isTr = data.lang.equals("TR", ignoreCase = true)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = DARK_TEXT
            textSize = 19f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MUTED_TEXT
            textSize = 10.5f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PINK
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = DARK_TEXT
            textSize = 10f
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = DARK_TEXT
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MUTED_TEXT
            textSize = 9f
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PINK
            style = Paint.Style.FILL
        }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PINK_TINT
            style = Paint.Style.FILL
        }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BORDER_PINK
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TRACK_BG
            style = Paint.Style.FILL
        }

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = MARGIN

        fun drawHeaderBar() {
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 8f, accentPaint)
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - MARGIN) {
                canvas.drawText(
                    "Başlayalım • GNU GPLv3",
                    MARGIN,
                    PAGE_HEIGHT - 16f,
                    mutedPaint
                )
                canvas.drawText(
                    if (isTr) "Sayfa $pageNumber" else "Page $pageNumber",
                    PAGE_WIDTH - MARGIN - 45f,
                    PAGE_HEIGHT - 16f,
                    mutedPaint
                )
                doc.finishPage(page)
                pageNumber += 1
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                drawHeaderBar()
                y = MARGIN
            }
        }

        fun formatMinutes(mins: Int): String {
            val h = mins / 60
            val m = mins % 60
            return if (isTr) {
                when {
                    h > 0 && m > 0 -> "${h}s ${m}dk"
                    h > 0 -> "${h}s"
                    else -> "${m}dk"
                }
            } else {
                when {
                    h > 0 && m > 0 -> "${h}h ${m}m"
                    h > 0 -> "${h}h"
                    else -> "${m}m"
                }
            }
        }

        drawHeaderBar()

        // Title & Metadata
        val reportHeading = if (isTr) {
            data.periodTitle ?: "Başlayalım — Çalışma İstatistikleri Raporu"
        } else {
            data.periodTitle ?: "Başlayalım — Study Statistics Report"
        }
        canvas.drawText(reportHeading, MARGIN, y + 16f, titlePaint)
        y += 26f

        val dateFmt = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.US)
        val studentLabel = data.userName.ifBlank { TranslationHelper.getTranslation("default_student", data.lang) }
        val profileLine = "$studentLabel • ${data.examTarget} (${TranslationHelper.localizeTrack(data.userTrack, data.lang)}) • ${dateFmt.format(Date())}"
        canvas.drawText(profileLine, MARGIN, y + 10f, subtitlePaint)
        y += 24f

        // KPI Summary Cards (2 rows x 3 columns) + Total Questions row
        val totalPomos = data.sessions.filter { it.sessionType == "POMODORO" }.sumOf { it.blocksCompleted }
        val kpis = listOf(
            (if (isTr) "Toplam Süre" else "Total Time") to formatMinutes(data.stats.totalAllTimeMinutes),
            (if (isTr) "Günlük Ortalama" else "Daily Average") to formatMinutes(data.stats.averageDailyMinutes),
            (if (isTr) "Toplam Soru" else "Total Questions") to "${data.stats.totalQuestionsSolved}",
            (if (isTr) "Çözülen Test" else "Tests Solved") to "${data.stats.totalTestsSolved}",
            (if (isTr) "Konu Tekrarı" else "Topics Reviewed") to "${data.stats.totalTopicsReviewed}",
            (if (isTr) "Deneme / Pomodoro" else "Mocks / Pomodoros") to "${data.stats.totalDenemesSolved} / $totalPomos"
        )
        val colGap = 10f
        val colW = (CONTENT_WIDTH - (colGap * 2)) / 3f
        val boxH = 44f
        for (rowIdx in 0..1) {
            ensureSpace(boxH + 10f)
            for (colIdx in 0..2) {
                val item = kpis[rowIdx * 3 + colIdx]
                val left = MARGIN + colIdx * (colW + colGap)
                val rect = RectF(left, y, left + colW, y + boxH)
                canvas.drawRoundRect(rect, 8f, 8f, cardPaint)
                canvas.drawRoundRect(rect, 8f, 8f, cardBorderPaint)
                canvas.drawText(item.first, left + 10f, y + 15f, mutedPaint)
                canvas.drawText(item.second, left + 10f, y + 33f, bodyBoldPaint)
            }
            y += boxH + 8f
        }
        y += 8f

        // Comparison & Progress Summary
        data.comparison?.let { cmp ->
            val linesToDraw = mutableListOf<String>()
            if (cmp.periodKey != "ALL") {
                val refLabel = TranslationHelper.getTranslation(cmp.primaryLabelKey, data.lang)
                val diffMin = cmp.currentMinutes - cmp.referenceMinutes
                val diffTest = cmp.currentTests - cmp.referenceTests
                val diffQ = cmp.currentQuestions - cmp.referenceQuestions
                val minSign = if (diffMin >= 0) "+$diffMin" else "$diffMin"
                val testSign = if (diffTest >= 0) "+$diffTest" else "$diffTest"
                val qSign = if (diffQ >= 0) "+$diffQ" else "$diffQ"
                linesToDraw += "$refLabel: ${formatMinutes(cmp.currentMinutes)} ($minSign dk) • ${cmp.currentTests} Test ($testSign) • ${cmp.currentQuestions} ${if (isTr) "Soru" else "Q"} ($qSign)"
            }
            if (cmp.periodKey == "TODAY" && (cmp.weeklyDailyAvgMinutes > 0 || cmp.weeklyDailyAvgTests > 0 || cmp.weeklyDailyAvgQuestions > 0)) {
                linesToDraw += "${TranslationHelper.getTranslation("stats_cmp_vs_week_avg", data.lang)}: ${formatMinutes(cmp.weeklyDailyAvgMinutes)} • ${cmp.weeklyDailyAvgTests} Test • ${cmp.weeklyDailyAvgQuestions} ${if (isTr) "Soru" else "Q"}"
            }
            if (cmp.bestDayMinutes > 0 && cmp.bestDayDateStr.isNotBlank()) {
                linesToDraw += "${TranslationHelper.getTranslation("stats_cmp_best_day", data.lang)}: ${formatMinutes(cmp.bestDayMinutes)} • ${cmp.bestDayTests} Test • ${cmp.bestDayQuestions} ${if (isTr) "Soru" else "Q"} (${cmp.bestDayDateStr})"
            }
            if (cmp.bestWeekMinutes > 0 && cmp.bestWeekLabel.isNotBlank()) {
                linesToDraw += "${TranslationHelper.getTranslation("stats_cmp_best_week", data.lang)}: ${formatMinutes(cmp.bestWeekMinutes)} • ${cmp.bestWeekTests} Test • ${cmp.bestWeekQuestions} ${if (isTr) "Soru" else "Q"} (${cmp.bestWeekLabel})"
            }
            if (linesToDraw.isNotEmpty()) {
                ensureSpace(26f + linesToDraw.size * 16f)
                canvas.drawText(
                    TranslationHelper.getTranslation("stats_cmp_title", data.lang),
                    MARGIN,
                    y + 12f,
                    sectionPaint
                )
                y += 20f
                linesToDraw.forEach { line ->
                    ensureSpace(16f)
                    canvas.drawText(trimToWidth(line, bodyPaint, CONTENT_WIDTH - 8f), MARGIN + 4f, y + 11f, bodyPaint)
                    y += 16f
                }
                y += 8f
            }
        }

        // Peak & Top Highlights (Best Day, Longest Subject, Most Tests Subject)
        val hasHighlights = data.stats.bestDayMinutes > 0 ||
            data.stats.topSubjectByTime != null ||
            data.stats.topSubjectByTests != null
        if (hasHighlights) {
            ensureSpace(74f)
            canvas.drawText(
                TranslationHelper.getTranslation("stats_highlights_title", data.lang),
                MARGIN,
                y + 12f,
                sectionPaint
            )
            y += 20f
            val bestDayVal = if (data.stats.bestDayMinutes > 0) {
                "${formatMinutes(data.stats.bestDayMinutes)} (${data.stats.bestDayDateStr})"
            } else {
                TranslationHelper.getTranslation("stats_record_none", data.lang)
            }
            val topTimeVal = data.stats.topSubjectByTime?.let {
                val locSubj = TranslationHelper.localizeSubject(it.subject, data.lang, data.userTrack)
                val mins = (it.totalSeconds / 60L).toInt().coerceAtLeast(1)
                "$locSubj • ${formatMinutes(mins)}"
            } ?: TranslationHelper.getTranslation("stats_record_none", data.lang)
            val topTestsVal = data.stats.topSubjectByTests?.let {
                val locSubj = TranslationHelper.localizeSubject(it.subject, data.lang, data.userTrack)
                val testsTxt = String.format(Locale.US, TranslationHelper.getTranslation("stats_tests_fmt", data.lang), it.totalTests)
                "$locSubj • $testsTxt"
            } ?: TranslationHelper.getTranslation("stats_record_none", data.lang)

            val highlightItems = listOf(
                TranslationHelper.getTranslation("stats_best_day", data.lang) to bestDayVal,
                TranslationHelper.getTranslation("stats_longest_subject", data.lang) to topTimeVal,
                TranslationHelper.getTranslation("stats_most_tests_subject", data.lang) to topTestsVal
            )
            highlightItems.forEach { (label, value) ->
                ensureSpace(16f)
                val lineText = "$label: $value"
                canvas.drawText(trimToWidth(lineText, bodyBoldPaint, CONTENT_WIDTH - 8f), MARGIN + 4f, y + 11f, bodyPaint)
                y += 16f
            }
            y += 8f
        }

        // Stage Breakdown
        if (data.stats.stageStats.isNotEmpty()) {
            ensureSpace(28f)
            canvas.drawText(
                if (isTr) "Oturum / Sınav Aşaması Dağılımı" else "Breakdown by Exam Stage",
                MARGIN,
                y + 12f,
                sectionPaint
            )
            y += 20f
            data.stats.stageStats.forEach { st ->
                ensureSpace(18f)
                val line = "${st.stage}: ${formatMinutes(st.totalMinutes)} • ${st.testsSolved} Test • ${st.topicsReviewed} " +
                    (if (isTr) "Konu" else "Topics") + " • ${st.denemesSolved} " + (if (isTr) "Deneme" else "Mocks")
                canvas.drawText(line, MARGIN + 6f, y + 11f, bodyPaint)
                y += 16f
            }
            y += 8f
        }

        // Subject Study Time Distribution
        if (data.stats.timeBySubjectAndStage.isNotEmpty()) {
            ensureSpace(30f)
            canvas.drawText(
                TranslationHelper.getTranslation("stats_subject_distribution", data.lang),
                MARGIN,
                y + 12f,
                sectionPaint
            )
            y += 20f
            val maxSecs = data.stats.timeBySubjectAndStage.maxOf { it.totalSeconds }.coerceAtLeast(1L).toFloat()
            data.stats.timeBySubjectAndStage.take(25).forEach { stat ->
                ensureSpace(24f)
                val mins = (stat.totalSeconds / 60L).toInt()
                val label = "[${stat.examStage}] ${TranslationHelper.localizeSubject(stat.subject, data.lang, data.userTrack)}"
                canvas.drawText(label, MARGIN, y + 10f, bodyBoldPaint)
                val valText = formatMinutes(mins)
                canvas.drawText(valText, PAGE_WIDTH - MARGIN - bodyPaint.measureText(valText), y + 10f, bodyPaint)
                val ratio = (stat.totalSeconds.toFloat() / maxSecs).coerceIn(0.03f, 1f)
                val barTop = y + 14f
                canvas.drawRoundRect(RectF(MARGIN, barTop, MARGIN + CONTENT_WIDTH, barTop + 5f), 2.5f, 2.5f, trackPaint)
                canvas.drawRoundRect(RectF(MARGIN, barTop, MARGIN + CONTENT_WIDTH * ratio, barTop + 5f), 2.5f, 2.5f, accentPaint)
                y += 24f
            }
            y += 8f
        }

        // Practice Tests by Subject
        if (data.stats.practiceBySubjectAndStage.isNotEmpty()) {
            ensureSpace(30f)
            canvas.drawText(
                TranslationHelper.getTranslation("stats_practice_by_subject", data.lang),
                MARGIN,
                y + 12f,
                sectionPaint
            )
            y += 20f
            data.stats.practiceBySubjectAndStage.take(25).forEach { st ->
                ensureSpace(16f)
                val stagePrefix = if (st.examStage.isNotBlank()) "[${st.examStage}] " else ""
                val subj = TranslationHelper.localizeSubject(st.subject, data.lang, data.userTrack)
                canvas.drawText("$stagePrefix$subj", MARGIN + 4f, y + 11f, bodyPaint)
                val testText = String.format(
                    Locale.US,
                    TranslationHelper.getTranslation("stats_tests_fmt", data.lang),
                    st.totalTests
                )
                canvas.drawText(testText, PAGE_WIDTH - MARGIN - bodyBoldPaint.measureText(testText), y + 11f, bodyBoldPaint)
                y += 16f
            }
            y += 8f
        }

        // Mock Exam (Deneme) Nets from Notes
        val denemeBullets = data.notes.sortedByDescending { it.dateStr }.flatMap { note ->
            note.getSubjectBullets()
                .filter { it.studyType == AgendaSubjectBullet.STUDY_TYPE_DENEME && it.totalQuestions > 0 }
                .map { note.dateStr to it }
        }
        if (denemeBullets.isNotEmpty()) {
            ensureSpace(30f)
            canvas.drawText(
                if (isTr) "Deneme Sınavı Sonuçları" else "Mock Exam Results",
                MARGIN,
                y + 12f,
                sectionPaint
            )
            y += 20f
            denemeBullets.take(30).forEach { (dateStr, b) ->
                ensureSpace(16f)
                val netStr = String.format(Locale.US, "%.2f", b.computeNet())
                val subj = TranslationHelper.localizeSubject(b.subject, data.lang, data.userTrack)
                val trialLabel = TranslationHelper.localizeTrialType(b.trialType, data.lang)
                val line = "$dateStr • [$trialLabel] $subj: ${b.correctCount}D ${b.wrongCount}Y / ${b.totalQuestions}S -> $netStr Net"
                canvas.drawText(line, MARGIN + 4f, y + 11f, bodyPaint)
                y += 16f
            }
            y += 8f
        }

        // Recent Agenda Notes & Books
        val notedDays = data.notes.sortedByDescending { it.dateStr }
            .filter { it.noteText.isNotBlank() || it.getSubjectBullets().isNotEmpty() }
            .take(25)
        if (notedDays.isNotEmpty()) {
            ensureSpace(30f)
            canvas.drawText(
                if (isTr) "Ajanda Kayıtları ve Notlar" else "Agenda Logs & Notes",
                MARGIN,
                y + 12f,
                sectionPaint
            )
            y += 20f
            notedDays.forEach { note ->
                ensureSpace(28f)
                val durTxt = if (note.studyDurationMinutes > 0) " (${formatMinutes(note.studyDurationMinutes)})" else ""
                canvas.drawText("${note.dateStr}$durTxt", MARGIN, y + 11f, bodyBoldPaint)
                y += 15f
                note.getSubjectBullets().take(6).forEach { b ->
                    ensureSpace(15f)
                    val bookPart = if (b.sourceBook.isNotBlank()) " [${b.sourceBook}]" else ""
                    val bulletTxt = "• ${TranslationHelper.localizeSubject(b.subject, data.lang, data.userTrack)}: ${b.topic}$bookPart"
                    canvas.drawText(trimToWidth(bulletTxt, bodyPaint, CONTENT_WIDTH - 12f), MARGIN + 10f, y + 10f, bodyPaint)
                    y += 14f
                }
                if (note.noteText.isNotBlank()) {
                    ensureSpace(15f)
                    val noteLine = trimToWidth(note.noteText.replace('\n', ' '), mutedPaint, CONTENT_WIDTH - 12f)
                    canvas.drawText(noteLine, MARGIN + 10f, y + 10f, mutedPaint)
                    y += 14f
                }
                y += 6f
            }
        }

        canvas.drawText(
            "Başlayalım • GNU GPLv3",
            MARGIN,
            PAGE_HEIGHT - 16f,
            mutedPaint
        )
        canvas.drawText(
            if (isTr) "Sayfa $pageNumber" else "Page $pageNumber",
            PAGE_WIDTH - MARGIN - 45f,
            PAGE_HEIGHT - 16f,
            mutedPaint
        )
        doc.finishPage(page)
        return doc
    }

    private fun trimToWidth(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 3 && paint.measureText(text.substring(0, end) + "...") > maxWidth) {
            end--
        }
        return text.substring(0, end.coerceAtLeast(1)) + "..."
    }

    fun writePdfReport(outputStream: OutputStream, data: StudyPdfReportData) {
        try {
            val doc = createPdfDocument(data)
            try {
                doc.writeTo(outputStream)
                outputStream.flush()
            } finally {
                doc.close()
            }
        } catch (_: Throwable) {
            outputStream.write(buildFallbackPdfBytes(data))
            outputStream.flush()
        }
    }

    private fun escapePdfAscii(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val mapped = when (ch) {
                'ç' -> 'c'
                'Ç' -> 'C'
                'ğ' -> 'g'
                'Ğ' -> 'G'
                'ı' -> 'i'
                'İ' -> 'I'
                'ö' -> 'o'
                'Ö' -> 'O'
                'ş' -> 's'
                'Ş' -> 'S'
                'ü' -> 'u'
                'Ü' -> 'U'
                '•' -> '-'
                '—', '–' -> '-'
                else -> if (ch.code in 32..126) ch else ' '
            }
            when (mapped) {
                '\\', '(', ')' -> {
                    sb.append('\\')
                    sb.append(mapped)
                }
                else -> sb.append(mapped)
            }
        }
        return sb.toString()
    }

    private fun buildFallbackPdfBytes(data: StudyPdfReportData): ByteArray {
        val isTr = data.lang.equals("TR", ignoreCase = true)
        val lines = mutableListOf<String>()
        lines += (data.periodTitle ?: if (isTr) "Baslayalim - Calisma Istatistikleri Raporu" else "Baslayalim - Study Statistics Report")
        val studentLabel = data.userName.ifBlank { TranslationHelper.getTranslation("default_student", data.lang) }
        lines += "$studentLabel | ${data.examTarget} (${TranslationHelper.localizeTrack(data.userTrack, data.lang)})"
        val totalPomos = data.sessions.filter { it.sessionType == "POMODORO" }.sumOf { it.blocksCompleted }
        lines += if (isTr) {
            "Toplam: ${data.stats.totalAllTimeMinutes} dk | Ort: ${data.stats.averageDailyMinutes} dk | Aktif Gun: ${data.stats.activeDaysCount}"
        } else {
            "Total: ${data.stats.totalAllTimeMinutes} min | Avg: ${data.stats.averageDailyMinutes} min | Active Days: ${data.stats.activeDaysCount}"
        }
        lines += if (isTr) {
            "Test: ${data.stats.totalTestsSolved} | Soru: ${data.stats.totalQuestionsSolved} | Konu: ${data.stats.totalTopicsReviewed} | Deneme: ${data.stats.totalDenemesSolved} | Pomodoro: $totalPomos"
        } else {
            "Tests: ${data.stats.totalTestsSolved} | Questions: ${data.stats.totalQuestionsSolved} | Topics: ${data.stats.totalTopicsReviewed} | Mocks: ${data.stats.totalDenemesSolved} | Pomodoros: $totalPomos"
        }
        data.comparison?.let { cmp ->
            if (cmp.bestDayMinutes > 0 && cmp.bestDayDateStr.isNotBlank()) {
                lines += "${TranslationHelper.getTranslation("stats_cmp_best_day", data.lang)}: ${cmp.bestDayMinutes}m (${cmp.bestDayDateStr})"
            }
            if (cmp.bestWeekMinutes > 0 && cmp.bestWeekLabel.isNotBlank()) {
                lines += "${TranslationHelper.getTranslation("stats_cmp_best_week", data.lang)}: ${cmp.bestWeekMinutes}m (${cmp.bestWeekLabel})"
            }
        }
        if (data.stats.bestDayMinutes > 0) {
            lines += "${TranslationHelper.getTranslation("stats_best_day", data.lang)}: ${data.stats.bestDayMinutes}m (${data.stats.bestDayDateStr})"
        }
        data.stats.topSubjectByTime?.let { topT ->
            lines += "${TranslationHelper.getTranslation("stats_longest_subject", data.lang)}: ${TranslationHelper.localizeSubject(topT.subject, data.lang, data.userTrack)} (${topT.totalSeconds / 60L}m)"
        }
        data.stats.topSubjectByTests?.let { topQ ->
            lines += "${TranslationHelper.getTranslation("stats_most_tests_subject", data.lang)}: ${TranslationHelper.localizeSubject(topQ.subject, data.lang, data.userTrack)} (${topQ.totalTests} test)"
        }
        data.stats.timeBySubjectAndStage.take(12).forEach { st ->
            lines += "[${st.examStage}] ${TranslationHelper.localizeSubject(st.subject, data.lang, data.userTrack)}: ${st.totalSeconds / 60L}m"
        }
        data.stats.practiceBySubjectAndStage.take(12).forEach { pr ->
            lines += "[${pr.examStage}] ${TranslationHelper.localizeSubject(pr.subject, data.lang, data.userTrack)}: ${pr.totalTests} test"
        }
        lines += "Baslayalim - GNU GPLv3"

        val streamContent = buildString {
            append("BT\n/F1 11 Tf\n36 790 Td\n16 TL\n")
            lines.take(40).forEachIndexed { idx, line ->
                if (idx > 0) append("T*\n")
                append("(").append(escapePdfAscii(line)).append(") Tj\n")
            }
            append("ET\n")
        }.toByteArray(Charsets.US_ASCII)

        val objects = listOf(
            "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
            "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
            "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>\nendobj\n",
            "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n",
            "5 0 obj\n<< /Length ${streamContent.size} >>\nstream\n${String(streamContent, Charsets.US_ASCII)}endstream\nendobj\n"
        )

        val out = java.io.ByteArrayOutputStream()
        fun writeAscii(s: String) = out.write(s.toByteArray(Charsets.US_ASCII))
        writeAscii("%PDF-1.4\n")
        val offsets = IntArray(objects.size + 1)
        objects.forEachIndexed { idx, obj ->
            offsets[idx + 1] = out.size()
            writeAscii(obj)
        }
        val xrefStart = out.size()
        writeAscii("xref\n0 ${objects.size + 1}\n")
        writeAscii("0000000000 65535 f \n")
        for (i in 1..objects.size) {
            writeAscii(String.format(Locale.US, "%010d 00000 n \n", offsets[i]))
        }
        writeAscii("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefStart\n%%EOF\n")
        return out.toByteArray()
    }

    fun createTempPdfFile(context: Context, data: StudyPdfReportData): File {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "baslayalim_rapor_$stamp.pdf")
        FileOutputStream(file).use { out ->
            writePdfReport(out, data)
        }
        return file
    }
}
