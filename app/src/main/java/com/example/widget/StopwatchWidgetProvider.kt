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

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.database.AppDatabase
import com.example.data.model.StudySession
import com.example.data.preferences.UserPreferences
import com.example.data.repository.StudyRepository
import com.example.util.ActiveTimerManager
import com.example.util.AppActionLogger
import com.example.util.NotificationHelper
import com.example.util.TranslationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class StopwatchWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_SW_START = "com.example.widget.ACTION_SW_START"
        const val ACTION_SW_PAUSE = "com.example.widget.ACTION_SW_PAUSE"
        const val ACTION_SW_RESET = "com.example.widget.ACTION_SW_RESET"
        const val ACTION_SW_SAVE = "com.example.widget.ACTION_SW_SAVE"
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        updateWidgets(context, appWidgetManager, intArrayOf(appWidgetId))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_SW_START -> {
                val snap = ActiveTimerManager.ensureInitialized(context)
                val sw = snap.stopwatch
                val needsSubjectPicker = sw.subject.isBlank() &&
                    !sw.examStage.equals("KARISIK", ignoreCase = true) &&
                    sw.currentElapsedMillis() == 0L
                if (needsSubjectPicker) {
                    val pickerIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(NotificationHelper.EXTRA_OPEN_STOPWATCH, true)
                        putExtra(NotificationHelper.EXTRA_OPEN_STOPWATCH_PICK_SUBJECT, true)
                    }
                    context.startActivity(pickerIntent)
                    AppActionLogger.logAction(context, "WIDGET", "sw_open_subject_picker")
                } else {
                    ActiveTimerManager.startStopwatch(context, sw.subject)
                    AppActionLogger.logAction(context, "WIDGET", "sw_start")
                }
                refreshAllInstances(context)
            }
            ACTION_SW_PAUSE -> {
                ActiveTimerManager.pauseStopwatch(context)
                AppActionLogger.logAction(context, "WIDGET", "sw_pause")
                refreshAllInstances(context)
            }
            ACTION_SW_RESET -> {
                ActiveTimerManager.resetStopwatch(context)
                AppActionLogger.logAction(context, "WIDGET", "sw_reset")
                refreshAllInstances(context)
            }
            ACTION_SW_SAVE -> {
                val pendingResult: PendingResult? = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        saveCurrentStopwatchSession(context)
                    } finally {
                        pendingResult?.finish()
                    }
                }
            }
        }
    }

    private fun refreshAllInstances(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, StopwatchWidgetProvider::class.java))
        if (ids.isNotEmpty()) {
            updateWidgets(context, manager, ids)
        }
    }

    internal suspend fun saveCurrentStopwatchSession(context: Context) {
        val snap = ActiveTimerManager.ensureInitialized(context)
        val sw = snap.stopwatch
        val durationSec = sw.currentElapsedMillis() / 1000L
        if (durationSec > 0L) {
            val db = AppDatabase.getDatabase(context)
            val prefs = UserPreferences(context)
            val stage = if (prefs.examTarget == "YKS") {
                val raw = sw.examStage.ifBlank { "KARISIK" }
                if (raw.equals("KARISIK", ignoreCase = true)) "KARISIK" else raw
            } else ""
            val session = StudySession(
                subject = sw.subject.ifBlank { "Karışık" },
                durationSeconds = durationSec,
                sessionType = "KRONOMETRE",
                blocksCompleted = 1,
                emergencyCount = 0,
                examStage = stage
            )
            db.studySessionDao().insertSession(session)
            StudyRepository.appendSessionToAgenda(db.studySessionDao(), db.dailyNoteDao(), session)
        }
        ActiveTimerManager.resetStopwatch(context)
        ExamWidgetUpdater.updateAllWidgets(context)
        refreshAllInstances(context)
        AppActionLogger.logAction(context, "WIDGET", "sw_save dur=${durationSec}s")
    }

    internal fun updateWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val snap = ActiveTimerManager.ensureInitialized(context)
        val sw = snap.stopwatch
        val now = System.currentTimeMillis()
        val elapsedMs = sw.currentElapsedMillis(now)
        val isPausedWithTime = !sw.isRunning && elapsedMs > 0L

        val palette = ExamWidgetUpdater.resolveWidgetTheme(context)
        val lang = UserPreferences.resolveSystemLanguage()
        val isTr = lang == "TR"
        val prefs = UserPreferences(context)

        val localizedSubject = TranslationHelper.localizeSubject(sw.subject, lang)
        val subjectBadge = when {
            sw.examStage == "KARISIK" -> if (isTr) "Karma" else "Mixed"
            prefs.examTarget == "YKS" && sw.examStage.isNotBlank() && sw.subject.isNotBlank() ->
                "${sw.examStage} • $localizedSubject"
            prefs.examTarget == "YKS" && sw.examStage.isNotBlank() -> sw.examStage
            sw.subject.isNotBlank() -> localizedSubject
            else -> TranslationHelper.getTranslation("widget_no_subject", lang)
        }

        val titleText = if (isTr) "Kronometre" else "Stopwatch"
        val statusText = when {
            sw.isRunning -> if (isTr) "Çalışıyor" else "Running"
            isPausedWithTime -> if (isTr) "Duraklatıldı" else "Paused"
            else -> if (isTr) "Hazır" else "Ready"
        }
        val startOrResumeLabel = when {
            isPausedWithTime -> if (isTr) "Devam Et" else "Resume"
            else -> if (isTr) "Başlat" else "Start"
        }
        val pauseLabel = if (isTr) "Duraklat" else "Pause"
        val saveLabel = if (isTr) "Kaydet" else "Save"

        val baseTime = SystemClock.elapsedRealtime() - elapsedMs
        val staticTimeText = formatStaticElapsed(elapsedMs)

        appWidgetIds.forEach { widgetId ->
            val options = appWidgetManager.getAppWidgetOptions(widgetId)
            val maxHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 120)
            val maxWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 220)
            val isCompactHeight = maxHeight in 1..92
            val isCompactWidth = maxWidth in 1..175

            val views = RemoteViews(context.packageName, R.layout.widget_stopwatch)
            ExamWidgetUpdater.applyBaseSurfaceTheme(views, palette)

            // Header & Subject pill theme
            views.setInt(R.id.widget_sw_icon, "setColorFilter", palette.primaryColor)
            views.setViewVisibility(R.id.widget_sw_icon, if (isCompactWidth) View.GONE else View.VISIBLE)
            views.setTextViewText(R.id.widget_sw_title, titleText)
            views.setTextColor(R.id.widget_sw_title, palette.onSurfaceColor)

            views.setInt(R.id.widget_sw_subject_bg, "setColorFilter", palette.pillBackgroundColor)
            views.setTextViewText(R.id.widget_sw_subject_badge, subjectBadge)
            views.setTextColor(R.id.widget_sw_subject_badge, palette.pillTextColor)
            views.setViewVisibility(R.id.widget_sw_subject_pill, if (maxWidth in 1..140) View.GONE else View.VISIBLE)

            // Live synchronized Chronometer only when actively running; static TextView otherwise
            if (sw.isRunning) {
                views.setViewVisibility(R.id.widget_sw_chronometer, View.VISIBLE)
                views.setChronometer(R.id.widget_sw_chronometer, baseTime, null, true)
                views.setTextColor(R.id.widget_sw_chronometer, palette.onSurfaceColor)
                views.setViewVisibility(R.id.widget_sw_static_time, View.GONE)
            } else {
                views.setChronometer(R.id.widget_sw_chronometer, SystemClock.elapsedRealtime(), null, false)
                views.setViewVisibility(R.id.widget_sw_chronometer, View.GONE)
                views.setViewVisibility(R.id.widget_sw_static_time, View.VISIBLE)
                views.setTextViewText(R.id.widget_sw_static_time, staticTimeText)
                views.setTextColor(R.id.widget_sw_static_time, palette.onSurfaceColor)
            }

            views.setTextViewText(R.id.widget_sw_status_text, statusText)
            views.setTextColor(
                R.id.widget_sw_status_text,
                if (sw.isRunning || isPausedWithTime) palette.primaryColor else palette.onSurfaceVariantColor
            )
            views.setViewVisibility(
                R.id.widget_sw_status_text,
                if (isCompactHeight || isCompactWidth) View.GONE else View.VISIBLE
            )

            // Action button colors
            views.setInt(R.id.widget_sw_btn_start_bg, "setColorFilter", palette.primaryColor)
            views.setInt(R.id.widget_sw_btn_start_icon, "setColorFilter", palette.onPrimaryColor)
            views.setTextViewText(R.id.widget_sw_btn_start_label, startOrResumeLabel)
            views.setTextColor(R.id.widget_sw_btn_start_label, palette.onPrimaryColor)

            views.setInt(R.id.widget_sw_btn_pause_bg, "setColorFilter", palette.primaryColor)
            views.setInt(R.id.widget_sw_btn_pause_icon, "setColorFilter", palette.onPrimaryColor)
            views.setTextViewText(R.id.widget_sw_btn_pause_label, pauseLabel)
            views.setTextColor(R.id.widget_sw_btn_pause_label, palette.onPrimaryColor)

            views.setInt(R.id.widget_sw_btn_save_bg, "setColorFilter", palette.pillBackgroundColor)
            views.setInt(R.id.widget_sw_btn_save_icon, "setColorFilter", palette.pillTextColor)
            views.setTextViewText(R.id.widget_sw_btn_save_label, saveLabel)
            views.setTextColor(R.id.widget_sw_btn_save_label, palette.pillTextColor)

            views.setInt(R.id.widget_sw_btn_reset_bg, "setColorFilter", palette.rowBackgroundColor)
            views.setInt(R.id.widget_sw_btn_reset_icon, "setColorFilter", palette.onSurfaceVariantColor)

            // Control visibility per state
            views.setViewVisibility(R.id.widget_sw_btn_start, if (sw.isRunning) View.GONE else View.VISIBLE)
            views.setViewVisibility(R.id.widget_sw_btn_pause, if (sw.isRunning) View.VISIBLE else View.GONE)
            views.setViewVisibility(
                R.id.widget_sw_btn_save,
                if (sw.isRunning || isPausedWithTime) View.VISIBLE else View.GONE
            )
            views.setViewVisibility(
                R.id.widget_sw_btn_reset,
                if (isPausedWithTime) View.VISIBLE else View.GONE
            )

            // Open Stopwatch screen when tapping header or clock area
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(NotificationHelper.EXTRA_OPEN_STOPWATCH, true)
            }
            val openPi = PendingIntent.getActivity(
                context,
                9000 + widgetId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_sw_header_area, openPi)
            views.setOnClickPendingIntent(R.id.widget_sw_clock_area, openPi)

            // Save button opens app to Stopwatch save stage/subject dialog
            val saveAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(NotificationHelper.EXTRA_OPEN_STOPWATCH, true)
                putExtra(NotificationHelper.EXTRA_OPEN_STOPWATCH_SAVE_DIALOG, true)
            }
            val savePi = PendingIntent.getActivity(
                context,
                9350 + widgetId,
                saveAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Action broadcasts
            views.setOnClickPendingIntent(
                R.id.widget_sw_btn_start,
                buildBroadcastPi(context, ACTION_SW_START, 9100 + widgetId)
            )
            views.setOnClickPendingIntent(
                R.id.widget_sw_btn_pause,
                buildBroadcastPi(context, ACTION_SW_PAUSE, 9200 + widgetId)
            )
            views.setOnClickPendingIntent(R.id.widget_sw_btn_save, savePi)
            views.setOnClickPendingIntent(
                R.id.widget_sw_btn_reset,
                buildBroadcastPi(context, ACTION_SW_RESET, 9400 + widgetId)
            )

            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    private fun formatStaticElapsed(elapsedMs: Long): String {
        val totalSec = (elapsedMs / 1000L).coerceAtLeast(0L)
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0L) {
            String.format(java.util.Locale.US, "%02d:%02d:%02d", h, m, s)
        } else {
            String.format(java.util.Locale.US, "%02d:%02d", m, s)
        }
    }

    private fun buildBroadcastPi(context: Context, actionName: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, StopwatchWidgetProvider::class.java).apply {
            action = actionName
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
