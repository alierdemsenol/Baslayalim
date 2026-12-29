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

package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.preferences.UserPreferences
import com.example.util.AppActionLogger
import com.example.util.MotivationalQuotes
import com.example.util.NotificationHelper

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val lang = UserPreferences.resolveSystemLanguage()
        val isTr = lang == "TR"
        val prefs = UserPreferences(context)

        when (action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                NotificationHelper.scheduleDailyReminders(context)
                NotificationHelper.rescheduleAllTodoReminders(context)
            }
            NotificationHelper.ACTION_DAILY_MOTIVATION -> {
                if (prefs.isMotivationNotificationEnabled && prefs.userRole != UserPreferences.ROLE_PARENT) {
                    val quote = MotivationalQuotes.getQuoteForUsageDay(prefs.usageDaysCount, lang)
                    val title = if (isTr) "Günün Motivasyonu" else "Daily Motivation"
                    val body = "\"${quote.text}\" — ${quote.author}"
                    NotificationHelper.showDailyReminderNotification(
                        context = context,
                        notificationId = NotificationHelper.MOTIVATION_NOTIFICATION_ID,
                        title = title,
                        content = body,
                        openAgenda = false
                    )
                    AppActionLogger.logAction(context, "NOTIF", "daily_motivation")
                }
                NotificationHelper.scheduleDailyReminders(context)
            }
            NotificationHelper.ACTION_DAILY_AGENDA_REMINDER -> {
                val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val savedTodayViaButton = prefs.lastManualAgendaSaveDateStr == todayStr
                if (prefs.isAgendaReminderEnabled && !savedTodayViaButton) {
                    val title = if (isTr) "Bugünkü Çalışmalarını Ajandaya İşle" else "Log Today's Study to Your Agenda"
                    val body = if (isTr) {
                        "Günü kapatmadan çözdüğün testleri, tekrarları ve çalışma süreni Ajandam'a kaydetmeyi unutma!"
                    } else {
                        "Before ending the day, remember to log your solved tests, topics, and study duration in My Agenda!"
                    }
                    NotificationHelper.showDailyReminderNotification(
                        context = context,
                        notificationId = NotificationHelper.AGENDA_REMINDER_NOTIFICATION_ID,
                        title = title,
                        content = body,
                        openAgenda = true
                    )
                    AppActionLogger.logAction(context, "NOTIF", "daily_agenda_reminder")
                }
                NotificationHelper.scheduleDailyReminders(context)
            }
            NotificationHelper.ACTION_TODO_REMINDER -> {
                val taskId = intent.getStringExtra(NotificationHelper.EXTRA_TODO_ID).orEmpty()
                if (taskId.isNotBlank()) {
                    val tasks = com.example.data.model.TodoTaskHelper.decodeList(prefs.todoTasksJson)
                    val task = tasks.firstOrNull { it.id == taskId }
                    if (task != null && !task.isDone && task.hasReminder) {
                        NotificationHelper.showTodoReminderNotification(
                            context = context,
                            taskId = task.id,
                            taskTitle = task.title
                        )
                        AppActionLogger.logAction(context, "NOTIF", "todo_reminder")
                    }
                }
            }
        }
    }
}
