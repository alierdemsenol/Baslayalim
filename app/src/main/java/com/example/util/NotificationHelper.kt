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

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.service.TimerActionReceiver
import java.util.Locale

object NotificationHelper {

    const val CHANNEL_ID = "baslayabilirsin_timer_channel"
    const val DAILY_CHANNEL_ID = "baslayalim_daily_reminders"
    const val NOTIFICATION_ID = 1001
    const val MOTIVATION_NOTIFICATION_ID = 1002
    const val AGENDA_REMINDER_NOTIFICATION_ID = 1003

    const val ACTION_TIMER_PAUSE = "com.example.ACTION_TIMER_PAUSE"
    const val ACTION_TIMER_RESUME = "com.example.ACTION_TIMER_RESUME"
    const val ACTION_TIMER_DISMISS = "com.example.ACTION_TIMER_DISMISS"
    const val ACTION_DAILY_MOTIVATION = "com.example.ACTION_DAILY_MOTIVATION"
    const val ACTION_DAILY_AGENDA_REMINDER = "com.example.ACTION_DAILY_AGENDA_REMINDER"
    const val ACTION_TODO_REMINDER = "com.example.ACTION_TODO_REMINDER"
    const val EXTRA_TIMER_MODE = "extra_timer_mode"
    const val EXTRA_OPEN_AGENDA = "extra_open_agenda"
    const val EXTRA_OPEN_TODO = "extra_open_todo"
    const val EXTRA_TODO_ID = "extra_todo_id"
    const val EXTRA_TODO_TITLE = "extra_todo_title"
    const val EXTRA_OPEN_STOPWATCH = "extra_open_stopwatch"
    const val EXTRA_OPEN_STOPWATCH_SAVE_DIALOG = "extra_open_stopwatch_save_dialog"
    const val EXTRA_OPEN_STOPWATCH_PICK_SUBJECT = "extra_open_stopwatch_pick_subject"

    fun createNotificationChannel(context: Context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val isTr = Locale.getDefault().language.equals("tr", ignoreCase = true)
                val channelName = if (isTr) "Başlayalım Sayaç Bildirimi" else "Başlayalım Timer Notification"
                val channelDesc = if (isTr) {
                    "Aktif Pomodoro, Sayaç ve Kronometre sürelerini duraklatma kontrolü ile gösterir."
                } else {
                    "Shows active Pomodoro, Timer, and Stopwatch progress with pause controls."
                }
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    channelName,
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = channelDesc
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                    setSound(null, null)
                    enableVibration(false)
                }
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                manager?.createNotificationChannel(channel)
            }
        } catch (t: Throwable) {
            Log.e("NotificationHelper", "Error creating channel: ${t.message}")
        }
    }

    fun buildTimerNotification(
        context: Context,
        title: String,
        content: String,
        mode: String = "NONE",
        isRunning: Boolean = false,
        isPaused: Boolean = false
    ): Notification {
        createNotificationChannel(context)
        val cleanTitle = removeEmojis(title)
        val cleanContent = removeEmojis(content)
        val isTr = Locale.getDefault().language.equals("tr", ignoreCase = true)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(cleanTitle)
            .setContentText(cleanContent)
            .setContentIntent(contentPendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(isRunning)
            .setAutoCancel(!isRunning && !isPaused)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)

        if (isRunning && mode != "NONE") {
            val pauseIntent = Intent(context, TimerActionReceiver::class.java).apply {
                action = ACTION_TIMER_PAUSE
                putExtra(EXTRA_TIMER_MODE, mode)
            }
            val pausePi = PendingIntent.getBroadcast(
                context,
                201,
                pauseIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                R.drawable.ic_notification,
                if (isTr) "Duraklat" else "Pause",
                pausePi
            )
        } else if (isPaused && mode != "NONE") {
            val resumeIntent = Intent(context, TimerActionReceiver::class.java).apply {
                action = ACTION_TIMER_RESUME
                putExtra(EXTRA_TIMER_MODE, mode)
            }
            val resumePi = PendingIntent.getBroadcast(
                context,
                202,
                resumeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                R.drawable.ic_notification,
                if (isTr) "Devam" else "Resume",
                resumePi
            )

            val dismissIntent = Intent(context, TimerActionReceiver::class.java).apply {
                action = ACTION_TIMER_DISMISS
                putExtra(EXTRA_TIMER_MODE, mode)
            }
            val dismissPi = PendingIntent.getBroadcast(
                context,
                203,
                dismissIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                R.drawable.ic_notification,
                if (isTr) "Kapat" else "Dismiss",
                dismissPi
            )
        }

        return builder.build()
    }

    fun showTimerNotification(
        context: Context,
        title: String,
        content: String,
        mode: String = "NONE",
        isRunning: Boolean = false,
        isPaused: Boolean = false
    ) {
        try {
            val notification = buildTimerNotification(context, title, content, mode, isRunning, isPaused)
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.notify(NOTIFICATION_ID, notification)
        } catch (t: Throwable) {
            Log.e("NotificationHelper", "Error showing timer notification: ${t.message}")
        }
    }

    fun triggerVibrationWarning(context: Context) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? android.os.VibratorManager
                vibratorManager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
            }
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(
                        android.os.VibrationEffect.createWaveform(
                            longArrayOf(0, 400, 200, 400),
                            -1
                        )
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0, 400, 200, 400), -1)
                }
            }
        } catch (t: Throwable) {
            Log.e("NotificationHelper", "Error vibrating: ${t.message}")
        }
    }

    private fun removeEmojis(str: String): String {
        return str.replace(Regex("[\\p{So}\\p{Cn}\\u200D]"), "").trim()
    }

    fun cancelTimerNotification(context: Context) {
        try {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.cancel(NOTIFICATION_ID)
        } catch (t: Throwable) {
            Log.e("NotificationHelper", "Error canceling notification: ${t.message}")
        }
    }

    fun createDailyReminderChannel(context: Context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val isTr = Locale.getDefault().language.equals("tr", ignoreCase = true)
                val name = if (isTr) "Günlük Motivasyon ve Ajanda Hatırlatıcısı" else "Daily Motivation & Agenda Reminders"
                val desc = if (isTr) {
                    "Belirlenen saatlerde günlük motivasyon sözü ve ajanda hatırlatması gönderir."
                } else {
                    "Sends daily motivational quotes and agenda reminders at your chosen times."
                }
                val channel = NotificationChannel(
                    DAILY_CHANNEL_ID,
                    name,
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = desc
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                }
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                manager?.createNotificationChannel(channel)
            }
        } catch (t: Throwable) {
            Log.e("NotificationHelper", "Error creating daily channel: ${t.message}")
        }
    }

    fun showDailyReminderNotification(
        context: Context,
        notificationId: Int,
        title: String,
        content: String,
        openAgenda: Boolean
    ) {
        try {
            createDailyReminderChannel(context)
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (openAgenda) {
                    putExtra(EXTRA_OPEN_AGENDA, true)
                }
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val builder = NotificationCompat.Builder(context, DAILY_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(removeEmojis(title))
                .setContentText(removeEmojis(content))
                .setStyle(NotificationCompat.BigTextStyle().bigText(removeEmojis(content)))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.notify(notificationId, builder.build())
        } catch (t: Throwable) {
            Log.e("NotificationHelper", "Error showing daily reminder: ${t.message}")
        }
    }

    fun computeNextDailyTriggerMillis(
        hourOfDay: Int,
        minute: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val cal = java.util.Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(java.util.Calendar.HOUR_OF_DAY, hourOfDay)
            set(java.util.Calendar.MINUTE, minute)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
            if (timeInMillis <= nowMillis) {
                add(java.util.Calendar.DAY_OF_YEAR, 1)
            }
        }
        return cal.timeInMillis
    }

    fun scheduleDailyReminders(context: Context) {
        try {
            val appCtx = context.applicationContext
            createDailyReminderChannel(appCtx)
            val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager ?: return
            val prefs = com.example.data.preferences.UserPreferences(appCtx)
            val now = System.currentTimeMillis()

            // 1. Daily Motivation Quote
            val morningIntent = Intent(appCtx, com.example.service.DailyReminderReceiver::class.java).apply {
                action = ACTION_DAILY_MOTIVATION
            }
            val morningPi = PendingIntent.getBroadcast(
                appCtx,
                3001,
                morningIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val allowMotivation = prefs.isMotivationNotificationEnabled &&
                prefs.userRole != com.example.data.preferences.UserPreferences.ROLE_PARENT
            if (allowMotivation) {
                val morningTrigger = computeNextDailyTriggerMillis(
                    prefs.motivationNotifHour,
                    prefs.motivationNotifMinute,
                    now
                )
                scheduleAllowWhileIdle(alarmManager, morningTrigger, morningPi)
            } else {
                alarmManager.cancel(morningPi)
            }

            // 2. Evening Agenda Reminder
            val eveningIntent = Intent(appCtx, com.example.service.DailyReminderReceiver::class.java).apply {
                action = ACTION_DAILY_AGENDA_REMINDER
            }
            val eveningPi = PendingIntent.getBroadcast(
                appCtx,
                3002,
                eveningIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (prefs.isAgendaReminderEnabled) {
                val eveningTrigger = computeNextDailyTriggerMillis(
                    prefs.agendaNotifHour,
                    prefs.agendaNotifMinute,
                    now
                )
                scheduleAllowWhileIdle(alarmManager, eveningTrigger, eveningPi)
            } else {
                alarmManager.cancel(eveningPi)
            }
        } catch (t: Throwable) {
            Log.e("NotificationHelper", "Error scheduling daily reminders: ${t.message}")
        }
    }

    fun todoReminderRequestCode(taskId: String): Int {
        val positive = taskId.hashCode() and 0x0FFFFFFF
        return 40000 + (positive % 500000)
    }

    fun todoReminderNotificationId(taskId: String): Int {
        val positive = taskId.hashCode() and 0x0FFFFFFF
        return 50000 + (positive % 500000)
    }

    fun computeTodoTriggerMillis(
        dateKey: String,
        hourOfDay: Int,
        minute: Int
    ): Long? {
        if (hourOfDay !in 0..23 || minute !in 0..59) return null
        return try {
            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val parsed = sdf.parse(dateKey) ?: return null
            val cal = java.util.Calendar.getInstance().apply {
                time = parsed
                set(java.util.Calendar.HOUR_OF_DAY, hourOfDay)
                set(java.util.Calendar.MINUTE, minute)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            cal.timeInMillis
        } catch (_: Exception) {
            null
        }
    }

    fun showTodoReminderNotification(
        context: Context,
        taskId: String,
        taskTitle: String
    ) {
        try {
            createDailyReminderChannel(context)
            val isTr = Locale.getDefault().language.equals("tr", ignoreCase = true)
            val title = if (isTr) "Yapılacak Hatırlatması" else "To-Do Reminder"
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_TODO, true)
            }
            val notifId = todoReminderNotificationId(taskId)
            val pendingIntent = PendingIntent.getActivity(
                context,
                notifId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val cleanBody = removeEmojis(taskTitle)
            val builder = NotificationCompat.Builder(context, DAILY_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(removeEmojis(title))
                .setContentText(cleanBody)
                .setStyle(NotificationCompat.BigTextStyle().bigText(cleanBody))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.notify(notifId, builder.build())
        } catch (t: Throwable) {
            Log.e("NotificationHelper", "Error showing todo reminder: ${t.message}")
        }
    }

    fun scheduleTodoReminder(
        context: Context,
        task: com.example.data.model.TodoTask
    ) {
        try {
            val appCtx = context.applicationContext
            val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager ?: return
            val pi = buildTodoPendingIntent(appCtx, task.id, task.title)
            if (task.isDone || !task.hasReminder) {
                alarmManager.cancel(pi)
                return
            }
            val triggerAt = computeTodoTriggerMillis(
                dateKey = task.dateKey,
                hourOfDay = task.reminderHour ?: return,
                minute = task.reminderMinute ?: return
            ) ?: return
            if (triggerAt <= System.currentTimeMillis()) {
                alarmManager.cancel(pi)
                return
            }
            createDailyReminderChannel(appCtx)
            scheduleAllowWhileIdle(alarmManager, triggerAt, pi)
        } catch (t: Throwable) {
            Log.e("NotificationHelper", "Error scheduling todo reminder: ${t.message}")
        }
    }

    fun cancelTodoReminder(context: Context, taskId: String) {
        try {
            val appCtx = context.applicationContext
            val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager ?: return
            val pi = buildTodoPendingIntent(appCtx, taskId, "")
            alarmManager.cancel(pi)
        } catch (t: Throwable) {
            Log.e("NotificationHelper", "Error canceling todo reminder: ${t.message}")
        }
    }

    fun rescheduleAllTodoReminders(context: Context) {
        try {
            val appCtx = context.applicationContext
            val prefs = com.example.data.preferences.UserPreferences(appCtx)
            val tasks = com.example.data.model.TodoTaskHelper.decodeList(prefs.todoTasksJson)
            tasks.forEach { task ->
                if (!task.isDone && task.hasReminder) {
                    scheduleTodoReminder(appCtx, task)
                }
            }
        } catch (t: Throwable) {
            Log.e("NotificationHelper", "Error rescheduling todo reminders: ${t.message}")
        }
    }

    private fun buildTodoPendingIntent(
        context: Context,
        taskId: String,
        taskTitle: String
    ): PendingIntent {
        val intent = Intent(context, com.example.service.DailyReminderReceiver::class.java).apply {
            action = ACTION_TODO_REMINDER
            putExtra(EXTRA_TODO_ID, taskId)
            putExtra(EXTRA_TODO_TITLE, taskTitle)
        }
        return PendingIntent.getBroadcast(
            context,
            todoReminderRequestCode(taskId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun scheduleAllowWhileIdle(
        alarmManager: android.app.AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(
                android.app.AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } else {
            alarmManager.set(
                android.app.AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }
}
