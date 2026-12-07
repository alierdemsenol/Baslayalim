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
import com.example.util.ActiveTimerManager
import com.example.util.NotificationHelper

class TimerActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val mode = intent.getStringExtra(NotificationHelper.EXTRA_TIMER_MODE)
        ActiveTimerManager.ensureInitialized(context)

        when (action) {
            NotificationHelper.ACTION_TIMER_PAUSE -> {
                ActiveTimerManager.handleNotificationPause(context, mode)
            }
            NotificationHelper.ACTION_TIMER_RESUME -> {
                ActiveTimerManager.handleNotificationResume(context, mode)
            }
            NotificationHelper.ACTION_TIMER_DISMISS -> {
                ActiveTimerManager.handleNotificationDismiss(context, mode)
            }
        }
    }
}
