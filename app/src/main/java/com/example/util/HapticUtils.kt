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

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

enum class AppHapticTone {
    SUBTLE_TICK,
    KEY_TAP,
    CONFIRM,
    DRAG_DROP
}

fun performAppHaptic(view: View?, tone: AppHapticTone = AppHapticTone.KEY_TAP) {
    view ?: return
    val flag = when (tone) {
        AppHapticTone.SUBTLE_TICK -> HapticFeedbackConstants.CLOCK_TICK
        AppHapticTone.KEY_TAP -> HapticFeedbackConstants.KEYBOARD_TAP
        AppHapticTone.CONFIRM -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        AppHapticTone.DRAG_DROP -> HapticFeedbackConstants.LONG_PRESS
    }
    try {
        view.performHapticFeedback(flag)
    } catch (_: Throwable) {
        try {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        } catch (_: Throwable) {
        }
    }
}
