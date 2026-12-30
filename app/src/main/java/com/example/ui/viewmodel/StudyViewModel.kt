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

package com.example.ui.viewmodel

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.data.database.AppDatabase
import com.example.data.model.AgendaSubjectBullet
import com.example.data.model.CustomTimer
import com.example.data.model.DailyNote
import com.example.data.model.DiscoveredPeer
import com.example.data.model.ParentStudentSnapshot
import com.example.data.model.PeriodReportType
import com.example.data.model.PeriodicReportSummary
import com.example.data.model.SavedBookEntry
import com.example.data.model.SavedBookHelper
import com.example.data.model.SavedPeerDevice
import com.example.data.model.StudyReportEvaluator
import com.example.data.model.StudySession
import com.example.data.model.StudyStatsCalculator
import com.example.data.model.TodoTask
import com.example.data.model.TodoTaskHelper
import com.example.data.model.WeeklyPlanHelper
import com.example.data.model.WeeklyPlanItem
import com.example.data.preferences.UserPreferences
import com.example.data.repository.StudyRepository
import com.example.util.ActiveTimerManager
import com.example.util.ActiveTimerSnapshot
import com.example.util.AppActionLogger
import com.example.util.BackupHelper
import com.example.util.IncomingSyncRequest
import com.example.util.LocalSyncHelper
import com.example.util.MotivationalQuotes
import com.example.util.NotificationHelper
import com.example.util.Quote
import com.example.util.SyncTombstoneHelper
import com.example.util.TranslationHelper
import com.example.widget.ExamWidgetUpdater
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date
import java.util.Locale

enum class PomodoroState {
    IDLE,
    WORKING,
    WORK_PAUSED,
    BLOCK_FINISHED_PROMPT,
    LONG_BREAK_PROMPT,
    BREAKING,
    BREAK_PAUSED,
    SESSION_FINISHED_DAILY_STATS
}

enum class FocusModeTarget {
    TIMER,
    POMODORO,
    STOPWATCH
}

data class YKSExamCountdown(
    val title: String,
    val targetDate: Date,
    val daysRemaining: Long,
    val hoursRemaining: Long,
    val minutesRemaining: Long,
    val secondsRemaining: Long
)

data class StopwatchLap(
    val lapNumber: Int,
    val lapTimeMillis: Long,
    val totalTimeMillis: Long
)

typealias SubjectPracticeStat = com.example.data.model.SubjectPracticeStat
typealias DashboardStats = com.example.data.model.DashboardStats

class StudyViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: StudyRepository
    private val prefs = UserPreferences(application)
    private val powerManager = application.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private var batterySaverReceiver: BroadcastReceiver? = null
    private val _isBatterySaverEnabled = MutableStateFlow(powerManager?.isPowerSaveMode == true)
    val isBatterySaverEnabled: StateFlow<Boolean> = _isBatterySaverEnabled.asStateFlow()

    init {
        AppActionLogger.installCrashHandler(application)
        val db = AppDatabase.getDatabase(application)
        repository = StudyRepository(db.studySessionDao(), db.customTimerDao(), db.dailyNoteDao())
        ActiveTimerManager.ensureInitialized(application)
        registerBatterySaverObserver(application)
    }

    private fun t(key: String): String = TranslationHelper.getTranslation(key, _userLanguage.value)

    // ==========================================
    // 0. USER PROFILE & PREFERENCES
    // ==========================================
    private val _userName = MutableStateFlow(prefs.userName)
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _userTrack = MutableStateFlow(prefs.userTrack)
    val userTrack: StateFlow<String> = _userTrack.asStateFlow()

    private val _examTarget = MutableStateFlow(prefs.examTarget) // "YKS", "LGS", "KPSS"
    val examTarget: StateFlow<String> = _examTarget.asStateFlow()

    private val _ydtLanguage = MutableStateFlow(prefs.ydtLanguage)
    val ydtLanguage: StateFlow<String> = _ydtLanguage.asStateFlow()

    // Strictly derived from device system locale ("TR" if Turkish, "EN" for all other devices)
    private val _userLanguage = MutableStateFlow(UserPreferences.resolveSystemLanguage())
    val userLanguage: StateFlow<String> = _userLanguage.asStateFlow()

    private val _isAmoledModeEnabled = MutableStateFlow(prefs.isAmoledModeEnabled)
    val isAmoledModeEnabled: StateFlow<Boolean> = _isAmoledModeEnabled.asStateFlow()

    private val _isOnboarded = MutableStateFlow(prefs.isOnboarded)
    val isOnboarded: StateFlow<Boolean> = _isOnboarded.asStateFlow()

    private val _privacyPolicyAccepted = MutableStateFlow(prefs.privacyPolicyAccepted)
    val privacyPolicyAccepted: StateFlow<Boolean> = _privacyPolicyAccepted.asStateFlow()

    fun acceptPrivacyPolicy() {
        prefs.privacyPolicyAccepted = true
        _privacyPolicyAccepted.value = true
    }

    private val _themePalette = MutableStateFlow(prefs.appThemePalette)
    val themePalette: StateFlow<String> = _themePalette.asStateFlow()

    private val _themeMode = MutableStateFlow(prefs.appThemeMode)
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _accentColorHex = MutableStateFlow(prefs.appAccentColorHex)
    val accentColorHex: StateFlow<String> = _accentColorHex.asStateFlow()

    private val _syncKey = MutableStateFlow(prefs.syncKey)
    val syncKey: StateFlow<String> = _syncKey.asStateFlow()

    private val _deviceUniqueCode = MutableStateFlow(prefs.deviceUniqueCode)
    val deviceUniqueCode: StateFlow<String> = _deviceUniqueCode.asStateFlow()

    private val _usageDaysCount = MutableStateFlow(prefs.usageDaysCount)
    val usageDaysCount: StateFlow<Int> = _usageDaysCount.asStateFlow()

    private val _userRole = MutableStateFlow(prefs.userRole)
    val userRole: StateFlow<String> = _userRole.asStateFlow()

    private val _isParentPairingEnabled = MutableStateFlow(prefs.isParentPairingEnabled)
    val isParentPairingEnabled: StateFlow<Boolean> = _isParentPairingEnabled.asStateFlow()

    private val _savedTransferDevices = MutableStateFlow(SavedPeerDevice.decodeList(prefs.savedTransferDevicesJson))
    val savedTransferDevices: StateFlow<List<SavedPeerDevice>> = _savedTransferDevices.asStateFlow()

    private val _savedParentDevices = MutableStateFlow(SavedPeerDevice.decodeList(prefs.savedParentDevicesJson))
    val savedParentDevices: StateFlow<List<SavedPeerDevice>> = _savedParentDevices.asStateFlow()

    private val _discoveredPeers = MutableStateFlow<List<DiscoveredPeer>>(emptyList())
    val discoveredPeers: StateFlow<List<DiscoveredPeer>> = _discoveredPeers.asStateFlow()

    private val _isLanDiscoveryActive = MutableStateFlow(false)
    val isLanDiscoveryActive: StateFlow<Boolean> = _isLanDiscoveryActive.asStateFlow()

    private val _lanTransferStatus = MutableStateFlow("")
    val lanTransferStatus: StateFlow<String> = _lanTransferStatus.asStateFlow()

    private val _isSyncListenerRunning = MutableStateFlow(false)
    val isSyncListenerRunning: StateFlow<Boolean> = _isSyncListenerRunning.asStateFlow()

    private val _savedBooks = MutableStateFlow(SavedBookHelper.decodeList(prefs.savedBooksJson))
    val savedBooks: StateFlow<List<SavedBookEntry>> = _savedBooks.asStateFlow()

    private val _includeBooksInSync = MutableStateFlow(prefs.includeBooksInSync)
    val includeBooksInSync: StateFlow<Boolean> = _includeBooksInSync.asStateFlow()

    private val _completedTutorials = MutableStateFlow(WeeklyPlanHelper.decodeTutorialSet(prefs.completedTutorialsJson))
    val completedTutorials: StateFlow<Set<String>> = _completedTutorials.asStateFlow()

    private val _todoTasks = MutableStateFlow(TodoTaskHelper.decodeList(prefs.todoTasksJson))
    val todoTasks: StateFlow<List<TodoTask>> = _todoTasks.asStateFlow()

    private val _weeklyPlans = MutableStateFlow(WeeklyPlanHelper.decodeList(prefs.weeklyPlansJson))
    val weeklyPlans: StateFlow<List<WeeklyPlanItem>> = _weeklyPlans.asStateFlow()

    private val _selectedDashboardExamIndex = MutableStateFlow(prefs.selectedDashboardExamIndex)
    val selectedDashboardExamIndex: StateFlow<Int> = _selectedDashboardExamIndex.asStateFlow()

    private val _selectedDashboardExamTitle = MutableStateFlow(prefs.selectedDashboardExamTitle)
    val selectedDashboardExamTitle: StateFlow<String> = _selectedDashboardExamTitle.asStateFlow()

    private val _selectedTimerHubTab = MutableStateFlow(prefs.selectedTimerHubTab)
    val selectedTimerHubTab: StateFlow<Int> = _selectedTimerHubTab.asStateFlow()

    private val _selectedMainTab = MutableStateFlow(prefs.selectedMainTab)
    val selectedMainTab: StateFlow<Int> = _selectedMainTab.asStateFlow()

    private val _focusLockedTarget = MutableStateFlow<FocusModeTarget?>(null)
    val focusLockedTarget: StateFlow<FocusModeTarget?> = _focusLockedTarget.asStateFlow()

    private val _openStopwatchSaveDialogTrigger = MutableStateFlow(0)
    val openStopwatchSaveDialogTrigger: StateFlow<Int> = _openStopwatchSaveDialogTrigger.asStateFlow()

    private val _openWidgetSubjectPickerTrigger = MutableStateFlow(0)
    val openWidgetSubjectPickerTrigger: StateFlow<Int> = _openWidgetSubjectPickerTrigger.asStateFlow()

    private val _pendingIncomingSync = MutableStateFlow<IncomingSyncRequest?>(null)
    val pendingIncomingSync: StateFlow<IncomingSyncRequest?> = _pendingIncomingSync.asStateFlow()
    private var incomingSyncDeferred: CompletableDeferred<Boolean>? = null

    fun requestOpenWidgetSubjectPicker() {
        _openWidgetSubjectPickerTrigger.value += 1
    }

    fun consumeWidgetSubjectPickerRequest() {
        _openWidgetSubjectPickerTrigger.value = 0
    }

    fun startStopwatchWithSubjectFromWidget(stage: String, subject: String) {
        val normStage = normalizeStageForTrack(stage, allowMixed = true)
        _stopwatchExamStage.value = normStage
        _stopwatchSubject.value = subject
        ActiveTimerManager.setStopwatchExamStage(getApplication(), normStage)
        ActiveTimerManager.setStopwatchSubject(getApplication(), subject)
        ActiveTimerManager.startStopwatch(getApplication(), subject)
        consumeWidgetSubjectPickerRequest()
    }

    fun respondToIncomingSync(approved: Boolean) {
        val deferred = incomingSyncDeferred
        incomingSyncDeferred = null
        _pendingIncomingSync.value = null
        deferred?.complete(approved)
    }

    private val _lastReportedWeekKey = MutableStateFlow(prefs.lastReportedWeekKey)
    private val _lastReportedMonthKey = MutableStateFlow(prefs.lastReportedMonthKey)

    private val _isMotivationNotificationEnabled = MutableStateFlow(prefs.isMotivationNotificationEnabled)
    val isMotivationNotificationEnabled: StateFlow<Boolean> = _isMotivationNotificationEnabled.asStateFlow()

    private val _motivationNotifHour = MutableStateFlow(prefs.motivationNotifHour)
    val motivationNotifHour: StateFlow<Int> = _motivationNotifHour.asStateFlow()

    private val _motivationNotifMinute = MutableStateFlow(prefs.motivationNotifMinute)
    val motivationNotifMinute: StateFlow<Int> = _motivationNotifMinute.asStateFlow()

    private val _isAgendaReminderEnabled = MutableStateFlow(prefs.isAgendaReminderEnabled)
    val isAgendaReminderEnabled: StateFlow<Boolean> = _isAgendaReminderEnabled.asStateFlow()

    private val _agendaNotifHour = MutableStateFlow(prefs.agendaNotifHour)
    val agendaNotifHour: StateFlow<Int> = _agendaNotifHour.asStateFlow()

    private val _agendaNotifMinute = MutableStateFlow(prefs.agendaNotifMinute)
    val agendaNotifMinute: StateFlow<Int> = _agendaNotifMinute.asStateFlow()

    private fun todayDateStr(): String = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private val _currentDayKey = MutableStateFlow(todayDateStr())
    val currentDayKey: StateFlow<String> = _currentDayKey.asStateFlow()

    fun refreshDayBoundary() {
        val nowKey = todayDateStr()
        if (_currentDayKey.value != nowKey) {
            _currentDayKey.value = nowKey
            refreshPreferencesState()
            refreshExamCountdowns()
            ExamWidgetUpdater.updateAllWidgets(getApplication())
            AppActionLogger.logAction(getApplication(), "TIME", "day_changed=$nowKey")
        } else {
            _isTodayQuoteDemoted.value = (prefs.quoteDemotedDateStr == nowKey)
        }
    }

    private val _isTodayQuoteDemoted = MutableStateFlow(prefs.quoteDemotedDateStr == todayDateStr())
    val isTodayQuoteDemoted: StateFlow<Boolean> = _isTodayQuoteDemoted.asStateFlow()

    fun demoteQuoteForToday() {
        val today = todayDateStr()
        prefs.quoteDemotedDateStr = today
        _isTodayQuoteDemoted.value = true
        AppActionLogger.logAction(getApplication(), "HOME", "quote_demoted")
    }

    private fun registerBatterySaverObserver(app: Application) {
        _isBatterySaverEnabled.value = powerManager?.isPowerSaveMode == true
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                refreshBatterySaverState()
            }
        }
        batterySaverReceiver = receiver
        try {
            ContextCompat.registerReceiver(
                app,
                receiver,
                IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        } catch (_: Exception) {
        }
    }

    fun refreshBatterySaverState() {
        _isBatterySaverEnabled.value = powerManager?.isPowerSaveMode == true
    }

    private val _parentSnapshot = MutableStateFlow<ParentStudentSnapshot?>(
        prefs.parentSyncedPayloadJson.takeIf { it.isNotBlank() }?.let { BackupHelper.parseParentStudentSnapshot(it) }
    )
    val parentSnapshot: StateFlow<ParentStudentSnapshot?> = _parentSnapshot.asStateFlow()

    private val _parentStats = MutableStateFlow(
        _parentSnapshot.value?.let {
            StudyStatsCalculator.compute(
                sessions = it.sessions,
                notes = it.dailyNotes,
                firstUsageTimestampMillis = it.firstUsageTimestamp.takeIf { ts -> ts > 0L }
            )
        } ?: DashboardStats()
    )
    val parentStats: StateFlow<DashboardStats> = _parentStats.asStateFlow()

    private val _parentWeeklyStats = MutableStateFlow(
        _parentSnapshot.value?.let {
            StudyStatsCalculator.computeWeekly(
                sessions = it.sessions,
                notes = it.dailyNotes,
                firstUsageTimestampMillis = it.firstUsageTimestamp.takeIf { ts -> ts > 0L }
            )
        } ?: DashboardStats()
    )
    val parentWeeklyStats: StateFlow<DashboardStats> = _parentWeeklyStats.asStateFlow()

    private var lanDiscoveryJob: Job? = null
    private var lanSyncServerJob: Job? = null
    private var autoLanSyncJob: Job? = null
    private var instantLanSyncJob: Job? = null
    private val _isAgendaEditing = MutableStateFlow(false)
    private val _isAppForeground = MutableStateFlow(true)

    private val _todayQuote = MutableStateFlow(
        MotivationalQuotes.getQuoteForUsageDay(prefs.usageDaysCount, _userLanguage.value)
    )
    val todayQuote: StateFlow<Quote> = _todayQuote.asStateFlow()

    fun syncSystemLanguage() {
        val resolved = UserPreferences.resolveSystemLanguage()
        if (_userLanguage.value != resolved) {
            _userLanguage.value = resolved
            _todayQuote.value = MotivationalQuotes.getQuoteForUsageDay(_usageDaysCount.value, resolved)
            refreshExamCountdowns()
            ExamWidgetUpdater.updateAllWidgets(getApplication())
            val snap = ActiveTimerManager.ensureInitialized(getApplication())
            ActiveTimerManager.syncServiceAndNotification(getApplication(), snap)
        }
    }

    fun updateThemePalette(palette: String) {
        val clean = UserPreferences.normalizePalette(palette)
        prefs.appThemePalette = clean
        _themePalette.value = clean
        _accentColorHex.value = UserPreferences.accentHexForPalette(clean)
        AppActionLogger.logAction(getApplication(), "SETTINGS", "theme_palette=$clean")
        ExamWidgetUpdater.updateAllWidgets(getApplication())
    }

    fun updateThemeMode(mode: String) {
        prefs.appThemeMode = mode
        _themeMode.value = mode
        AppActionLogger.logAction(getApplication(), "SETTINGS", "theme_mode=$mode")
        ExamWidgetUpdater.updateAllWidgets(getApplication())
    }

    fun updateAccentColorHex(hex: String) {
        val currentAccent = UserPreferences.accentHexForPalette(_themePalette.value)
        prefs.appAccentColorHex = currentAccent
        _accentColorHex.value = currentAccent
        AppActionLogger.logAction(getApplication(), "SETTINGS", "accent_palette=${_themePalette.value}")
        ExamWidgetUpdater.updateAllWidgets(getApplication())
    }

    fun updateSyncKey(key: String) {
        prefs.syncKey = key
        _syncKey.value = key
        AppActionLogger.logAction(getApplication(), "SYNC", "key_regenerated")
    }

    fun refreshPreferencesState() {
        val lang = UserPreferences.resolveSystemLanguage()
        _themePalette.value = prefs.appThemePalette
        _themeMode.value = prefs.appThemeMode
        _accentColorHex.value = prefs.appAccentColorHex
        _syncKey.value = prefs.syncKey
        _deviceUniqueCode.value = prefs.deviceUniqueCode
        _usageDaysCount.value = prefs.usageDaysCount
        _userName.value = prefs.userName
        _userTrack.value = prefs.userTrack
        _examTarget.value = prefs.examTarget
        _ydtLanguage.value = prefs.ydtLanguage
        _userRole.value = prefs.userRole
        _isParentPairingEnabled.value = prefs.isParentPairingEnabled
        _savedTransferDevices.value = SavedPeerDevice.decodeList(prefs.savedTransferDevicesJson)
        _savedParentDevices.value = SavedPeerDevice.decodeList(prefs.savedParentDevicesJson)
        _savedBooks.value = SavedBookHelper.decodeList(prefs.savedBooksJson)
        _includeBooksInSync.value = prefs.includeBooksInSync
        _completedTutorials.value = WeeklyPlanHelper.decodeTutorialSet(prefs.completedTutorialsJson)
        _todoTasks.value = TodoTaskHelper.decodeList(prefs.todoTasksJson)
        _weeklyPlans.value = WeeklyPlanHelper.decodeList(prefs.weeklyPlansJson)
        _isOnboarded.value = prefs.isOnboarded
        _privacyPolicyAccepted.value = prefs.privacyPolicyAccepted
        _userLanguage.value = lang
        _isAmoledModeEnabled.value = prefs.isAmoledModeEnabled
        _selectedDashboardExamIndex.value = prefs.selectedDashboardExamIndex
        _selectedDashboardExamTitle.value = prefs.selectedDashboardExamTitle
        _selectedTimerHubTab.value = prefs.selectedTimerHubTab
        _selectedMainTab.value = prefs.selectedMainTab
        _lastReportedWeekKey.value = prefs.lastReportedWeekKey
        _lastReportedMonthKey.value = prefs.lastReportedMonthKey
        _isMotivationNotificationEnabled.value = prefs.isMotivationNotificationEnabled
        _motivationNotifHour.value = prefs.motivationNotifHour
        _motivationNotifMinute.value = prefs.motivationNotifMinute
        _isAgendaReminderEnabled.value = prefs.isAgendaReminderEnabled
        _agendaNotifHour.value = prefs.agendaNotifHour
        _agendaNotifMinute.value = prefs.agendaNotifMinute
        _isTodayQuoteDemoted.value = prefs.quoteDemotedDateStr == todayDateStr()
        _todayQuote.value = MotivationalQuotes.getQuoteForUsageDay(prefs.usageDaysCount, lang)
        refreshParentSnapshotFromPrefs()
        normalizeStagesAndSubjectsForProfile(prefs.userTrack, prefs.examTarget, prefs.ydtLanguage)
        refreshExamCountdowns()
        ExamWidgetUpdater.updateAllWidgets(getApplication())
    }

    fun refreshParentSnapshotFromPrefs() {
        val raw = prefs.parentSyncedPayloadJson
        val parsed = if (raw.isNotBlank()) BackupHelper.parseParentStudentSnapshot(raw) else null
        _parentSnapshot.value = parsed
        _parentStats.value = parsed?.let {
            StudyStatsCalculator.compute(
                sessions = it.sessions,
                notes = it.dailyNotes,
                firstUsageTimestampMillis = it.firstUsageTimestamp.takeIf { ts -> ts > 0L }
            )
        } ?: DashboardStats()
        _parentWeeklyStats.value = parsed?.let {
            StudyStatsCalculator.computeWeekly(
                sessions = it.sessions,
                notes = it.dailyNotes,
                firstUsageTimestampMillis = it.firstUsageTimestamp.takeIf { ts -> ts > 0L }
            )
        } ?: DashboardStats()
    }

    fun setUserRole(role: String) {
        val clean = if (role == UserPreferences.ROLE_PARENT) UserPreferences.ROLE_PARENT else UserPreferences.ROLE_STUDENT
        prefs.userRole = clean
        _userRole.value = clean
        NotificationHelper.scheduleDailyReminders(getApplication())
        AppActionLogger.logAction(getApplication(), "PROFILE", "role=$clean")
        ExamWidgetUpdater.updateAllWidgets(getApplication())
    }

    fun setParentPairingEnabled(enabled: Boolean) {
        prefs.isParentPairingEnabled = enabled
        _isParentPairingEnabled.value = enabled
        AppActionLogger.logAction(getApplication(), "SETTINGS", "parent_pairing=$enabled")
    }

    fun updateYdtLanguage(language: String) {
        val clean = language.trim().ifBlank { "İngilizce" }
        prefs.ydtLanguage = clean
        _ydtLanguage.value = clean
        normalizeStagesAndSubjectsForProfile(_userTrack.value, _examTarget.value, clean)
        AppActionLogger.logAction(getApplication(), "PROFILE", "ydt_lang_updated")
    }

    fun saveUserProfile(
        name: String,
        track: String,
        target: String = _examTarget.value,
        ydtLanguage: String = _ydtLanguage.value,
        role: String = _userRole.value
    ) {
        val cleanRole = if (role == UserPreferences.ROLE_PARENT) UserPreferences.ROLE_PARENT else UserPreferences.ROLE_STUDENT
        val cleanYdt = ydtLanguage.trim().ifBlank { "İngilizce" }
        prefs.userName = name
        prefs.userTrack = track
        prefs.examTarget = target
        prefs.ydtLanguage = cleanYdt
        prefs.userRole = cleanRole
        prefs.isOnboarded = true

        _userName.value = name
        _userTrack.value = track
        _examTarget.value = target
        _ydtLanguage.value = cleanYdt
        _userRole.value = cleanRole
        _userLanguage.value = UserPreferences.resolveSystemLanguage()
        _isOnboarded.value = true

        NotificationHelper.scheduleDailyReminders(getApplication())
        normalizeStagesAndSubjectsForProfile(track, target, cleanYdt, forceDefaultSubject = true)
        AppActionLogger.logAction(getApplication(), "PROFILE", "save role=$cleanRole target=$target track=$track")
        ExamWidgetUpdater.updateAllWidgets(getApplication())
    }

    fun resetProfileAndOnboarding() {
        stopLanDiscovery()
        prefs.clear()
        _userName.value = ""
        _userTrack.value = "Sayısal"
        _examTarget.value = "YKS"
        _ydtLanguage.value = "İngilizce"
        _userRole.value = UserPreferences.ROLE_STUDENT
        _isParentPairingEnabled.value = false
        _savedTransferDevices.value = emptyList()
        _savedParentDevices.value = emptyList()
        _savedBooks.value = emptyList()
        _includeBooksInSync.value = true
        _completedTutorials.value = emptySet()
        _todoTasks.value = emptyList()
        _weeklyPlans.value = emptyList()
        _parentSnapshot.value = null
        _parentStats.value = DashboardStats()
        _parentWeeklyStats.value = DashboardStats()
        _deviceUniqueCode.value = prefs.deviceUniqueCode
        _isOnboarded.value = false
        _privacyPolicyAccepted.value = false
        _isAmoledModeEnabled.value = false
        _selectedDashboardExamIndex.value = 0
        _selectedDashboardExamTitle.value = ""
        _selectedTimerHubTab.value = 0
        _selectedMainTab.value = 0
        _focusLockedTarget.value = null
        _lastReportedWeekKey.value = ""
        _lastReportedMonthKey.value = ""
        _isMotivationNotificationEnabled.value = false
        _motivationNotifHour.value = 6
        _motivationNotifMinute.value = 0
        _isAgendaReminderEnabled.value = false
        _agendaNotifHour.value = 22
        _agendaNotifMinute.value = 45
        _isTodayQuoteDemoted.value = false
        _userLanguage.value = UserPreferences.resolveSystemLanguage()
        normalizeStagesAndSubjectsForProfile("Sayısal", "YKS", "İngilizce", forceDefaultSubject = true)
        refreshExamCountdowns()
        ExamWidgetUpdater.updateAllWidgets(getApplication())
    }

    fun setAmoledModeEnabled(enabled: Boolean) {
        prefs.isAmoledModeEnabled = enabled
        _isAmoledModeEnabled.value = enabled
    }

    fun toggleFocusLock(target: FocusModeTarget) {
        _focusLockedTarget.value = if (_focusLockedTarget.value == target) null else target
    }

    fun clearFocusLock() {
        _focusLockedTarget.value = null
    }

    fun selectDashboardExam(index: Int, title: String) {
        val safeIdx = index.coerceAtLeast(0)
        prefs.selectedDashboardExamIndex = safeIdx
        prefs.selectedDashboardExamTitle = title
        _selectedDashboardExamIndex.value = safeIdx
        _selectedDashboardExamTitle.value = title
    }

    fun selectTimerHubTab(tab: Int) {
        val clamped = tab.coerceIn(0, 1)
        prefs.selectedTimerHubTab = clamped
        _selectedTimerHubTab.value = clamped
    }

    fun selectMainTab(tab: Int) {
        val clamped = tab.coerceIn(0, 4)
        prefs.selectedMainTab = clamped
        _selectedMainTab.value = clamped
    }

    fun setMotivationNotificationEnabled(enabled: Boolean) {
        prefs.isMotivationNotificationEnabled = enabled
        _isMotivationNotificationEnabled.value = enabled
        NotificationHelper.scheduleDailyReminders(getApplication())
        AppActionLogger.logAction(getApplication(), "SETTINGS", "motivation_notif=$enabled")
    }

    fun setAgendaReminderEnabled(enabled: Boolean) {
        prefs.isAgendaReminderEnabled = enabled
        _isAgendaReminderEnabled.value = enabled
        NotificationHelper.scheduleDailyReminders(getApplication())
        AppActionLogger.logAction(getApplication(), "SETTINGS", "agenda_reminder=$enabled")
    }

    fun setMotivationNotificationTime(hour: Int, minute: Int) {
        val safeH = hour.coerceIn(0, 23)
        val safeM = minute.coerceIn(0, 59)
        prefs.motivationNotifHour = safeH
        prefs.motivationNotifMinute = safeM
        _motivationNotifHour.value = safeH
        _motivationNotifMinute.value = safeM
        NotificationHelper.scheduleDailyReminders(getApplication())
        AppActionLogger.logAction(getApplication(), "SETTINGS", "motivation_time=${safeH}:${safeM}")
    }

    fun setAgendaReminderTime(hour: Int, minute: Int) {
        val safeH = hour.coerceIn(0, 23)
        val safeM = minute.coerceIn(0, 59)
        prefs.agendaNotifHour = safeH
        prefs.agendaNotifMinute = safeM
        _agendaNotifHour.value = safeH
        _agendaNotifMinute.value = safeM
        NotificationHelper.scheduleDailyReminders(getApplication())
        AppActionLogger.logAction(getApplication(), "SETTINGS", "agenda_time=${safeH}:${safeM}")
    }

    // ==========================================
    // 0.4 INTERACTIVE TUTORIALS, TODO LIST & WEEKLY PLANNER
    // ==========================================
    fun hasSeenTutorial(screenKey: String): Boolean {
        return _completedTutorials.value.contains(screenKey.trim())
    }

    fun markTutorialSeen(screenKey: String) {
        val clean = screenKey.trim()
        if (clean.isEmpty() || _completedTutorials.value.contains(clean)) return
        val updated = _completedTutorials.value + clean
        _completedTutorials.value = updated
        prefs.completedTutorialsJson = WeeklyPlanHelper.encodeTutorialSet(updated)
        AppActionLogger.logAction(getApplication(), "TUTORIAL", "seen=$clean")
    }

    private fun todoTombstoneKey(t: TodoTask): String =
        SyncTombstoneHelper.todoKey(t.dateKey, t.title, t.createdAt)

    private fun planTombstoneKey(p: WeeklyPlanItem): String {
        val startMin = p.startTime.split(":").let { parts ->
            if (parts.size == 2) (parts[0].toIntOrNull() ?: 0) * 60 + (parts[1].toIntOrNull() ?: 0) else 0
        }
        val title = listOf(p.examStage, p.subject, p.topic).filter { it.isNotBlank() }.joinToString(" ")
        return SyncTombstoneHelper.planKey(p.dateKey, 0, startMin, title)
    }

    private fun sessionTombstoneKey(s: StudySession): String =
        SyncTombstoneHelper.sessionKey(
            startTimeMs = s.timestamp - (s.durationSeconds.coerceAtLeast(0L) * 1000L),
            endTimeMs = s.timestamp,
            title = s.subject
        )

    private fun timerTombstoneKey(t: CustomTimer): String =
        SyncTombstoneHelper.timerKey(
            name = t.title,
            stage = "",
            isPomodoro = false,
            durationSeconds = t.targetTimestamp
        )

    private fun bookTombstoneKey(b: SavedBookEntry): String =
        SyncTombstoneHelper.bookKey(b.bookName, b.subject, b.examStage)

    private fun recordTombstone(key: String) {
        prefs.syncTombstonesJson = SyncTombstoneHelper.record(prefs.syncTombstonesJson, key)
    }

    private fun clearTombstone(key: String) {
        prefs.syncTombstonesJson = SyncTombstoneHelper.clearKey(prefs.syncTombstonesJson, key)
    }

    fun addTodoTask(
        title: String,
        dateKey: String,
        reminderHour: Int? = null,
        reminderMinute: Int? = null
    ) {
        val prevIds = _todoTasks.value.map { it.id }.toHashSet()
        val updated = TodoTaskHelper.addTask(_todoTasks.value, title, dateKey, reminderHour, reminderMinute)
        if (updated !== _todoTasks.value) {
            _todoTasks.value = updated
            prefs.todoTasksJson = TodoTaskHelper.encodeList(updated)
            updated.firstOrNull { it.id !in prevIds }?.let { created ->
                clearTombstone(todoTombstoneKey(created))
                NotificationHelper.scheduleTodoReminder(getApplication(), created)
            }
            AppActionLogger.logAction(getApplication(), "TODO", "add")
            scheduleInstantLanSync()
        }
    }

    fun toggleTodoTask(taskId: String) {
        val updated = TodoTaskHelper.toggleTask(_todoTasks.value, taskId)
        _todoTasks.value = updated
        prefs.todoTasksJson = TodoTaskHelper.encodeList(updated)
        updated.firstOrNull { it.id == taskId }?.let { task ->
            if (task.isDone) {
                NotificationHelper.cancelTodoReminder(getApplication(), taskId)
            } else {
                NotificationHelper.scheduleTodoReminder(getApplication(), task)
            }
        }
        scheduleInstantLanSync()
    }

    fun updateTodoTask(
        taskId: String,
        newTitle: String,
        newDateKey: String,
        reminderHour: Int? = null,
        reminderMinute: Int? = null
    ) {
        val updated = TodoTaskHelper.updateTask(_todoTasks.value, taskId, newTitle, newDateKey, reminderHour, reminderMinute)
        _todoTasks.value = updated
        prefs.todoTasksJson = TodoTaskHelper.encodeList(updated)
        updated.firstOrNull { it.id == taskId }?.let { task ->
            clearTombstone(todoTombstoneKey(task))
            NotificationHelper.scheduleTodoReminder(getApplication(), task)
        }
        AppActionLogger.logAction(getApplication(), "TODO", "edit")
        scheduleInstantLanSync()
    }

    fun deleteTodoTask(taskId: String) {
        _todoTasks.value.firstOrNull { it.id == taskId }?.let { removed ->
            recordTombstone(todoTombstoneKey(removed))
        }
        val updated = TodoTaskHelper.deleteTask(_todoTasks.value, taskId)
        _todoTasks.value = updated
        prefs.todoTasksJson = TodoTaskHelper.encodeList(updated)
        NotificationHelper.cancelTodoReminder(getApplication(), taskId)
        AppActionLogger.logAction(getApplication(), "TODO", "delete")
        scheduleInstantLanSync()
    }

    fun upsertWeeklyPlanItem(item: WeeklyPlanItem) {
        val updated = WeeklyPlanHelper.upsertItem(_weeklyPlans.value, item)
        _weeklyPlans.value = updated
        prefs.weeklyPlansJson = WeeklyPlanHelper.encodeList(updated)
        clearTombstone(planTombstoneKey(item))
        AppActionLogger.logAction(getApplication(), "WEEKLY_PLAN", "upsert")
        scheduleInstantLanSync()
    }

    fun toggleWeeklyPlanItem(itemId: String) {
        val updated = WeeklyPlanHelper.toggleCompleted(_weeklyPlans.value, itemId)
        _weeklyPlans.value = updated
        prefs.weeklyPlansJson = WeeklyPlanHelper.encodeList(updated)
        scheduleInstantLanSync()
    }

    fun deleteWeeklyPlanItem(itemId: String) {
        _weeklyPlans.value.firstOrNull { it.id == itemId }?.let { removed ->
            recordTombstone(planTombstoneKey(removed))
        }
        val updated = WeeklyPlanHelper.deleteItem(_weeklyPlans.value, itemId)
        _weeklyPlans.value = updated
        prefs.weeklyPlansJson = WeeklyPlanHelper.encodeList(updated)
        AppActionLogger.logAction(getApplication(), "WEEKLY_PLAN", "delete")
        scheduleInstantLanSync()
    }

    // ==========================================
    // 0.5 SMART BOOK MEMORY & LAN PEER SYNC
    // ==========================================
    private fun resolveBookStage(examStage: String, subject: String): String {
        val tr = Locale.forLanguageTag("tr")
        val cleanStage = examStage.trim().uppercase(tr)
        return when (_examTarget.value) {
            "YKS" -> cleanStage
            "LGS" -> when (cleanStage) {
                "SÖZEL", "SOZEL" -> "SÖZEL"
                "SAYISAL" -> "SAYISAL"
                else -> if (SavedBookHelper.isLgsNumericalSubject(subject)) "SAYISAL" else "SÖZEL"
            }
            "KPSS" -> when (cleanStage) {
                "GY-GK", "ALAN" -> cleanStage
                else -> if (SavedBookHelper.isKpssAlanSubject(subject)) "ALAN" else "GY-GK"
            }
            else -> ""
        }
    }

    fun rememberSourceBook(bookName: String, examStage: String, subject: String, publisher: String = "") {
        val cleanBook = bookName.trim()
        val cleanSubj = subject.trim()
        if (cleanBook.isEmpty() || cleanSubj.isEmpty()) return
        val stage = resolveBookStage(examStage, cleanSubj)
        clearTombstone(SyncTombstoneHelper.bookKey(cleanBook, cleanSubj, stage))
        val updated = SavedBookHelper.upsertBook(_savedBooks.value, cleanBook, stage, cleanSubj, publisher = publisher)
        _savedBooks.value = updated
        prefs.savedBooksJson = SavedBookHelper.encodeList(updated)
        scheduleInstantLanSync()
    }

    fun addBookToLibrary(bookNameInput: String, examStage: String, subject: String, publisher: String = "") {
        val cleanBook = bookNameInput.trim()
        val cleanSubj = subject.trim()
        if (cleanBook.isEmpty() || cleanSubj.isEmpty()) return
        val stage = resolveBookStage(examStage, cleanSubj)
        clearTombstone(SyncTombstoneHelper.bookKey(cleanBook, cleanSubj, stage))
        val updated = SavedBookHelper.upsertBook(_savedBooks.value, cleanBook, stage, cleanSubj, publisher = publisher)
        _savedBooks.value = updated
        prefs.savedBooksJson = SavedBookHelper.encodeList(updated)
        AppActionLogger.logAction(getApplication(), "BOOKSHELF", "add")
        scheduleInstantLanSync()
    }

    fun updateBookInLibrary(
        oldEntry: SavedBookEntry,
        newBookNameInput: String,
        newStage: String,
        newSubject: String,
        newPublisher: String = ""
    ) {
        val cleanBook = newBookNameInput.trim()
        val cleanSubj = newSubject.trim()
        if (cleanBook.isEmpty() || cleanSubj.isEmpty()) return
        val stage = resolveBookStage(newStage, cleanSubj)
        val oldKey = bookTombstoneKey(oldEntry)
        val newKey = SyncTombstoneHelper.bookKey(cleanBook, cleanSubj, stage)
        if (oldKey != newKey) {
            recordTombstone(oldKey)
        }
        clearTombstone(newKey)
        val updated = SavedBookHelper.replaceBook(
            existing = _savedBooks.value,
            oldEntry = oldEntry,
            newBookNameInput = cleanBook,
            newExamStage = stage,
            newSubject = cleanSubj,
            newPublisher = newPublisher.trim()
        )
        _savedBooks.value = updated
        prefs.savedBooksJson = SavedBookHelper.encodeList(updated)
        AppActionLogger.logAction(getApplication(), "BOOKSHELF", "edit")
        scheduleInstantLanSync()
    }

    fun setIncludeBooksInSync(enabled: Boolean) {
        prefs.includeBooksInSync = enabled
        _includeBooksInSync.value = enabled
        AppActionLogger.logAction(getApplication(), "BOOKSHELF", "sync_books=$enabled")
        scheduleInstantLanSync()
    }

    fun markBookCompleted(entry: SavedBookEntry) {
        clearTombstone(bookTombstoneKey(entry))
        val updated = SavedBookHelper.markCompleted(_savedBooks.value, entry, System.currentTimeMillis())
        _savedBooks.value = updated
        prefs.savedBooksJson = SavedBookHelper.encodeList(updated)

        val fullTitle = entry.displayFullTitle()
        val isTr = _userLanguage.value == "TR"
        val completionTopic = if (isTr) "Kitap bitirildi: $fullTitle" else "Book finished: $fullTitle"
        val today = todayDateStr()
        viewModelScope.launch {
            repository.appendAgendaBullet(
                dateStr = today,
                bullet = AgendaSubjectBullet(
                    subject = entry.subject,
                    topic = completionTopic,
                    studyType = AgendaSubjectBullet.STUDY_TYPE_REVIEW,
                    testCount = 0,
                    examStage = entry.examStage,
                    sourceBook = fullTitle
                )
            )
            ExamWidgetUpdater.updateAllWidgets(getApplication())
            scheduleInstantLanSync()
        }
        AppActionLogger.logAction(getApplication(), "BOOKSHELF", "complete")
        _toastEvent.value = String.format(Locale.US, t("bookshelf_completed_toast_fmt"), fullTitle)
    }

    fun uncompleteBook(entry: SavedBookEntry) {
        clearTombstone(bookTombstoneKey(entry))
        val updated = SavedBookHelper.uncompleteBook(_savedBooks.value, entry, System.currentTimeMillis())
        _savedBooks.value = updated
        prefs.savedBooksJson = SavedBookHelper.encodeList(updated)
        viewModelScope.launch {
            ExamWidgetUpdater.updateAllWidgets(getApplication())
        }
        AppActionLogger.logAction(getApplication(), "BOOKSHELF", "restore")
        _toastEvent.value = String.format(Locale.US, t("bookshelf_restored_toast_fmt"), entry.displayFullTitle())
        scheduleInstantLanSync()
    }

    fun deleteBookFromLibrary(entry: SavedBookEntry) {
        recordTombstone(bookTombstoneKey(entry))
        val updated = SavedBookHelper.deleteBook(_savedBooks.value, entry)
        _savedBooks.value = updated
        prefs.savedBooksJson = SavedBookHelper.encodeList(updated)
        AppActionLogger.logAction(getApplication(), "BOOKSHELF", "delete")
        scheduleInstantLanSync()
    }

    fun mergeBooks(source: SavedBookEntry, target: SavedBookEntry) {
        if (SavedBookHelper.isSameBookIdentity(source, target)) return
        val tr = Locale.forLanguageTag("tr")
        val targetTitle = target.displayFullTitle().trim()
        val sourceAliases = setOf(
            source.bookName.trim().lowercase(tr),
            source.displayFullTitle().trim().lowercase(tr)
        ).filter { it.isNotEmpty() }.toSet()

        recordTombstone(bookTombstoneKey(source))
        clearTombstone(bookTombstoneKey(target))
        val updatedBooks = SavedBookHelper.mergeBooks(_savedBooks.value, source, target)
        _savedBooks.value = updatedBooks
        prefs.savedBooksJson = SavedBookHelper.encodeList(updatedBooks)

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val db = AppDatabase.getDatabase(getApplication())
                val rewritten = db.withTransaction {
                    repository.mergeBookReferencesInNotes(sourceAliases, targetTitle)
                }
                ExamWidgetUpdater.updateAllWidgets(getApplication())
                AppActionLogger.logAction(getApplication(), "BOOKSHELF", "merge rewritten=$rewritten")
                scheduleInstantLanSync()
                withContext(Dispatchers.Main) {
                    _toastEvent.value = String.format(
                        Locale.US,
                        t("bookshelf_merged_toast_fmt"),
                        targetTitle
                    )
                }
            } catch (e: Exception) {
                AppActionLogger.logError(getApplication(), "BOOKSHELF", "merge_err:${e.javaClass.simpleName}")
            }
        }
    }

    fun getSuggestedBooksFor(examStage: String, subject: String, query: String = ""): List<String> {
        if (_examTarget.value == "YKS") {
            return SavedBookHelper.filterSuggestions(_savedBooks.value, examStage, subject, query)
        }
        val primaryStage = resolveBookStage(examStage, subject)
        val stageMatches = SavedBookHelper.filterSuggestions(_savedBooks.value, primaryStage, subject, query)
        val legacyMatches = if (primaryStage.isNotBlank()) {
            SavedBookHelper.filterSuggestions(_savedBooks.value, "", subject, query)
        } else {
            emptyList()
        }
        return (stageMatches + legacyMatches).distinct()
    }

    private fun backfillSavedBooksFromDatabase() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val db = AppDatabase.getDatabase(getApplication())
                val notes = db.dailyNoteDao().getAllNotesOnce()
                val current = SavedBookHelper.decodeList(prefs.savedBooksJson)
                val merged = SavedBookHelper.backfillFromNotes(current, notes, prefs.examTarget)
                if (merged.size != current.size) {
                    prefs.savedBooksJson = SavedBookHelper.encodeList(merged)
                    _savedBooks.value = merged
                }
            } catch (_: Exception) {
            }
        }
    }

    fun startLanDiscovery(mode: String = "TRANSFER") {
        lanDiscoveryJob?.cancel()
        lanSyncServerJob?.cancel()
        _discoveredPeers.value = emptyList()
        _isLanDiscoveryActive.value = true
        val brand = LocalSyncHelper.getDeviceBrandOnly()
        val model = LocalSyncHelper.getDeviceModelOnly()
        val deviceCode = prefs.deviceUniqueCode
        _deviceUniqueCode.value = deviceCode
        val role = _userRole.value

        lanDiscoveryJob = viewModelScope.launch {
            try {
                LocalSyncHelper.runLanDiscoverySession(
                    brand = brand,
                    username = "",
                    role = role,
                    mode = mode,
                    model = model,
                    deviceCode = deviceCode
                ) { peers ->
                    _discoveredPeers.value = peers
                }
            } finally {
                _isLanDiscoveryActive.value = false
            }
        }

        lanSyncServerJob = viewModelScope.launch {
            _isSyncListenerRunning.value = true
            try {
                LocalSyncHelper.runSyncServer(
                    context = getApplication(),
                    expectedPin = _syncKey.value,
                    loopContinuously = true,
                    onParentSnapshotSaved = {
                        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Main) {
                            refreshParentSnapshotFromPrefs()
                        }
                    },
                    onConfirmIncomingSync = { request ->
                        val isSavedAutoPeer = !request.isParentPush &&
                            _savedTransferDevices.value.any { it.ip.isNotBlank() && it.ip == request.senderIp }
                        if (isSavedAutoPeer && isIdleForAutoLanSync()) {
                            true
                        } else {
                            val deferred = CompletableDeferred<Boolean>()
                            withContext(Dispatchers.Main.immediate) {
                                incomingSyncDeferred?.complete(false)
                                incomingSyncDeferred = deferred
                                _pendingIncomingSync.value = request
                            }
                            val decision = withTimeoutOrNull(30_000L) {
                                deferred.await()
                            } ?: false
                            withContext(Dispatchers.Main.immediate) {
                                if (incomingSyncDeferred === deferred) {
                                    incomingSyncDeferred = null
                                    _pendingIncomingSync.value = null
                                }
                            }
                            decision
                        }
                    },
                    onStatus = { msg ->
                        _lanTransferStatus.value = msg
                        if (msg.contains("tamamlandı", ignoreCase = true) ||
                            msg.contains("Sync complete", ignoreCase = true)
                        ) {
                            viewModelScope.launch(kotlinx.coroutines.Dispatchers.Main) {
                                refreshPreferencesState()
                            }
                        }
                    }
                )
            } finally {
                _isSyncListenerRunning.value = false
            }
        }
    }

    fun stopLanDiscovery() {
        lanDiscoveryJob?.cancel()
        lanSyncServerJob?.cancel()
        lanDiscoveryJob = null
        lanSyncServerJob = null
        incomingSyncDeferred?.complete(false)
        incomingSyncDeferred = null
        _pendingIncomingSync.value = null
        _isLanDiscoveryActive.value = false
        _isSyncListenerRunning.value = false
    }

    fun clearLanTransferStatus() {
        _lanTransferStatus.value = ""
    }

    fun saveTransferDevice(peer: DiscoveredPeer) {
        val current = _savedTransferDevices.value.filterNot { it.id == peer.stableId }.toMutableList()
        current.add(
            0,
            SavedPeerDevice(
                id = peer.stableId,
                brand = peer.brand,
                model = peer.model,
                deviceCode = peer.deviceCode,
                username = peer.username,
                ip = peer.ip,
                port = peer.port,
                role = peer.role,
                lastSeenAt = System.currentTimeMillis()
            )
        )
        val trimmed = current.take(20)
        _savedTransferDevices.value = trimmed
        prefs.savedTransferDevicesJson = SavedPeerDevice.encodeList(trimmed)
        _toastEvent.value = t("device_saved_toast")
        evaluateAutoLanSyncState()
    }

    fun removeTransferDevice(id: String) {
        val updated = _savedTransferDevices.value.filterNot { it.id == id }
        _savedTransferDevices.value = updated
        prefs.savedTransferDevicesJson = SavedPeerDevice.encodeList(updated)
        _toastEvent.value = t("device_removed_toast")
        evaluateAutoLanSyncState()
    }

    fun saveParentDevice(peer: DiscoveredPeer) {
        val current = _savedParentDevices.value.filterNot { it.id == peer.stableId }.toMutableList()
        current.add(
            0,
            SavedPeerDevice(
                id = peer.stableId,
                brand = peer.brand,
                model = peer.model,
                deviceCode = peer.deviceCode,
                username = peer.username,
                ip = peer.ip,
                port = peer.port,
                role = peer.role,
                lastSeenAt = System.currentTimeMillis()
            )
        )
        val trimmed = current.take(20)
        _savedParentDevices.value = trimmed
        prefs.savedParentDevicesJson = SavedPeerDevice.encodeList(trimmed)
        _toastEvent.value = t("device_saved_toast")
    }

    fun removeParentDevice(id: String) {
        val updated = _savedParentDevices.value.filterNot { it.id == id }
        _savedParentDevices.value = updated
        prefs.savedParentDevicesJson = SavedPeerDevice.encodeList(updated)
        _toastEvent.value = t("device_removed_toast")
    }

    fun syncWithPeerAuto(ip: String, port: Int = LocalSyncHelper.DEFAULT_PORT, onDone: (String) -> Unit = {}) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Main) {
            LocalSyncHelper.connectAndSyncAutoPeer(
                context = getApplication(),
                hostIp = ip,
                port = port
            ) { status ->
                _lanTransferStatus.value = status
                onDone(status)
            }
            refreshPreferencesState()
        }
    }

    fun pushToParentPeer(
        ip: String,
        port: Int = LocalSyncHelper.DEFAULT_PORT,
        pinOrNull: String? = null,
        onDone: (String) -> Unit = {}
    ) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Main) {
            LocalSyncHelper.pushStudentSnapshotToParent(
                context = getApplication(),
                hostIp = ip,
                port = port,
                pinOrNull = pinOrNull
            ) { status ->
                _lanTransferStatus.value = status
                onDone(status)
            }
        }
    }

    fun setAgendaEditing(editing: Boolean) {
        _isAgendaEditing.value = editing
        evaluateAutoLanSyncState()
    }

    fun setAppForeground(foreground: Boolean) {
        _isAppForeground.value = foreground
        if (foreground) {
            evaluateAutoLanSyncState()
        } else {
            stopIdleAutoLanSyncLoop()
        }
    }

    fun isIdleForAutoLanSync(): Boolean {
        if (_userRole.value != UserPreferences.ROLE_STUDENT) return false
        if (_isAgendaEditing.value) return false
        if (_timerIsRunning.value || _timerIsPaused.value) return false
        if (_pomodoroState.value != PomodoroState.IDLE) return false
        if (_stopwatchIsRunning.value || _stopwatchElapsedMillis.value > 0L) return false
        if (_isLanDiscoveryActive.value || _isSyncListenerRunning.value) return false
        return true
    }

    fun scheduleInstantLanSync() {
        if (!prefs.hasCompletedLanSyncOnce && _savedTransferDevices.value.isEmpty()) return
        if (!_isAppForeground.value || _savedTransferDevices.value.isEmpty()) return
        if (!isIdleForAutoLanSync()) return
        instantLanSyncJob?.cancel()
        instantLanSyncJob = viewModelScope.launch {
            delay(1_500L)
            val appCtx = getApplication<Application>()
            if (!_isAppForeground.value || !isIdleForAutoLanSync() || !LocalSyncHelper.isConnectedToWifi(appCtx)) {
                return@launch
            }
            val peers = _savedTransferDevices.value.filter { it.ip.isNotBlank() && it.ip != "127.0.0.1" }
            var anySynced = false
            for (peer in peers) {
                if (!_isAppForeground.value || !isIdleForAutoLanSync()) break
                val ok = LocalSyncHelper.trySilentAutoSyncWithSavedPeer(
                    context = appCtx,
                    hostIp = peer.ip,
                    port = peer.port
                )
                if (ok) anySynced = true
            }
            if (anySynced) {
                refreshPreferencesState()
                ExamWidgetUpdater.updateAllWidgets(appCtx)
            }
        }
    }

    fun evaluateAutoLanSyncState() {
        val eligible = _isAppForeground.value &&
            _savedTransferDevices.value.isNotEmpty() &&
            isIdleForAutoLanSync()
        if (!eligible) {
            stopIdleAutoLanSyncLoop()
            return
        }
        if (autoLanSyncJob?.isActive == true) return
        autoLanSyncJob = viewModelScope.launch {
            delay(2_500L)
            while (_isAppForeground.value && _savedTransferDevices.value.isNotEmpty() && isIdleForAutoLanSync()) {
                val appCtx = getApplication<Application>()
                if (LocalSyncHelper.isConnectedToWifi(appCtx)) {
                    val peers = _savedTransferDevices.value.filter { it.ip.isNotBlank() && it.ip != "127.0.0.1" }
                    var anySynced = false
                    for (peer in peers) {
                        if (!_isAppForeground.value || !isIdleForAutoLanSync()) break
                        val ok = LocalSyncHelper.trySilentAutoSyncWithSavedPeer(
                            context = appCtx,
                            hostIp = peer.ip,
                            port = peer.port
                        )
                        if (ok) anySynced = true
                    }
                    if (anySynced) {
                        refreshPreferencesState()
                        ExamWidgetUpdater.updateAllWidgets(appCtx)
                    }
                }
                delay(30_000L)
            }
        }
    }

    private fun stopIdleAutoLanSyncLoop() {
        instantLanSyncJob?.cancel()
        instantLanSyncJob = null
        autoLanSyncJob?.cancel()
        autoLanSyncJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopIdleAutoLanSyncLoop()
        stopLanDiscovery()
        batterySaverReceiver?.let { receiver ->
            try {
                getApplication<Application>().unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
        }
        batterySaverReceiver = null
    }

    fun normalizeStageForTrack(
        stage: String,
        track: String = _userTrack.value,
        target: String = _examTarget.value,
        allowMixed: Boolean = false
    ): String {
        if (target != "YKS") return ""
        val trimmed = stage.trim()
        if (trimmed.isEmpty()) return ""
        if (allowMixed && trimmed.equals("KARISIK", ignoreCase = true)) return "KARISIK"
        val isDil = track.trim().equals("Dil", ignoreCase = true)
        return when {
            trimmed.equals("TYT", ignoreCase = true) -> "TYT"
            trimmed.equals("YDT", ignoreCase = true) -> if (isDil) "YDT" else "AYT"
            trimmed.equals("AYT", ignoreCase = true) -> if (isDil) "YDT" else "AYT"
            else -> ""
        }
    }

    private fun normalizeStagesAndSubjectsForProfile(
        track: String,
        target: String,
        ydtLang: String,
        forceDefaultSubject: Boolean = false
    ) {
        val pomoStage = if (forceDefaultSubject) "" else normalizeStageForTrack(_pomoExamStage.value, track, target, allowMixed = true)
        val timerStage = if (forceDefaultSubject) "" else normalizeStageForTrack(_timerExamStage.value, track, target, allowMixed = false)
        val swStage = if (forceDefaultSubject) "" else normalizeStageForTrack(_stopwatchExamStage.value, track, target, allowMixed = true)

        _pomoExamStage.value = pomoStage
        _timerExamStage.value = timerStage
        _stopwatchExamStage.value = swStage

        val pomoValid = getPomodoroSubjects(track, target, pomoStage.ifBlank { "TYT" }, ydtLang)
        if (pomoStage == "KARISIK") {
            _selectedSubject.value = "Karışık"
        } else if (forceDefaultSubject || (target == "YKS" && pomoStage.isBlank()) || _selectedSubject.value !in pomoValid) {
            _selectedSubject.value = ""
        }

        val timerValid = getSubjectsForTrackAndStage(track, target, timerStage.ifBlank { "TYT" }, ydtLang)
        if (forceDefaultSubject || (target == "YKS" && timerStage.isBlank()) || _branchMockSubject.value !in timerValid) {
            _branchMockSubject.value = ""
        }
        if (forceDefaultSubject || (target == "YKS" && timerStage.isBlank())) {
            _isDenemeMode.value = false
            _isFullDenemeMode.value = false
            _denemeType.value = ""
            _timerSubject.value = ""
        } else if (
            _timerSubject.value != "Branş Denemesi" &&
            _timerSubject.value != "TYT Denemesi" &&
            _timerSubject.value != "AYT Denemesi" &&
            _timerSubject.value != "YDT Denemesi" &&
            _timerSubject.value !in timerValid
        ) {
            _timerSubject.value = ""
        }

        val swValid = getSubjectsForTrackAndStage(track, target, swStage.ifBlank { "TYT" }, ydtLang)
        if (swStage == "KARISIK") {
            _stopwatchSubject.value = "Karışık"
        } else if (forceDefaultSubject || (target == "YKS" && swStage.isBlank()) || _stopwatchSubject.value !in swValid) {
            _stopwatchSubject.value = ""
        }
    }

    fun getSubjectsForTrackAndStage(
        track: String = _userTrack.value,
        target: String = _examTarget.value,
        stage: String = "TYT",
        ydtLang: String = _ydtLanguage.value
    ): List<String> {
        if (target == "LGS") {
            val allLgs = listOf(
                "LGS Türkçe",
                "LGS Paragraf",
                "LGS Matematik",
                "LGS Problem",
                "LGS Geometri",
                "LGS Fen Bilimleri",
                "LGS T.C. İnkılap Tarihi",
                "LGS Din Kültürü",
                "LGS İngilizce"
            )
            val normLgsStage = stage.trim().uppercase(Locale.forLanguageTag("tr"))
            return when (normLgsStage) {
                "SÖZEL", "SOZEL" -> allLgs.filter { !SavedBookHelper.isLgsNumericalSubject(it) }
                "SAYISAL" -> allLgs.filter { SavedBookHelper.isLgsNumericalSubject(it) }
                else -> allLgs
            }
        }
        if (target == "KPSS") {
            val allKpss = listOf(
                "KPSS Türkçe",
                "KPSS Paragraf",
                "KPSS Matematik",
                "KPSS Problem",
                "KPSS Geometri",
                "KPSS Tarih",
                "KPSS Coğrafya",
                "KPSS Vatandaşlık & Güncel Bilgiler",
                "KPSS Eğitim Bilimleri / Alan"
            )
            val normKpssStage = stage.trim().uppercase(Locale.forLanguageTag("tr"))
            return when (normKpssStage) {
                "GY-GK" -> allKpss.filter { !SavedBookHelper.isKpssAlanSubject(it) }
                "ALAN" -> allKpss.filter { SavedBookHelper.isKpssAlanSubject(it) }
                else -> allKpss
            }
        }
        val effectiveStage = normalizeStageForTrack(stage, track, target, allowMixed = true)
        if (effectiveStage == "KARISIK") {
            val secondStage = if (track.trim().equals("Dil", ignoreCase = true)) "YDT" else "AYT"
            return (getSubjectsForTrackAndStage(track, target, "TYT", ydtLang) +
                getSubjectsForTrackAndStage(track, target, secondStage, ydtLang)).distinct()
        }
        if (effectiveStage == "TYT") {
            // TYT (Common for all YKS tracks): Türkçe, Paragraf, Matematik, Problem, Geometri, Sosyal Bilimler, Fen Bilimleri
            return listOf(
                "TYT Türkçe",
                "Paragraf",
                "Matematik",
                "Problem",
                "Geometri",
                "Tarih",
                "Coğrafya",
                "Felsefe",
                "Din Kültürü",
                "Fizik",
                "Kimya",
                "Biyoloji"
            )
        }
        // AYT / YDT stage strictly filtered by student's track (Geometri only for Sayısal in AYT; Paragraf/Problem never in AYT)
        return when (track) {
            "Sayısal" -> listOf(
                "Matematik",
                "Geometri",
                "Fizik",
                "Kimya",
                "Biyoloji"
            )
            "Eşit Ağırlık" -> listOf(
                "Matematik",
                "Türk Dili ve Edebiyatı",
                "Tarih",
                "Coğrafya"
            )
            "Sözel" -> listOf(
                "Türk Dili ve Edebiyatı",
                "Tarih",
                "Coğrafya",
                "Felsefe Grubu",
                "Psikoloji",
                "Sosyoloji",
                "Mantık",
                "Din Kültürü"
            )
            "Dil" -> {
                val langName = ydtLang.trim().ifBlank { "İngilizce" }
                listOf(
                    "YDT $langName",
                    "Kelime",
                    "Okuma & Çeviri",
                    "Dil Bilgisi"
                )
            }
            else -> listOf(
                "Matematik",
                "Geometri",
                "Fizik",
                "Kimya",
                "Biyoloji"
            )
        }
    }

    fun getSubjectsForTrack(
        track: String = _userTrack.value,
        target: String = _examTarget.value,
        ydtLang: String = _ydtLanguage.value
    ): List<String> {
        if (target != "YKS") {
            return getSubjectsForTrackAndStage(track, target, "", ydtLang)
        }
        val secondStage = if (track.trim().equals("Dil", ignoreCase = true)) "YDT" else "AYT"
        return (getSubjectsForTrackAndStage(track, target, "TYT", ydtLang) +
            getSubjectsForTrackAndStage(track, target, secondStage, ydtLang)).distinct()
    }

    fun getPomodoroSubjects(
        track: String = _userTrack.value,
        target: String = _examTarget.value,
        stage: String = _pomoExamStage.value,
        ydtLang: String = _ydtLanguage.value
    ): List<String> {
        return getSubjectsForTrackAndStage(track, target, stage, ydtLang)
            .filter { !it.contains("Deneme", ignoreCase = true) }
    }

    fun getTimerSubjects(
        track: String = _userTrack.value,
        target: String = _examTarget.value,
        stage: String = _timerExamStage.value,
        ydtLang: String = _ydtLanguage.value
    ): List<String> {
        val baseList = getSubjectsForTrackAndStage(track, target, stage, ydtLang).toMutableList()
        baseList.add(0, "Branş Denemesi")
        return baseList
    }

    // Toast Notification Event
    private val _toastEvent = MutableStateFlow<String?>(null)
    val toastEvent: StateFlow<String?> = _toastEvent.asStateFlow()

    fun clearToastEvent() {
        _toastEvent.value = null
    }

    // Room Flows
    val allSessions: StateFlow<List<StudySession>> = repository.allSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todaySessions: StateFlow<List<StudySession>> = repository.getTodaySessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayTotalSeconds: StateFlow<Long?> = repository.getTodayTotalSeconds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val todayTotalPomodoros: StateFlow<Int?> = repository.getTodayTotalPomodoros()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val customTimers: StateFlow<List<CustomTimer>> = repository.allCustomTimers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ==========================================
    // 1. COUNTDOWNS & CUSTOM TIMERS (Zero per-second churn on MainDashboard)
    // ==========================================
    private val _countdownsExpanded = MutableStateFlow(false)
    val countdownsExpanded: StateFlow<Boolean> = _countdownsExpanded.asStateFlow()

    fun toggleCountdownsExpanded() {
        _countdownsExpanded.value = !_countdownsExpanded.value
    }

    private val _tytDaysRemaining = MutableStateFlow(computeDaysLeft(prefs.customTytExamDate))
    val tytDaysRemaining: StateFlow<Long> = _tytDaysRemaining.asStateFlow()

    private val _aytDaysRemaining = MutableStateFlow(computeDaysLeft(prefs.customAytExamDate))
    val aytDaysRemaining: StateFlow<Long> = _aytDaysRemaining.asStateFlow()

    private val _lgsDaysRemaining = MutableStateFlow(computeDaysLeft(prefs.customLgsExamDate))
    val lgsDaysRemaining: StateFlow<Long> = _lgsDaysRemaining.asStateFlow()

    private val _kpssDaysRemaining = MutableStateFlow(computeDaysLeft(prefs.customKpssExamDate))
    val kpssDaysRemaining: StateFlow<Long> = _kpssDaysRemaining.asStateFlow()

    private val _msuDaysRemaining = MutableStateFlow(computeDaysLeft(prefs.customMsuExamDate))
    val msuDaysRemaining: StateFlow<Long> = _msuDaysRemaining.asStateFlow()

    private val _tytCountdown = MutableStateFlow<YKSExamCountdown?>(null)
    val tytCountdown: StateFlow<YKSExamCountdown?> = _tytCountdown.asStateFlow()

    private val _aytCountdown = MutableStateFlow<YKSExamCountdown?>(null)
    val aytCountdown: StateFlow<YKSExamCountdown?> = _aytCountdown.asStateFlow()

    private val _lgsCountdown = MutableStateFlow<YKSExamCountdown?>(null)
    val lgsCountdown: StateFlow<YKSExamCountdown?> = _lgsCountdown.asStateFlow()

    private val _kpssCountdown = MutableStateFlow<YKSExamCountdown?>(null)
    val kpssCountdown: StateFlow<YKSExamCountdown?> = _kpssCountdown.asStateFlow()

    private val _msuCountdown = MutableStateFlow<YKSExamCountdown?>(null)
    val msuCountdown: StateFlow<YKSExamCountdown?> = _msuCountdown.asStateFlow()

    private fun observePersistentTimers() {
        viewModelScope.launch {
            ActiveTimerManager.snapshot.collect { snap ->
                syncUiWithSnapshot(snap)
            }
        }
    }

    private fun syncUiWithSnapshot(snap: ActiveTimerSnapshot) {
        val now = System.currentTimeMillis()

        // Stopwatch sync
        val sw = snap.stopwatch
        val swNormStage = normalizeStageForTrack(sw.examStage, allowMixed = true)
        _stopwatchSubject.value = if (swNormStage == "KARISIK") "Karışık" else sw.subject
        _stopwatchExamStage.value = swNormStage
        _stopwatchIsRunning.value = sw.isRunning
        _stopwatchElapsedMillis.value = if (!sw.isRunning && !sw.active) 0L else sw.currentElapsedMillis(now)
        _stopwatchLaps.value = sw.laps.map {
            StopwatchLap(it.lapNumber, it.lapTimeMillis, it.totalTimeMillis)
        }
        if (sw.isRunning) {
            ensureStopwatchUiLoop()
        } else {
            stopwatchJob?.cancel()
            stopwatchJob = null
        }
        if (!sw.isRunning && !sw.active && _focusLockedTarget.value == FocusModeTarget.STOPWATCH) {
            _focusLockedTarget.value = null
        }

        // Custom Timer sync
        val tm = snap.customTimer
        val tmNormStage = normalizeStageForTrack(tm.examStage)
        val isFullDeneme = tm.isDenemeMode && (
            tm.denemeType == "TYT Denemesi" ||
                tm.denemeType == "AYT Denemesi" ||
                tm.denemeType == "YDT Denemesi"
            )
        _timerSubject.value = when {
            isFullDeneme -> tm.denemeType
            tm.subject == "Deneme Sınavı" -> "Branş Denemesi"
            else -> tm.subject
        }
        _timerExamStage.value = tmNormStage
        _isDenemeMode.value = tm.isDenemeMode
        _isFullDenemeMode.value = isFullDeneme
        _denemeType.value = tm.denemeType
        if (tm.subject == "Branş Denemesi" && tm.denemeType.contains("Branş Denemesi - ")) {
            _branchMockSubject.value = tm.denemeType.substringAfter("Branş Denemesi - ").trim()
        } else if (!tm.isDenemeMode || isFullDeneme) {
            _branchMockSubject.value = ""
        }
        _timerDurationMinutes.value = tm.durationMinutes
        _timerTotalSeconds.value = tm.totalSec
        _timerRemainingSeconds.value = tm.currentRemainingSeconds(now)
        _timerIsRunning.value = tm.isRunning
        _timerIsPaused.value = tm.isPaused
        if (tm.isRunning) {
            ensureCustomTimerUiLoop()
        } else {
            customCountdownJob?.cancel()
            customCountdownJob = null
        }
        if (!tm.isRunning && !tm.isPaused && _focusLockedTarget.value == FocusModeTarget.TIMER) {
            _focusLockedTarget.value = null
        }

        // Pomodoro sync
        val pm = snap.pomodoro
        val pState = try {
            PomodoroState.valueOf(pm.stateName)
        } catch (_: Exception) {
            PomodoroState.IDLE
        }
        val pmNormStage = normalizeStageForTrack(pm.examStage, allowMixed = true)
        _selectedSubject.value = if (pmNormStage == "KARISIK") "Karışık" else pm.subject
        _pomoExamStage.value = pmNormStage
        _workDurationMinutes.value = pm.workMinutes
        _breakDurationMinutes.value = pm.breakMinutes
        _longBreakMinutes.value = pm.longBreakMinutes
        _pomodoroState.value = pState
        _pomoTotalSeconds.value = pm.totalSec
        _pomoRemainingSeconds.value = pm.currentRemainingSeconds(now)
        _currentSessionCompletedBlocks.value = pm.completedBlocks
        _currentSessionTotalWorkSeconds.value = pm.currentTotalWorkSeconds(now)
        if (pState == PomodoroState.WORKING || pState == PomodoroState.BREAKING) {
            ensurePomodoroUiLoop()
        } else {
            pomodoroJob?.cancel()
            pomodoroJob = null
        }
        if (pState != PomodoroState.WORKING &&
            pState != PomodoroState.WORK_PAUSED &&
            pState != PomodoroState.BREAKING &&
            pState != PomodoroState.BREAK_PAUSED &&
            _focusLockedTarget.value == FocusModeTarget.POMODORO
        ) {
            _focusLockedTarget.value = null
        }
    }

    fun refreshExamCountdowns() {
        val now = System.currentTimeMillis()
        val tytDate = Date(prefs.customTytExamDate)
        val aytDate = Date(prefs.customAytExamDate)
        val lgsDate = Date(prefs.customLgsExamDate)
        val kpssDate = Date(prefs.customKpssExamDate)
        val msuDate = Date(prefs.customMsuExamDate)

        _tytDaysRemaining.value = computeDaysLeft(tytDate.time, now)
        _aytDaysRemaining.value = computeDaysLeft(aytDate.time, now)
        _lgsDaysRemaining.value = computeDaysLeft(lgsDate.time, now)
        _kpssDaysRemaining.value = computeDaysLeft(kpssDate.time, now)
        _msuDaysRemaining.value = computeDaysLeft(msuDate.time, now)

        val isTr = _userLanguage.value.equals("TR", ignoreCase = true)
        _tytCountdown.value = calculateCountdown("TYT 2027", tytDate, now)
        _aytCountdown.value = calculateCountdown("AYT 2027", aytDate, now)
        _lgsCountdown.value = calculateCountdown(if (isTr) "LGS Sınavı 2027" else "LGS Exam 2027", lgsDate, now)
        _kpssCountdown.value = calculateCountdown(if (isTr) "KPSS Lisans 2027" else "KPSS Exam 2027", kpssDate, now)
        _msuCountdown.value = calculateCountdown(if (isTr) "MSÜ Sınavı 2027" else "MSÜ Exam 2027", msuDate, now)
    }

    private fun computeDaysLeft(targetMillis: Long, now: Long = System.currentTimeMillis()): Long {
        val diff = (targetMillis - now).coerceAtLeast(0L)
        return diff / (24L * 3600L * 1000L)
    }

    fun updateExamDate(target: String, timestamp: Long) {
        when (target) {
            "TYT" -> prefs.customTytExamDate = timestamp
            "AYT", "YDT" -> prefs.customAytExamDate = timestamp
            "LGS" -> prefs.customLgsExamDate = timestamp
            "KPSS" -> prefs.customKpssExamDate = timestamp
            "MSÜ" -> prefs.customMsuExamDate = timestamp
        }
        val rawParentPayload = prefs.parentSyncedPayloadJson
        if (prefs.userRole == UserPreferences.ROLE_PARENT && rawParentPayload.isNotBlank()) {
            try {
                val obj = org.json.JSONObject(rawParentPayload)
                when (target) {
                    "TYT" -> obj.put("customTytExamDate", timestamp)
                    "AYT" -> obj.put("customAytExamDate", timestamp)
                    "LGS" -> obj.put("customLgsExamDate", timestamp)
                    "KPSS" -> obj.put("customKpssExamDate", timestamp)
                    "MSÜ" -> obj.put("customMsuExamDate", timestamp)
                }
                prefs.parentSyncedPayloadJson = obj.toString()
                refreshParentSnapshotFromPrefs()
            } catch (_: Exception) {
            }
        }
        refreshExamCountdowns()
        ExamWidgetUpdater.updateAllWidgets(getApplication())
        AppActionLogger.logAction(getApplication(), "SETTINGS", "update_exam_date target=$target")
        _toastEvent.value = "$target ${t("toast_exam_date_updated")}"
    }

    private fun calculateCountdown(title: String, targetDate: Date, now: Long): YKSExamCountdown {
        val diffMillis = (targetDate.time - now).coerceAtLeast(0)
        val seconds = diffMillis / 1000
        val days = seconds / (24 * 3600)
        val hours = (seconds % (24 * 3600)) / 3600
        val minutes = (seconds % 3600) / 60
        val secs = seconds % 60

        return YKSExamCountdown(
            title = title,
            targetDate = targetDate,
            daysRemaining = days,
            hoursRemaining = hours,
            minutesRemaining = minutes,
            secondsRemaining = secs
        )
    }

    fun addCustomTimer(title: String, targetTimestamp: Long) {
        viewModelScope.launch {
            val timer = CustomTimer(title = title, targetTimestamp = targetTimestamp)
            clearTombstone(timerTombstoneKey(timer))
            repository.insertCustomTimer(timer)
            ExamWidgetUpdater.updateAllWidgets(getApplication())
            AppActionLogger.logAction(getApplication(), "CUSTOM_TIMER", "add")
            scheduleInstantLanSync()
        }
    }

    fun deleteCustomTimer(timer: CustomTimer) {
        viewModelScope.launch {
            recordTombstone(timerTombstoneKey(timer))
            repository.deleteCustomTimer(timer)
            ExamWidgetUpdater.updateAllWidgets(getApplication())
            AppActionLogger.logAction(getApplication(), "CUSTOM_TIMER", "delete")
            scheduleInstantLanSync()
        }
    }

    // ==========================================
    // 3. POMODORO TIMER LOGIC
    // ==========================================
    private val _selectedSubject = MutableStateFlow("")
    val selectedSubject: StateFlow<String> = _selectedSubject.asStateFlow()

    private val _pomoExamStage = MutableStateFlow("")
    val pomoExamStage: StateFlow<String> = _pomoExamStage.asStateFlow()

    private val _workDurationMinutes = MutableStateFlow(25)
    val workDurationMinutes: StateFlow<Int> = _workDurationMinutes.asStateFlow()

    private val _breakDurationMinutes = MutableStateFlow(5)
    val breakDurationMinutes: StateFlow<Int> = _breakDurationMinutes.asStateFlow()

    private val _pomodoroState = MutableStateFlow(PomodoroState.IDLE)
    val pomodoroState: StateFlow<PomodoroState> = _pomodoroState.asStateFlow()

    private val _pomoRemainingSeconds = MutableStateFlow(25 * 60)
    val pomoRemainingSeconds: StateFlow<Int> = _pomoRemainingSeconds.asStateFlow()

    private val _pomoTotalSeconds = MutableStateFlow(25 * 60)
    val pomoTotalSeconds: StateFlow<Int> = _pomoTotalSeconds.asStateFlow()

    private val _currentSessionCompletedBlocks = MutableStateFlow(0)
    val currentSessionCompletedBlocks: StateFlow<Int> = _currentSessionCompletedBlocks.asStateFlow()

    private val _currentSessionTotalWorkSeconds = MutableStateFlow(0L)
    val currentSessionTotalWorkSeconds: StateFlow<Long> = _currentSessionTotalWorkSeconds.asStateFlow()

    private var pomodoroJob: Job? = null

    fun selectSubject(subject: String) {
        _selectedSubject.value = subject
        ActiveTimerManager.updatePomodoroConfig(getApplication(), subject = subject)
    }

    fun selectPomoExamStage(stage: String) {
        val norm = normalizeStageForTrack(stage, allowMixed = true)
        _pomoExamStage.value = norm
        val nextSubject = if (norm == "KARISIK") {
            "Karışık"
        } else if (norm.isBlank() && _examTarget.value == "YKS") {
            ""
        } else {
            val valid = getPomodoroSubjects(_userTrack.value, _examTarget.value, norm)
            if (_selectedSubject.value in valid) _selectedSubject.value else ""
        }
        _selectedSubject.value = nextSubject
        ActiveTimerManager.updatePomodoroConfig(getApplication(), subject = nextSubject, examStage = norm)
    }

    private val _longBreakMinutes = MutableStateFlow(45)
    val longBreakMinutes: StateFlow<Int> = _longBreakMinutes.asStateFlow()

    fun setLongBreakMinutes(mins: Int) {
        val clamped = mins.coerceIn(15, 60)
        _longBreakMinutes.value = clamped
        ActiveTimerManager.updatePomodoroConfig(getApplication(), longBreakMinutes = clamped)
    }

    fun setWorkAndBreakFromSlider(workMinutes: Int) {
        val clampedWork = workMinutes.coerceIn(20, 60)
        _workDurationMinutes.value = clampedWork
        val autoBreak = when {
            clampedWork <= 20 -> 3
            clampedWork <= 25 -> 5
            clampedWork <= 30 -> 6
            clampedWork <= 35 -> 7
            clampedWork <= 40 -> 8
            clampedWork <= 50 -> 10
            else -> 15
        }
        _breakDurationMinutes.value = autoBreak
        ActiveTimerManager.updatePomodoroConfig(
            getApplication(),
            workMinutes = clampedWork,
            breakMinutes = autoBreak
        )

        if (_pomodoroState.value == PomodoroState.IDLE) {
            _pomoRemainingSeconds.value = clampedWork * 60
            _pomoTotalSeconds.value = clampedWork * 60
        }
    }

    fun setWorkDuration(minutes: Int) {
        setWorkAndBreakFromSlider(minutes)
    }

    fun setBreakDuration(minutes: Int) {
        val clamped = minutes.coerceIn(3, 30)
        if (_pomodoroState.value == PomodoroState.IDLE) {
            _breakDurationMinutes.value = clamped
            ActiveTimerManager.updatePomodoroConfig(getApplication(), breakMinutes = clamped)
        }
    }

    fun startPomodoroWork() {
        ActiveTimerManager.startPomodoroWork(
            context = getApplication(),
            subject = _selectedSubject.value,
            workMinutes = _workDurationMinutes.value,
            breakMinutes = _breakDurationMinutes.value,
            examStage = _pomoExamStage.value
        )
    }

    fun pausePomodoroWork() {
        ActiveTimerManager.pausePomodoro(getApplication(), incrementEmergency = false)
    }

    fun pausePomodoroBreak() {
        ActiveTimerManager.pausePomodoro(getApplication(), incrementEmergency = false)
    }

    fun resumePomodoroWork() {
        ActiveTimerManager.resumePomodoroWork(getApplication())
    }

    private fun ensurePomodoroUiLoop() {
        if (pomodoroJob?.isActive == true) return
        pomodoroJob = viewModelScope.launch {
            while (true) {
                val snap = ActiveTimerManager.checkAndHandleExpirations(getApplication())
                val pm = snap.pomodoro
                if (pm.stateName != "WORKING" && pm.stateName != "BREAKING") {
                    break
                }
                val now = System.currentTimeMillis()
                _pomoRemainingSeconds.value = pm.currentRemainingSeconds(now)
                _currentSessionTotalWorkSeconds.value = pm.currentTotalWorkSeconds(now)
                delay(500L)
            }
        }
    }

    fun startLongBreakPhase() {
        ActiveTimerManager.startPomodoroBreak(
            context = getApplication(),
            isLongBreak = true,
            durationMinutes = _longBreakMinutes.value
        )
    }

    fun startBreakPhase() {
        ActiveTimerManager.startPomodoroBreak(
            context = getApplication(),
            isLongBreak = false,
            durationMinutes = _breakDurationMinutes.value
        )
    }

    fun resumeBreakTimer() {
        ActiveTimerManager.resumePomodoroBreak(getApplication())
    }

    fun finishPomodoroEarly() {
        val snap = ActiveTimerManager.ensureInitialized(getApplication())
        val totalWorkSec = snap.pomodoro.currentTotalWorkSeconds()
        val blocksDone = snap.pomodoro.completedBlocks
        val subj = snap.pomodoro.subject
        val stage = snap.pomodoro.examStage

        viewModelScope.launch {
            if (totalWorkSec > 0) {
                val endMs = System.currentTimeMillis()
                val startMs = (endMs - totalWorkSec * 1000L).coerceAtLeast(1L)
                val session = StudySession(
                    subject = subj,
                    durationSeconds = totalWorkSec,
                    sessionType = "POMODORO",
                    blocksCompleted = blocksDone,
                    emergencyCount = 0,
                    examStage = stage
                )
                repository.insertSessionAcrossDays(session, startMs, endMs)
                ExamWidgetUpdater.updateAllWidgets(getApplication())
            }
            AppActionLogger.logAction(getApplication(), "POMODORO", "finish_early dur=${totalWorkSec}s")
            ActiveTimerManager.finishPomodoroToDailyStats(getApplication())
        }
    }

    fun dismissDailyStatsAndResetPomodoro() {
        ActiveTimerManager.resetPomodoro(getApplication())
    }

    // ==========================================
    // 3.5 SAYAÇ (ONE-TIME TIMER & BRANŞ DENEMESİ) LOGIC
    // ==========================================
    private val _timerSubject = MutableStateFlow("")
    val timerSubject: StateFlow<String> = _timerSubject.asStateFlow()

    private val _timerExamStage = MutableStateFlow("")
    val timerExamStage: StateFlow<String> = _timerExamStage.asStateFlow()

    private val _branchMockSubject = MutableStateFlow("")
    val branchMockSubject: StateFlow<String> = _branchMockSubject.asStateFlow()

    private val _isDenemeMode = MutableStateFlow(false)
    val isDenemeMode: StateFlow<Boolean> = _isDenemeMode.asStateFlow()

    private val _isFullDenemeMode = MutableStateFlow(false)
    val isFullDenemeMode: StateFlow<Boolean> = _isFullDenemeMode.asStateFlow()

    private val _denemeType = MutableStateFlow("")
    val denemeType: StateFlow<String> = _denemeType.asStateFlow()

    private val _timerDurationMinutes = MutableStateFlow(45)
    val timerDurationMinutes: StateFlow<Int> = _timerDurationMinutes.asStateFlow()

    private val _timerRemainingSeconds = MutableStateFlow(45 * 60)
    val timerRemainingSeconds: StateFlow<Int> = _timerRemainingSeconds.asStateFlow()

    private val _timerTotalSeconds = MutableStateFlow(45 * 60)
    val timerTotalSeconds: StateFlow<Int> = _timerTotalSeconds.asStateFlow()

    private val _timerIsRunning = MutableStateFlow(false)
    val timerIsRunning: StateFlow<Boolean> = _timerIsRunning.asStateFlow()

    private val _timerIsPaused = MutableStateFlow(false)
    val timerIsPaused: StateFlow<Boolean> = _timerIsPaused.asStateFlow()

    private var customCountdownJob: Job? = null

    private fun buildBranchDenemeLabel(stage: String, branchSubj: String): String {
        if (branchSubj.isBlank()) return ""
        return if (_examTarget.value == "YKS" && stage.isNotBlank()) {
            "$stage Branş Denemesi - $branchSubj"
        } else {
            "Branş Denemesi - $branchSubj"
        }
    }

    fun selectFullDenemeMode(kind: String) {
        if (_timerIsRunning.value) return
        val stage = normalizeStageForTrack(kind)
        val isTyt = stage == "TYT" || kind.equals("TYT", ignoreCase = true)
        val isYdt = stage == "YDT" || kind.equals("YDT", ignoreCase = true)
        val label = when {
            isTyt -> "TYT Denemesi"
            isYdt -> "YDT Denemesi"
            else -> "AYT Denemesi"
        }
        val fixedMinutes = when {
            isTyt -> 165
            isYdt -> 120
            else -> 180
        }
        val effectiveStage = if (isTyt) "TYT" else stage.ifBlank { "AYT" }
        _timerSubject.value = label
        _timerExamStage.value = effectiveStage
        _branchMockSubject.value = ""
        _isDenemeMode.value = true
        _isFullDenemeMode.value = true
        _denemeType.value = label
        _timerDurationMinutes.value = fixedMinutes
        _timerTotalSeconds.value = fixedMinutes * 60
        _timerRemainingSeconds.value = fixedMinutes * 60
        ActiveTimerManager.updateCustomTimerConfig(
            context = getApplication(),
            subject = label,
            isDenemeMode = true,
            denemeType = label,
            durationMinutes = fixedMinutes,
            examStage = effectiveStage
        )
    }

    fun selectTimerSubject(subject: String) {
        _timerSubject.value = subject
        _isFullDenemeMode.value = false
        if (subject == "Branş Denemesi" || subject == "Deneme Sınavı") {
            _timerSubject.value = "Branş Denemesi"
            _isDenemeMode.value = true
            val stage = normalizeStageForTrack(_timerExamStage.value)
            _timerExamStage.value = stage
            val validBranchSubjects = getSubjectsForTrackAndStage(_userTrack.value, _examTarget.value, stage.ifBlank { "TYT" })
            val chosenBranch = if (_branchMockSubject.value in validBranchSubjects) {
                _branchMockSubject.value
            } else {
                ""
            }
            _branchMockSubject.value = chosenBranch
            val clampedMinutes = _timerDurationMinutes.value.coerceIn(5, 90)
            if (_timerDurationMinutes.value != clampedMinutes) {
                _timerDurationMinutes.value = clampedMinutes
                if (!_timerIsRunning.value) {
                    _timerTotalSeconds.value = clampedMinutes * 60
                    _timerRemainingSeconds.value = clampedMinutes * 60
                }
            }
            val label = buildBranchDenemeLabel(stage, chosenBranch)
            _denemeType.value = label
            ActiveTimerManager.updateCustomTimerConfig(
                context = getApplication(),
                subject = "Branş Denemesi",
                isDenemeMode = true,
                denemeType = label,
                durationMinutes = clampedMinutes,
                examStage = stage
            )
        } else {
            _isDenemeMode.value = false
            _branchMockSubject.value = ""
            _denemeType.value = ""
            setCustomTimerDuration(_timerDurationMinutes.value)
        }
    }

    fun selectBranchMockSubject(branchSubject: String) {
        _timerSubject.value = "Branş Denemesi"
        _isDenemeMode.value = true
        _branchMockSubject.value = branchSubject
        _isFullDenemeMode.value = false
        val stage = normalizeStageForTrack(_timerExamStage.value)
        _timerExamStage.value = stage
        val clampedMinutes = _timerDurationMinutes.value.coerceIn(5, 90)
        val label = buildBranchDenemeLabel(stage, branchSubject)
        _denemeType.value = label
        ActiveTimerManager.updateCustomTimerConfig(
            context = getApplication(),
            subject = "Branş Denemesi",
            isDenemeMode = true,
            denemeType = label,
            durationMinutes = clampedMinutes,
            examStage = stage
        )
    }

    fun selectTimerExamStage(stage: String) {
        val norm = normalizeStageForTrack(stage)
        _timerExamStage.value = norm
        val valid = getSubjectsForTrackAndStage(_userTrack.value, _examTarget.value, norm.ifBlank { "TYT" })
        _branchMockSubject.value = ""
        _isFullDenemeMode.value = false
        if (_isDenemeMode.value || _timerSubject.value == "Branş Denemesi") {
            _isDenemeMode.value = true
            _timerSubject.value = "Branş Denemesi"
            _denemeType.value = ""
            val clampedMinutes = _timerDurationMinutes.value.coerceIn(5, 90)
            ActiveTimerManager.updateCustomTimerConfig(
                context = getApplication(),
                subject = "Branş Denemesi",
                isDenemeMode = true,
                denemeType = "",
                durationMinutes = clampedMinutes,
                examStage = norm
            )
        } else {
            val nextSubj = if (_timerSubject.value in valid) _timerSubject.value else ""
            _timerSubject.value = nextSubj
            _isDenemeMode.value = false
            _denemeType.value = ""
            ActiveTimerManager.updateCustomTimerConfig(
                context = getApplication(),
                subject = nextSubj,
                isDenemeMode = false,
                denemeType = "",
                durationMinutes = _timerDurationMinutes.value,
                examStage = norm
            )
        }
    }

    fun selectDenemeType(typeStr: String) {
        _isFullDenemeMode.value = false
        _denemeType.value = typeStr
        val clampedMinutes = _timerDurationMinutes.value.coerceIn(5, 90)
        if (_timerDurationMinutes.value != clampedMinutes) {
            _timerDurationMinutes.value = clampedMinutes
            if (!_timerIsRunning.value) {
                _timerTotalSeconds.value = clampedMinutes * 60
                _timerRemainingSeconds.value = clampedMinutes * 60
            }
        }
        ActiveTimerManager.updateCustomTimerConfig(
            context = getApplication(),
            subject = _timerSubject.value,
            isDenemeMode = true,
            denemeType = typeStr,
            durationMinutes = clampedMinutes,
            examStage = _timerExamStage.value
        )
    }

    fun setCustomTimerDuration(minutes: Int) {
        if (!_timerIsRunning.value && !_isFullDenemeMode.value) {
            val maxMin = if (_isDenemeMode.value) 90 else 240
            val clamped = minutes.coerceIn(5, maxMin)
            _timerDurationMinutes.value = clamped
            val totalSec = clamped * 60
            _timerTotalSeconds.value = totalSec
            _timerRemainingSeconds.value = totalSec
            ActiveTimerManager.updateCustomTimerConfig(
                context = getApplication(),
                subject = _timerSubject.value,
                isDenemeMode = _isDenemeMode.value,
                denemeType = _denemeType.value,
                durationMinutes = clamped,
                examStage = _timerExamStage.value
            )
        }
    }

    fun startCustomTimer() {
        ActiveTimerManager.startOrResumeCustomTimer(getApplication())
    }

    private fun ensureCustomTimerUiLoop() {
        if (customCountdownJob?.isActive == true) return
        customCountdownJob = viewModelScope.launch {
            while (true) {
                val snap = ActiveTimerManager.checkAndHandleExpirations(getApplication())
                val tm = snap.customTimer
                if (!tm.isRunning) break
                _timerRemainingSeconds.value = tm.currentRemainingSeconds()
                delay(500L)
            }
        }
    }

    fun pauseCustomTimer() {
        ActiveTimerManager.pauseCustomTimer(getApplication())
    }

    fun finishCustomTimerEarly() {
        val snap = ActiveTimerManager.ensureInitialized(getApplication())
        val tm = snap.customTimer
        val elapsedSec = (tm.totalSec - tm.currentRemainingSeconds()).coerceAtLeast(0)
        if (elapsedSec > 0) {
            viewModelScope.launch {
                val subjName = if (tm.isDenemeMode) tm.denemeType else tm.subject
                val sessType = if (tm.isDenemeMode) "DENEME" else "SAYAÇ"
                val endMs = System.currentTimeMillis()
                val startMs = (endMs - elapsedSec.toLong() * 1000L).coerceAtLeast(1L)
                repository.insertSessionAcrossDays(
                    session = StudySession(
                        subject = subjName,
                        durationSeconds = elapsedSec.toLong(),
                        sessionType = sessType,
                        blocksCompleted = 1,
                        emergencyCount = 0,
                        examStage = tm.examStage
                    ),
                    startEpochMs = startMs,
                    endEpochMs = endMs
                )
                ExamWidgetUpdater.updateAllWidgets(getApplication())
            }
        }
        AppActionLogger.logAction(getApplication(), "TIMER", "finish_early elapsed=${elapsedSec}s")
        ActiveTimerManager.resetCustomTimer(getApplication())
    }

    fun resetCustomTimer() {
        ActiveTimerManager.resetCustomTimer(getApplication())
    }

    // ==========================================
    // 4. KRONOMETRE (STOPWATCH) LOGIC
    // ==========================================
    private val _stopwatchSubject = MutableStateFlow("")
    val stopwatchSubject: StateFlow<String> = _stopwatchSubject.asStateFlow()

    private val _stopwatchExamStage = MutableStateFlow("")
    val stopwatchExamStage: StateFlow<String> = _stopwatchExamStage.asStateFlow()

    private val _stopwatchIsRunning = MutableStateFlow(false)
    val stopwatchIsRunning: StateFlow<Boolean> = _stopwatchIsRunning.asStateFlow()

    private val _stopwatchElapsedMillis = MutableStateFlow(0L)
    val stopwatchElapsedMillis: StateFlow<Long> = _stopwatchElapsedMillis.asStateFlow()

    private val _stopwatchLaps = MutableStateFlow<List<StopwatchLap>>(emptyList())
    val stopwatchLaps: StateFlow<List<StopwatchLap>> = _stopwatchLaps.asStateFlow()

    private var stopwatchJob: Job? = null

    fun setStopwatchSubject(subject: String) {
        _stopwatchSubject.value = subject
        ActiveTimerManager.setStopwatchSubject(getApplication(), subject)
    }

    fun setStopwatchExamStage(stage: String) {
        val norm = normalizeStageForTrack(stage, allowMixed = true)
        _stopwatchExamStage.value = norm
        val nextSubject = if (norm == "KARISIK") {
            "Karışık"
        } else if (norm.isBlank() && _examTarget.value == "YKS") {
            ""
        } else {
            val valid = getSubjectsForTrackAndStage(_userTrack.value, _examTarget.value, norm)
            if (_stopwatchSubject.value in valid) _stopwatchSubject.value else ""
        }
        _stopwatchSubject.value = nextSubject
        ActiveTimerManager.setStopwatchSubject(getApplication(), nextSubject)
        ActiveTimerManager.setStopwatchExamStage(getApplication(), norm)
    }

    fun startStopwatch() {
        ActiveTimerManager.startStopwatch(getApplication(), _stopwatchSubject.value)
    }

    private fun ensureStopwatchUiLoop() {
        if (stopwatchJob?.isActive == true) return
        stopwatchJob = viewModelScope.launch {
            ActiveTimerManager.ensureInitialized(getApplication())
            while (true) {
                val snap = ActiveTimerManager.snapshot.value
                if (!snap.stopwatch.isRunning) break
                _stopwatchElapsedMillis.value = snap.stopwatch.currentElapsedMillis()
                val loopDelayMs = if (_isBatterySaverEnabled.value) 50L else 20L
                delay(loopDelayMs)
            }
        }
    }

    fun pauseStopwatch() {
        ActiveTimerManager.pauseStopwatch(getApplication())
    }

    fun addStopwatchLap() {
        ActiveTimerManager.addStopwatchLap(getApplication())
    }

    fun updateStopwatchLap(lapNumber: Int, newLapTimeMillis: Long) {
        ActiveTimerManager.updateStopwatchLap(getApplication(), lapNumber, newLapTimeMillis)
        _toastEvent.value = t("sw_lap_updated_toast")
    }

    fun deleteStopwatchLap(lapNumber: Int) {
        ActiveTimerManager.deleteStopwatchLap(getApplication(), lapNumber)
        _toastEvent.value = t("sw_lap_deleted_toast")
    }

    fun requestOpenStopwatchSaveDialog() {
        val snap = ActiveTimerManager.ensureInitialized(getApplication())
        if (snap.stopwatch.isRunning) {
            ActiveTimerManager.pauseStopwatch(getApplication())
        }
        _openStopwatchSaveDialogTrigger.value += 1
    }

    fun consumeStopwatchSaveDialogRequest() {
        _openStopwatchSaveDialogTrigger.value = 0
    }

    fun stopAndSaveStopwatch(
        examStageOverride: String? = null,
        subjectOverride: String? = null,
        sourceBookOverride: String = "",
        publisherOverride: String = "",
        reviewTopicOverride: String = "",
        testCountOverride: Int = 0,
        questionCountOverride: Int = 0
    ) {
        val snap = ActiveTimerManager.ensureInitialized(getApplication())
        val durationSec = snap.stopwatch.currentElapsedMillis() / 1000L
        val subj = subjectOverride?.takeIf { it.isNotBlank() } ?: snap.stopwatch.subject
        val stage = examStageOverride ?: snap.stopwatch.examStage
        val cleanBook = sourceBookOverride.trim()
        val cleanPub = publisherOverride.trim()
        val cleanReview = reviewTopicOverride.trim()
        val combinedBook = SavedBookHelper.formatCombinedName(cleanPub, cleanBook)
        if (cleanBook.isNotEmpty() && subj.isNotBlank()) {
            rememberSourceBook(cleanBook, stage, subj, publisher = cleanPub)
        }
        stopwatchJob?.cancel()
        stopwatchJob = null
        _stopwatchIsRunning.value = false
        _stopwatchElapsedMillis.value = 0L
        _stopwatchLaps.value = emptyList()
        if (_focusLockedTarget.value == FocusModeTarget.STOPWATCH) {
            _focusLockedTarget.value = null
        }
        ActiveTimerManager.resetStopwatch(getApplication())

        val swEndMs = System.currentTimeMillis()
        val swStartMs = snap.stopwatch.startEpochMs.takeIf { it in 1 until swEndMs }
            ?: (swEndMs - durationSec * 1000L).coerceAtLeast(1L)
        val hasExtraDetails = testCountOverride > 0 || questionCountOverride > 0 || cleanReview.isNotEmpty()
        if (durationSec > 0 || hasExtraDetails) {
            val effSubj = subj.ifBlank { "Karışık" }
            val today = todayDateStr()
            viewModelScope.launch {
                if (durationSec > 0) {
                    val session = StudySession(
                        subject = effSubj,
                        durationSeconds = durationSec,
                        sessionType = "KRONOMETRE",
                        blocksCompleted = 1,
                        emergencyCount = 0,
                        examStage = stage
                    )
                    repository.insertSessionAcrossDays(session, swStartMs, swEndMs, sourceBook = combinedBook)
                }
                if (testCountOverride > 0 || questionCountOverride > 0) {
                    repository.appendAgendaBullet(
                        dateStr = today,
                        bullet = AgendaSubjectBullet(
                            subject = effSubj,
                            topic = cleanReview.ifBlank { combinedBook.ifBlank { effSubj } },
                            studyType = AgendaSubjectBullet.STUDY_TYPE_PRACTICE,
                            testCount = testCountOverride.coerceAtLeast(1),
                            examStage = stage,
                            sourceBook = combinedBook,
                            totalQuestions = questionCountOverride.coerceAtLeast(0)
                        )
                    )
                } else if (cleanReview.isNotEmpty()) {
                    repository.appendAgendaBullet(
                        dateStr = today,
                        bullet = AgendaSubjectBullet(
                            subject = effSubj,
                            topic = cleanReview,
                            studyType = AgendaSubjectBullet.STUDY_TYPE_REVIEW,
                            testCount = 0,
                            examStage = stage,
                            sourceBook = combinedBook
                        )
                    )
                }
                ExamWidgetUpdater.updateAllWidgets(getApplication())
                AppActionLogger.logAction(getApplication(), "STOPWATCH", "saved dur=${durationSec}s")
                _toastEvent.value = t("toast_stopwatch_saved")
            }
        }
    }

    fun stopAndSaveStopwatchSegments(
        segments: List<Pair<String, Long>>,
        examStageOverride: String,
        segmentBooks: List<String> = emptyList(),
        segmentPublishers: List<String> = emptyList(),
        reviewTopicOverride: String = "",
        testCountOverride: Int = 0,
        questionCountOverride: Int = 0
    ) {
        data class SwSegmentItem(
            val subject: String,
            val durationSec: Long,
            val bookName: String,
            val publisher: String
        ) {
            val combinedBook: String
                get() = SavedBookHelper.formatCombinedName(publisher, bookName)
        }

        val validPairs = segments.mapIndexedNotNull { idx, pair ->
            if (pair.second > 0L) {
                SwSegmentItem(
                    subject = pair.first,
                    durationSec = pair.second,
                    bookName = segmentBooks.getOrNull(idx)?.trim().orEmpty(),
                    publisher = segmentPublishers.getOrNull(idx)?.trim().orEmpty()
                )
            } else null
        }
        validPairs.forEach { seg ->
            if (seg.bookName.isNotEmpty() && seg.subject.isNotBlank()) {
                rememberSourceBook(seg.bookName, examStageOverride, seg.subject, publisher = seg.publisher)
            }
        }
        stopwatchJob?.cancel()
        stopwatchJob = null
        _stopwatchIsRunning.value = false
        _stopwatchElapsedMillis.value = 0L
        _stopwatchLaps.value = emptyList()
        if (_focusLockedTarget.value == FocusModeTarget.STOPWATCH) {
            _focusLockedTarget.value = null
        }
        ActiveTimerManager.resetStopwatch(getApplication())

        val cleanReview = reviewTopicOverride.trim()
        if (validPairs.isNotEmpty()) {
            val today = todayDateStr()
            viewModelScope.launch {
                val totalSegSec = validPairs.sumOf { it.durationSec }.coerceAtLeast(1L)
                val endTs = System.currentTimeMillis()
                var cursorStartMs = (endTs - totalSegSec * 1000L).coerceAtLeast(1L)
                withContext(Dispatchers.IO) {
                    validPairs.forEachIndexed { idx, seg ->
                        val segEndMs = if (idx == validPairs.lastIndex) endTs else (cursorStartMs + seg.durationSec * 1000L)
                        val session = StudySession(
                            subject = seg.subject.ifBlank { "Karışık" },
                            durationSeconds = seg.durationSec,
                            sessionType = "KRONOMETRE",
                            blocksCompleted = 1,
                            emergencyCount = 0,
                            timestamp = segEndMs,
                            examStage = examStageOverride
                        )
                        repository.insertSessionAcrossDays(session, cursorStartMs, segEndMs, sourceBook = seg.combinedBook)
                        cursorStartMs = segEndMs
                    }
                    val lastSeg = validPairs.last()
                    val effSubj = lastSeg.subject.ifBlank { "Karışık" }
                    if (testCountOverride > 0 || questionCountOverride > 0) {
                        repository.appendAgendaBullet(
                            dateStr = today,
                            bullet = AgendaSubjectBullet(
                                subject = effSubj,
                                topic = cleanReview.ifBlank { lastSeg.combinedBook.ifBlank { effSubj } },
                                studyType = AgendaSubjectBullet.STUDY_TYPE_PRACTICE,
                                testCount = testCountOverride.coerceAtLeast(1),
                                examStage = examStageOverride,
                                sourceBook = lastSeg.combinedBook,
                                totalQuestions = questionCountOverride.coerceAtLeast(0)
                            )
                        )
                    } else if (cleanReview.isNotEmpty()) {
                        repository.appendAgendaBullet(
                            dateStr = today,
                            bullet = AgendaSubjectBullet(
                                subject = effSubj,
                                topic = cleanReview,
                                studyType = AgendaSubjectBullet.STUDY_TYPE_REVIEW,
                                testCount = 0,
                                examStage = examStageOverride,
                                sourceBook = lastSeg.combinedBook
                            )
                        )
                    }
                }
                ExamWidgetUpdater.updateAllWidgets(getApplication())
                val totalDur = validPairs.sumOf { it.durationSec }
                AppActionLogger.logAction(getApplication(), "STOPWATCH", "saved_segments count=${validPairs.size} dur=${totalDur}s")
                _toastEvent.value = t("toast_stopwatch_saved")
            }
        }
    }

    fun resetStopwatch() {
        stopwatchJob?.cancel()
        stopwatchJob = null
        _stopwatchIsRunning.value = false
        _stopwatchElapsedMillis.value = 0L
        _stopwatchLaps.value = emptyList()
        if (_focusLockedTarget.value == FocusModeTarget.STOPWATCH) {
            _focusLockedTarget.value = null
        }
        ActiveTimerManager.resetStopwatch(getApplication())
    }

    // ==========================================
    // 5. AJANDAM (AGENDA & DAILY NOTES)
    // ==========================================
    val allNotes: StateFlow<List<DailyNote>> = repository.allNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboardStats: StateFlow<DashboardStats> = combine(allSessions, allNotes, _currentDayKey) { sessions, notes, _ ->
        StudyStatsCalculator.compute(
            sessions = sessions,
            notes = notes,
            firstUsageTimestampMillis = prefs.firstUsageTimestamp
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    val todayDashboardStats: StateFlow<DashboardStats> = combine(allSessions, allNotes, _currentDayKey) { sessions, notes, _ ->
        StudyStatsCalculator.computeToday(
            sessions = sessions,
            notes = notes
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    val weeklyDashboardStats: StateFlow<DashboardStats> = combine(allSessions, allNotes, _currentDayKey) { sessions, notes, _ ->
        StudyStatsCalculator.computeWeekly(
            sessions = sessions,
            notes = notes,
            firstUsageTimestampMillis = prefs.firstUsageTimestamp
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    val monthlyDashboardStats: StateFlow<DashboardStats> = combine(allSessions, allNotes, _currentDayKey) { sessions, notes, _ ->
        StudyStatsCalculator.computeMonthly(
            sessions = sessions,
            notes = notes,
            firstUsageTimestampMillis = prefs.firstUsageTimestamp
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    val pendingPeriodicReport: StateFlow<PeriodicReportSummary?> = combine(
        allSessions,
        allNotes,
        _isOnboarded,
        _userRole,
        combine(_lastReportedWeekKey, _lastReportedMonthKey) { w, m -> w to m }
    ) { sessions, notes, onboarded, role, keys ->
        if (!onboarded || role != UserPreferences.ROLE_STUDENT) {
            null
        } else {
            StudyReportEvaluator.evaluatePendingReport(
                sessions = sessions,
                notes = notes,
                lastReportedWeekKey = keys.first,
                lastReportedMonthKey = keys.second
            )
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun dismissPeriodicReport(report: PeriodicReportSummary) {
        if (report.periodType == PeriodReportType.WEEKLY) {
            prefs.lastReportedWeekKey = report.periodKey
            _lastReportedWeekKey.value = report.periodKey
        } else {
            prefs.lastReportedMonthKey = report.periodKey
            _lastReportedMonthKey.value = report.periodKey
        }
    }

    init {
        refreshExamCountdowns()
        observePersistentTimers()
        backfillSavedBooksFromDatabase()
    }

    fun getNoteForDate(dateStr: String): Flow<DailyNote?> = repository.getNoteForDate(dateStr)

    fun saveNoteForDate(dateStr: String, text: String, mood: String = "") {
        viewModelScope.launch {
            clearTombstone(SyncTombstoneHelper.noteKey(dateStr))
            repository.saveNote(
                dateStr = dateStr,
                text = text,
                mood = mood,
                studyDurationMinutes = null,
                subjectBullets = null
            )
            ExamWidgetUpdater.updateAllWidgets(getApplication())
            _toastEvent.value = t("toast_note_saved")
            scheduleInstantLanSync()
        }
    }

    fun saveAgendaEntry(
        dateStr: String,
        studyDurationMinutes: Int,
        subjectBullets: List<AgendaSubjectBullet>,
        noteText: String,
        mood: String = "",
        showToast: Boolean = true,
        isBulletAutoSave: Boolean = false
    ) {
        val todayStr = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (!isBulletAutoSave && dateStr == todayStr && (studyDurationMinutes > 0 || noteText.isNotBlank())) {
            prefs.lastManualAgendaSaveDateStr = todayStr
        }
        viewModelScope.launch {
            clearTombstone(SyncTombstoneHelper.noteKey(dateStr))
            var updatedBooks = _savedBooks.value
            var booksChanged = false
            subjectBullets.forEach { b ->
                if (b.sourceBook.isNotBlank() && b.subject.isNotBlank()) {
                    val stage = resolveBookStage(b.examStage, b.subject)
                    clearTombstone(SyncTombstoneHelper.bookKey(b.sourceBook, b.subject, stage))
                    updatedBooks = SavedBookHelper.upsertBook(updatedBooks, b.sourceBook, stage, b.subject)
                    booksChanged = true
                }
            }
            if (booksChanged) {
                _savedBooks.value = updatedBooks
                prefs.savedBooksJson = SavedBookHelper.encodeList(updatedBooks)
            }

            repository.saveAgendaEntry(
                dateStr = dateStr,
                studyDurationMinutes = studyDurationMinutes,
                subjectBullets = subjectBullets,
                noteText = noteText,
                mood = mood
            )
            ExamWidgetUpdater.updateAllWidgets(getApplication())
            AppActionLogger.logAction(getApplication(), "AGENDA", "save")
            if (showToast) {
                _toastEvent.value = if (isBulletAutoSave) t("agenda_auto_saved_toast") else t("agenda_saved_toast")
            }
            scheduleInstantLanSync()
        }
    }

    fun deleteNote(note: DailyNote) {
        if (note.dateStr == prefs.lastManualAgendaSaveDateStr) {
            prefs.lastManualAgendaSaveDateStr = ""
        }
        viewModelScope.launch {
            recordTombstone(SyncTombstoneHelper.noteKey(note.dateStr))
            repository.deleteNote(note)
            ExamWidgetUpdater.updateAllWidgets(getApplication())
            AppActionLogger.logAction(getApplication(), "AGENDA", "delete")
            scheduleInstantLanSync()
        }
    }

    fun updateOrMoveAgendaBullet(
        sourceDateStr: String,
        bulletIndex: Int,
        updatedBullet: AgendaSubjectBullet,
        targetDateStr: String = sourceDateStr
    ) {
        viewModelScope.launch {
            if (updatedBullet.sourceBook.isNotBlank() && updatedBullet.subject.isNotBlank()) {
                rememberSourceBook(updatedBullet.sourceBook, updatedBullet.examStage, updatedBullet.subject)
            }
            repository.updateOrMoveBullet(
                sourceDateStr = sourceDateStr,
                bulletIndex = bulletIndex,
                updatedBullet = updatedBullet,
                targetDateStr = targetDateStr
            )
            clearTombstone(SyncTombstoneHelper.noteKey(targetDateStr))
            ExamWidgetUpdater.updateAllWidgets(getApplication())
            AppActionLogger.logAction(
                getApplication(),
                "AGENDA",
                if (targetDateStr != sourceDateStr) "move_bullet" else "edit_bullet"
            )
            _toastEvent.value = if (targetDateStr != sourceDateStr) {
                t("agenda_move_success_toast")
            } else {
                t("agenda_record_updated_toast")
            }
            scheduleInstantLanSync()
        }
    }

    fun moveEntireAgendaDay(sourceDateStr: String, targetDateStr: String) {
        if (sourceDateStr == targetDateStr) return
        viewModelScope.launch {
            recordTombstone(SyncTombstoneHelper.noteKey(sourceDateStr))
            clearTombstone(SyncTombstoneHelper.noteKey(targetDateStr))
            repository.moveEntireDayToDate(sourceDateStr, targetDateStr)
            ExamWidgetUpdater.updateAllWidgets(getApplication())
            AppActionLogger.logAction(getApplication(), "AGENDA", "move_day")
            _toastEvent.value = t("agenda_move_success_toast")
            scheduleInstantLanSync()
        }
    }

    fun updateDayMetadata(
        dateStr: String,
        studyDurationMinutes: Int,
        noteText: String,
        mood: String
    ) {
        val todayStr = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (dateStr == todayStr && (studyDurationMinutes > 0 || noteText.isNotBlank())) {
            prefs.lastManualAgendaSaveDateStr = todayStr
        }
        viewModelScope.launch {
            clearTombstone(SyncTombstoneHelper.noteKey(dateStr))
            repository.updateDayNoteAndDuration(dateStr, studyDurationMinutes, noteText, mood)
            ExamWidgetUpdater.updateAllWidgets(getApplication())
            AppActionLogger.logAction(getApplication(), "AGENDA", "edit_day")
            _toastEvent.value = t("agenda_record_updated_toast")
            scheduleInstantLanSync()
        }
    }

    fun insertPastSession(
        subject: String,
        durationMinutes: Long,
        dateStr: String,
        sessionType: String = "KRONOMETRE"
    ) {
        viewModelScope.launch {
            val session = StudySession(
                subject = subject,
                durationSeconds = durationMinutes * 60,
                sessionType = sessionType,
                blocksCompleted = 1,
                dateFormatted = dateStr,
                timestamp = System.currentTimeMillis()
            )
            clearTombstone(sessionTombstoneKey(session))
            repository.insertSession(session)
            ExamWidgetUpdater.updateAllWidgets(getApplication())
            _toastEvent.value = t("toast_past_session_added")
            scheduleInstantLanSync()
        }
    }

    // ==========================================
    // 6. BACKUP & RESTORE / BUG REPORT / DATA MANAGEMENT
    // ==========================================
    suspend fun exportBackupJson(): String {
        val db = AppDatabase.getDatabase(getApplication())
        val freshSessions = db.studySessionDao().getAllSessionsOnce()
        val freshTimers = db.customTimerDao().getAllTimersOnce()
        val freshNotes = db.dailyNoteDao().getAllNotesOnce()
        return BackupHelper.createBackupJson(
            getApplication(),
            freshSessions,
            freshTimers,
            freshNotes
        )
    }

    suspend fun importBackupJson(jsonString: String): Boolean {
        val success = BackupHelper.restoreFromBackupJson(getApplication(), jsonString)
        if (success) {
            refreshPreferencesState()
            _isOnboarded.value = prefs.isOnboarded
        }
        return success
    }

    suspend fun generatePrivacySafeBugReport(): Pair<String, java.io.File?> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val ctx = getApplication<Application>()
        AppActionLogger.logAction(ctx, "REPORT", "generated")
        val text = AppActionLogger.buildPrivacySafeReport(ctx)
        val file = AppActionLogger.createReportFile(ctx, text)
        text to file
    }

    fun deleteSession(session: StudySession) {
        viewModelScope.launch {
            recordTombstone(sessionTombstoneKey(session))
            repository.deleteSession(session)
            ExamWidgetUpdater.updateAllWidgets(getApplication())
            scheduleInstantLanSync()
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            ActiveTimerManager.resetStopwatch(getApplication())
            ActiveTimerManager.resetCustomTimer(getApplication())
            ActiveTimerManager.resetPomodoro(getApplication())
            repository.clearAll()
            prefs.clear()
            _userName.value = ""
            _userTrack.value = "Sayısal"
            _examTarget.value = "YKS"
            _isOnboarded.value = false
            _privacyPolicyAccepted.value = false
            _selectedDashboardExamIndex.value = 0
            _selectedDashboardExamTitle.value = ""
            _selectedTimerHubTab.value = 0
            _selectedMainTab.value = 0
            _focusLockedTarget.value = null
            _lastReportedWeekKey.value = ""
            _lastReportedMonthKey.value = ""
            _includeBooksInSync.value = true
            _completedTutorials.value = emptySet()
            _todoTasks.value = emptyList()
            _weeklyPlans.value = emptyList()
            _isMotivationNotificationEnabled.value = false
            _motivationNotifHour.value = 6
            _motivationNotifMinute.value = 0
            _isAgendaReminderEnabled.value = false
            _agendaNotifHour.value = 22
            _agendaNotifMinute.value = 45
            _isTodayQuoteDemoted.value = false
            refreshExamCountdowns()
            ExamWidgetUpdater.updateAllWidgets(getApplication())
            AppActionLogger.logAction(getApplication(), "DATA", "clear_all")
        }
    }

    private fun formatTime(seconds: Int): String {
        val safeSec = seconds.coerceAtLeast(0)
        val m = safeSec / 60
        val s = safeSec % 60
        return String.format(Locale.US, "%02d:%02d", m, s)
    }
}
