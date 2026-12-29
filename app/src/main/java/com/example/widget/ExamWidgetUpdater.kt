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

package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.widget.RemoteViews
import androidx.core.graphics.ColorUtils
import com.example.R
import com.example.data.database.AppDatabase
import com.example.data.model.DashboardStats
import com.example.data.model.StudyStatsCalculator
import com.example.data.preferences.UserPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class WidgetExamItem(
    val title: String,
    val daysRemaining: Long,
    val formattedDate: String
)

data class WidgetThemePalette(
    val isDark: Boolean,
    val isPitchBlack: Boolean,
    val accentColor: Int,
    val backgroundColor: Int,
    val borderColor: Int,
    val pillBackgroundColor: Int,
    val pillTextColor: Int,
    val rowBackgroundColor: Int,
    val onSurfaceColor: Int,
    val onSurfaceVariantColor: Int,
    val primaryColor: Int,
    val onPrimaryColor: Int
)

object ExamWidgetUpdater {

    fun resolveWidgetTheme(context: Context): WidgetThemePalette {
        val prefs = UserPreferences(context)
        val palette = prefs.appThemePalette
        val systemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val isDark = when (prefs.appThemeMode) {
            "DARK" -> true
            "LIGHT" -> false
            else -> systemDark
        }
        val onPrimaryColor = Color.WHITE

        return when (palette) {
            UserPreferences.PALETTE_SUBYE -> {
                val accent = if (isDark) 0xFFC8A48A.toInt() else 0xFF7D5A44.toInt()
                if (isDark) {
                    WidgetThemePalette(
                        isDark = true,
                        isPitchBlack = true,
                        accentColor = accent,
                        backgroundColor = Color.BLACK,
                        borderColor = ColorUtils.blendARGB(Color.BLACK, accent, 0.30f),
                        pillBackgroundColor = 0xFF38261B.toInt(),
                        pillTextColor = 0xFFF1E1CE.toInt(),
                        rowBackgroundColor = 0xFF14100D.toInt(),
                        onSurfaceColor = Color.WHITE,
                        onSurfaceVariantColor = 0xFFD2C4B4.toInt(),
                        primaryColor = accent,
                        onPrimaryColor = 0xFF2B1A0F.toInt()
                    )
                } else {
                    WidgetThemePalette(
                        isDark = false,
                        isPitchBlack = false,
                        accentColor = accent,
                        backgroundColor = 0xFFF4EFE6.toInt(),
                        borderColor = 0xFFD8CCB9.toInt(),
                        pillBackgroundColor = 0xFFE6D8C5.toInt(),
                        pillTextColor = 0xFF3A2518.toInt(),
                        rowBackgroundColor = 0xFFE9E0D2.toInt(),
                        onSurfaceColor = 0xFF2B211A.toInt(),
                        onSurfaceVariantColor = 0xFF635246.toInt(),
                        primaryColor = accent,
                        onPrimaryColor = 0xFFFFFBF5.toInt()
                    )
                }
            }
            UserPreferences.PALETTE_GOKCE -> {
                val accent = if (isDark) 0xFF6FB4EC.toInt() else 0xFF2E7BB8.toInt()
                if (isDark) {
                    WidgetThemePalette(
                        isDark = true,
                        isPitchBlack = true,
                        accentColor = accent,
                        backgroundColor = Color.BLACK,
                        borderColor = ColorUtils.blendARGB(Color.BLACK, accent, 0.30f),
                        pillBackgroundColor = 0xFF0E2F49.toInt(),
                        pillTextColor = 0xFFD3E8FA.toInt(),
                        rowBackgroundColor = 0xFF0B131A.toInt(),
                        onSurfaceColor = Color.WHITE,
                        onSurfaceVariantColor = 0xFFB8CCE0.toInt(),
                        primaryColor = accent,
                        onPrimaryColor = 0xFF072B47.toInt()
                    )
                } else {
                    WidgetThemePalette(
                        isDark = false,
                        isPitchBlack = false,
                        accentColor = accent,
                        backgroundColor = 0xFFEFF5FC.toInt(),
                        borderColor = 0xFFC7D8E6.toInt(),
                        pillBackgroundColor = 0xFFD3E8FA.toInt(),
                        pillTextColor = 0xFF0E3A5E.toInt(),
                        rowBackgroundColor = 0xFFE0EDF7.toInt(),
                        onSurfaceColor = 0xFF132331.toInt(),
                        onSurfaceVariantColor = 0xFF486073.toInt(),
                        primaryColor = accent,
                        onPrimaryColor = onPrimaryColor
                    )
                }
            }
            UserPreferences.PALETTE_AYDER -> {
                val accent = if (isDark) 0xFF6BC08E.toInt() else 0xFF3B7A57.toInt()
                if (isDark) {
                    WidgetThemePalette(
                        isDark = true,
                        isPitchBlack = true,
                        accentColor = accent,
                        backgroundColor = Color.BLACK,
                        borderColor = ColorUtils.blendARGB(Color.BLACK, accent, 0.30f),
                        pillBackgroundColor = 0xFF123422.toInt(),
                        pillTextColor = 0xFFCFE7D8.toInt(),
                        rowBackgroundColor = 0xFF0B140F.toInt(),
                        onSurfaceColor = Color.WHITE,
                        onSurfaceVariantColor = 0xFFB6CDC0.toInt(),
                        primaryColor = accent,
                        onPrimaryColor = 0xFF0A331C.toInt()
                    )
                } else {
                    WidgetThemePalette(
                        isDark = false,
                        isPitchBlack = false,
                        accentColor = accent,
                        backgroundColor = 0xFFEEF5F0.toInt(),
                        borderColor = 0xFFC4D6CA.toInt(),
                        pillBackgroundColor = 0xFFCFE7D8.toInt(),
                        pillTextColor = 0xFF133A25.toInt(),
                        rowBackgroundColor = 0xFFDDEAE1.toInt(),
                        onSurfaceColor = 0xFF16241C.toInt(),
                        onSurfaceVariantColor = 0xFF486052.toInt(),
                        primaryColor = accent,
                        onPrimaryColor = onPrimaryColor
                    )
                }
            }
            UserPreferences.PALETTE_BOZKIR -> {
                val accent = if (isDark) 0xFFF0A254.toInt() else 0xFFD97226.toInt()
                if (isDark) {
                    WidgetThemePalette(
                        isDark = true,
                        isPitchBlack = true,
                        accentColor = accent,
                        backgroundColor = Color.BLACK,
                        borderColor = ColorUtils.blendARGB(Color.BLACK, accent, 0.30f),
                        pillBackgroundColor = 0xFF42240B.toInt(),
                        pillTextColor = 0xFFF9E0BC.toInt(),
                        rowBackgroundColor = 0xFF150F09.toInt(),
                        onSurfaceColor = Color.WHITE,
                        onSurfaceVariantColor = 0xFFDCC7A7.toInt(),
                        primaryColor = accent,
                        onPrimaryColor = 0xFF422103.toInt()
                    )
                } else {
                    WidgetThemePalette(
                        isDark = false,
                        isPitchBlack = false,
                        accentColor = accent,
                        backgroundColor = 0xFFFFF6E6.toInt(),
                        borderColor = 0xFFE3CFAF.toInt(),
                        pillBackgroundColor = 0xFFEDD19E.toInt(),
                        pillTextColor = 0xFF4D2908.toInt(),
                        rowBackgroundColor = 0xFFF7E6C8.toInt(),
                        onSurfaceColor = 0xFF2C1D0E.toInt(),
                        onSurfaceVariantColor = 0xFF6A4D33.toInt(),
                        primaryColor = accent,
                        onPrimaryColor = onPrimaryColor
                    )
                }
            }
            else -> {
                val accentColor = 0xFFE82555.toInt()
                if (isDark) {
                    val bg = Color.BLACK
                    WidgetThemePalette(
                        isDark = true,
                        isPitchBlack = true,
                        accentColor = accentColor,
                        backgroundColor = bg,
                        borderColor = ColorUtils.blendARGB(bg, accentColor, 0.28f),
                        pillBackgroundColor = 0xFF3B0D20.toInt(),
                        pillTextColor = 0xFFFFD9E5.toInt(),
                        rowBackgroundColor = 0xFF140D11.toInt(),
                        onSurfaceColor = Color.WHITE,
                        onSurfaceVariantColor = 0xFFDFCBD4.toInt(),
                        primaryColor = accentColor,
                        onPrimaryColor = onPrimaryColor
                    )
                } else {
                    val bg = 0xFFFFF8FA.toInt()
                    WidgetThemePalette(
                        isDark = false,
                        isPitchBlack = false,
                        accentColor = accentColor,
                        backgroundColor = bg,
                        borderColor = 0xFFE5CED7.toInt(),
                        pillBackgroundColor = 0xFFFFDCE6.toInt(),
                        pillTextColor = 0xFF620020.toInt(),
                        rowBackgroundColor = 0xFFF9EBF0.toInt(),
                        onSurfaceColor = 0xFF1D1519.toInt(),
                        onSurfaceVariantColor = 0xFF5D434F.toInt(),
                        primaryColor = accentColor,
                        onPrimaryColor = onPrimaryColor
                    )
                }
            }
        }
    }

    fun applyBaseSurfaceTheme(views: RemoteViews, palette: WidgetThemePalette) {
        views.setImageViewResource(R.id.widget_bg_fill_layer, R.drawable.widget_shape_fill)
        views.setInt(R.id.widget_bg_fill_layer, "setColorFilter", palette.backgroundColor)
        views.setImageViewResource(R.id.widget_bg_border_layer, R.drawable.widget_shape_border)
        views.setInt(R.id.widget_bg_border_layer, "setColorFilter", palette.borderColor)
        views.setInt(R.id.widget_bg_border_layer, "setImageAlpha", 255)
    }

    fun formatCountdownText(
        examTitleOrKey: String,
        daysRemaining: Long,
        isTr: Boolean,
        isParent: Boolean = false
    ): String {
        val isMsu = examTitleOrKey.contains("MSÜ", ignoreCase = true) ||
            examTitleOrKey.contains("MSU", ignoreCase = true)
        return if (isMsu && !isParent) {
            if (isTr) "Şafak $daysRemaining" else "$daysRemaining days left"
        } else {
            if (isTr) "$daysRemaining gün kaldı" else "$daysRemaining days left"
        }
    }

    fun formatMinutesCompact(totalMinutes: Int, isTr: Boolean): String {
        val hrS = if (isTr) "sa" else "h"
        val minS = if (isTr) "dk" else "min"
        if (totalMinutes <= 0) return "0 $minS"
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return when {
            h > 0 && m > 0 -> "$h $hrS $m $minS"
            h > 0 -> "$h $hrS"
            else -> "$m $minS"
        }
    }

    private fun loadParentSnapshotIfActive(prefs: UserPreferences): com.example.data.model.ParentStudentSnapshot? {
        if (prefs.userRole != UserPreferences.ROLE_PARENT) return null
        val raw = prefs.parentSyncedPayloadJson
        if (raw.isBlank()) return null
        return com.example.util.BackupHelper.parseParentStudentSnapshot(raw)
    }

    fun loadExamItems(context: Context): List<WidgetExamItem> {
        val prefs = UserPreferences(context)
        val isTr = UserPreferences.resolveSystemLanguage() == "TR"
        val now = System.currentTimeMillis()
        val dateFmt = SimpleDateFormat("dd.MM.yyyy", Locale.US)
        val parentSnap = loadParentSnapshotIfActive(prefs)

        fun buildItem(title: String, targetMs: Long): WidgetExamItem {
            val diff = (targetMs - now).coerceAtLeast(0L)
            val days = diff / (24L * 3600L * 1000L)
            return WidgetExamItem(
                title = title,
                daysRemaining = days,
                formattedDate = dateFmt.format(Date(targetMs))
            )
        }

        val target = parentSnap?.examTarget ?: prefs.examTarget
        val track = parentSnap?.userTrack ?: prefs.userTrack
        val tytDate = parentSnap?.customTytExamDate?.takeIf { it > 0L } ?: prefs.customTytExamDate
        val aytDate = parentSnap?.customAytExamDate?.takeIf { it > 0L } ?: prefs.customAytExamDate
        val lgsDate = parentSnap?.customLgsExamDate?.takeIf { it > 0L } ?: prefs.customLgsExamDate
        val kpssDate = parentSnap?.customKpssExamDate?.takeIf { it > 0L } ?: prefs.customKpssExamDate
        val msuDate = parentSnap?.customMsuExamDate?.takeIf { it > 0L } ?: prefs.customMsuExamDate

        val items = mutableListOf<WidgetExamItem>()
        when (target) {
            "LGS" -> {
                items.add(buildItem(if (isTr) "LGS 2027" else "LGS 2027 Exam", lgsDate))
            }
            "KPSS" -> {
                items.add(buildItem(if (isTr) "KPSS Lisans 2027" else "KPSS 2027 Exam", kpssDate))
            }
            else -> {
                items.add(buildItem("TYT 2027", tytDate))
                items.add(buildItem("AYT 2027", aytDate))
                if (track.trim().equals("Dil", ignoreCase = true)) {
                    items.add(buildItem("YDT 2027", aytDate))
                }
                items.add(buildItem("MSÜ 2027", msuDate))
            }
        }

        if (parentSnap != null) {
            parentSnap.customTimers.forEach { timer ->
                items.add(buildItem(timer.title, timer.targetTimestamp))
            }
        } else {
            try {
                val db = AppDatabase.getDatabase(context)
                val timers = kotlinx.coroutines.runBlocking {
                    db.customTimerDao().getAllTimersOnce()
                }
                timers.forEach { timer ->
                    items.add(buildItem(timer.title, timer.targetTimestamp))
                }
            } catch (_: Throwable) {
            }
        }

        return items
    }

    fun loadStudyStats(context: Context): DashboardStats {
        return try {
            val prefs = UserPreferences(context)
            val parentSnap = loadParentSnapshotIfActive(prefs)
            if (parentSnap != null) {
                return StudyStatsCalculator.compute(
                    sessions = parentSnap.sessions,
                    notes = parentSnap.dailyNotes,
                    firstUsageTimestampMillis = parentSnap.firstUsageTimestamp.takeIf { it > 0L }
                )
            }
            val db = AppDatabase.getDatabase(context)
            kotlinx.coroutines.runBlocking {
                val sessions = db.studySessionDao().getAllSessionsOnce()
                val notes = db.dailyNoteDao().getAllNotesOnce()
                StudyStatsCalculator.compute(
                    sessions = sessions,
                    notes = notes,
                    firstUsageTimestampMillis = prefs.firstUsageTimestamp
                )
            }
        } catch (_: Throwable) {
            DashboardStats()
        }
    }

    fun loadWeeklyStudyStats(context: Context): DashboardStats {
        return try {
            val prefs = UserPreferences(context)
            val parentSnap = loadParentSnapshotIfActive(prefs)
            if (parentSnap != null) {
                return StudyStatsCalculator.computeWeekly(
                    sessions = parentSnap.sessions,
                    notes = parentSnap.dailyNotes,
                    firstUsageTimestampMillis = parentSnap.firstUsageTimestamp.takeIf { it > 0L }
                )
            }
            val db = AppDatabase.getDatabase(context)
            kotlinx.coroutines.runBlocking {
                val sessions = db.studySessionDao().getAllSessionsOnce()
                val notes = db.dailyNoteDao().getAllNotesOnce()
                StudyStatsCalculator.computeWeekly(
                    sessions = sessions,
                    notes = notes,
                    firstUsageTimestampMillis = prefs.firstUsageTimestamp
                )
            }
        } catch (_: Throwable) {
            DashboardStats()
        }
    }

    fun updateStopwatchWidgets(context: Context) {
        try {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val swIds = manager.getAppWidgetIds(
                ComponentName(appContext, StopwatchWidgetProvider::class.java)
            )
            if (swIds.isNotEmpty()) {
                val intent = Intent(appContext, StopwatchWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, swIds)
                }
                appContext.sendBroadcast(intent)
            }
        } catch (_: Throwable) {
        }
    }

    fun updateAllWidgets(context: Context) {
        try {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)

            val singleIds = manager.getAppWidgetIds(
                ComponentName(appContext, ExamCountdownWidgetProvider::class.java)
            )
            if (singleIds.isNotEmpty()) {
                val intent = Intent(appContext, ExamCountdownWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, singleIds)
                }
                appContext.sendBroadcast(intent)
            }

            val allIds = manager.getAppWidgetIds(
                ComponentName(appContext, AllExamsWidgetProvider::class.java)
            )
            if (allIds.isNotEmpty()) {
                val intent = Intent(appContext, AllExamsWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, allIds)
                }
                appContext.sendBroadcast(intent)
            }

            val statsIds = manager.getAppWidgetIds(
                ComponentName(appContext, StudyStatsWidgetProvider::class.java)
            )
            if (statsIds.isNotEmpty()) {
                val intent = Intent(appContext, StudyStatsWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, statsIds)
                }
                appContext.sendBroadcast(intent)
            }

            updateStopwatchWidgets(appContext)
        } catch (_: Throwable) {
        }
    }
}
