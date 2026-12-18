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

package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.YKSAppShell
import com.example.ui.theme.YKSOdakTheme
import com.example.ui.viewmodel.StudyViewModel
import com.example.util.ActiveTimerManager
import com.example.util.AppActionLogger
import com.example.util.NotificationHelper
import com.example.widget.ExamWidgetUpdater

class MainActivity : ComponentActivity() {

    private val studyViewModel: StudyViewModel by viewModels()
    private var openAgendaTrigger by mutableIntStateOf(0)
    private var openAgendaOnLaunch by mutableStateOf(false)
    private var openStopwatchTrigger by mutableIntStateOf(0)
    private var openStopwatchOnLaunch by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppActionLogger.logAction(this, "LIFECYCLE", "MainActivity_onCreate")
        NotificationHelper.scheduleDailyReminders(this)
        if (intent?.getBooleanExtra(NotificationHelper.EXTRA_OPEN_AGENDA, false) == true) {
            openAgendaOnLaunch = true
            openAgendaTrigger++
        }
        val shouldOpenStopwatchSave = intent?.getBooleanExtra(NotificationHelper.EXTRA_OPEN_STOPWATCH_SAVE_DIALOG, false) == true
        val shouldPickStopwatchSubject = intent?.getBooleanExtra(NotificationHelper.EXTRA_OPEN_STOPWATCH_PICK_SUBJECT, false) == true
        if (intent?.getBooleanExtra(NotificationHelper.EXTRA_OPEN_STOPWATCH, false) == true ||
            shouldOpenStopwatchSave || shouldPickStopwatchSubject
        ) {
            openStopwatchOnLaunch = true
            openStopwatchTrigger++
            if (shouldOpenStopwatchSave) {
                studyViewModel.requestOpenStopwatchSaveDialog()
            } else if (shouldPickStopwatchSubject) {
                studyViewModel.requestOpenWidgetSubjectPicker()
            }
        }
        setContent {
            val themeMode by studyViewModel.themeMode.collectAsStateWithLifecycle()
            val accentColorHex by studyViewModel.accentColorHex.collectAsStateWithLifecycle()
            val isPitchBlackDarkEnabled by studyViewModel.isPitchBlackDarkEnabled.collectAsStateWithLifecycle()
            val isBatterySaverEnabled by studyViewModel.isBatterySaverEnabled.collectAsStateWithLifecycle()
            val userTrack by studyViewModel.userTrack.collectAsStateWithLifecycle()

            YKSOdakTheme(
                themeMode = themeMode,
                accentColorHex = accentColorHex,
                pitchBlackDark = isPitchBlackDarkEnabled,
                animationsEnabled = !isBatterySaverEnabled,
                userTrack = userTrack
            ) {
                YKSAppShell(
                    viewModel = studyViewModel,
                    openAgendaTrigger = openAgendaTrigger,
                    initialOpenAgenda = openAgendaOnLaunch,
                    openStopwatchTrigger = openStopwatchTrigger,
                    initialOpenStopwatch = openStopwatchOnLaunch
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(NotificationHelper.EXTRA_OPEN_AGENDA, false)) {
            openAgendaOnLaunch = true
            openAgendaTrigger++
        }
        val shouldOpenStopwatchSave = intent.getBooleanExtra(NotificationHelper.EXTRA_OPEN_STOPWATCH_SAVE_DIALOG, false)
        val shouldPickStopwatchSubject = intent.getBooleanExtra(NotificationHelper.EXTRA_OPEN_STOPWATCH_PICK_SUBJECT, false)
        if (intent.getBooleanExtra(NotificationHelper.EXTRA_OPEN_STOPWATCH, false) ||
            shouldOpenStopwatchSave || shouldPickStopwatchSubject
        ) {
            openStopwatchOnLaunch = true
            openStopwatchTrigger++
            if (shouldOpenStopwatchSave) {
                studyViewModel.requestOpenStopwatchSaveDialog()
            } else if (shouldPickStopwatchSubject) {
                studyViewModel.requestOpenWidgetSubjectPicker()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        studyViewModel.syncSystemLanguage()
        studyViewModel.refreshBatterySaverState()
        studyViewModel.refreshExamCountdowns()
        ActiveTimerManager.checkAndHandleExpirations(this)
        ExamWidgetUpdater.updateAllWidgets(this)
    }
}
