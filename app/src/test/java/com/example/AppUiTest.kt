package com.example

import android.app.NotificationManager
import android.appwidget.AppWidgetManager
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.media.AudioManager
import android.os.Looper
import android.widget.Toast
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.swipeRight
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.model.AgendaSubjectBullet
import com.example.data.model.DailyNote
import com.example.data.model.PeriodReportType
import com.example.data.model.SavedBookEntry
import com.example.data.model.SavedBookHelper
import com.example.data.model.StudyReportEvaluator
import com.example.data.model.StudySession
import com.example.data.model.StudyStatsCalculator
import com.example.data.preferences.UserPreferences
import com.example.data.repository.StudyRepository
import com.example.service.DailyReminderReceiver
import com.example.ui.screens.computeFocusOverlayBrightness
import com.example.ui.viewmodel.PomodoroState
import com.example.ui.viewmodel.StudyViewModel
import com.example.util.ActiveTimerManager
import com.example.util.AppActionLogger
import com.example.util.BackupHelper
import com.example.util.LocalSyncHelper
import com.example.util.NotificationHelper
import com.example.util.StudyPdfReportData
import com.example.util.StudyPdfReportHelper
import com.example.util.TranslationHelper
import com.example.widget.AllExamsWidgetProvider
import com.example.widget.ExamCountdownWidgetProvider
import com.example.widget.ExamWidgetUpdater
import com.example.widget.StopwatchWidgetProvider
import com.example.widget.StudyStatsWidgetProvider
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUiTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @org.junit.Before
    fun resetGlobalSingletons() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ActiveTimerManager.resetStopwatch(context)
        ActiveTimerManager.resetCustomTimer(context)
        ActiveTimerManager.resetPomodoro(context)
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        Shadows.shadowOf(audioManager).setIsMusicActive(false)
        val db = AppDatabase.getDatabase(context)
        runBlocking {
            db.studySessionDao().clearAllSessions()
            db.dailyNoteDao().clearAllNotes()
            db.customTimerDao().clearAllTimers()
        }
        val prefs = UserPreferences(context)
        prefs.savedBooksJson = "[]"
        prefs.includeBooksInSync = true
        prefs.lastManualAgendaSaveDateStr = ""
        prefs.lastReportedWeekKey = ""
        prefs.lastReportedMonthKey = ""
        prefs.syncTombstonesJson = ""
        prefs.privacyPolicyAccepted = false
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        val appPrefs = UserPreferences(vm.getApplication())
        appPrefs.savedBooksJson = "[]"
        appPrefs.includeBooksInSync = true
        appPrefs.completedTutorialsJson = "[]"
        appPrefs.todoTasksJson = "[]"
        appPrefs.weeklyPlansJson = "[]"
        appPrefs.lastManualAgendaSaveDateStr = ""
        appPrefs.lastReportedWeekKey = ""
        appPrefs.lastReportedMonthKey = ""
        appPrefs.syncTombstonesJson = ""
        appPrefs.privacyPolicyAccepted = false
        composeTestRule.runOnUiThread {
            vm.refreshPreferencesState()
        }
    }

    private fun completeOnboarding(
        name: String = "Ali",
        track: String = "Sayısal",
        target: String = "YKS",
        markTutorialsSeen: Boolean = true
    ) {
        composeTestRule.runOnUiThread {
            val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
            if (markTutorialsSeen) {
                listOf(
                    "dashboard", "agenda_hub", "countdown", "pomodoro", "timers", "stopwatch", "focus_mode", "agenda",
                    "todo", "weekly_plan", "bookshelf", "stats", "settings", "backup"
                ).forEach { vm.markTutorialSeen(it) }
            }
            vm.clearFocusLock()
            vm.selectMainTab(0)
            vm.selectTimerHubTab(0)
            vm.saveUserProfile(name, track, target, role = UserPreferences.ROLE_STUDENT)
            vm.syncSystemLanguage()
        }
        composeTestRule.waitForIdle()
        if (composeTestRule.onAllNodes(hasTestTag("nav_tab_main")).fetchSemanticsNodes().isNotEmpty()) {
            composeTestRule.onNodeWithTag("nav_tab_main").performClick()
            composeTestRule.waitForIdle()
        }
    }

    private fun advancePastOnboardingStep0(scrollFirst: Boolean = false) {
        val nextBtn = composeTestRule.onNodeWithTag("onboarding_next_step_1")
        if (scrollFirst) nextBtn.performScrollTo()
        nextBtn.performClick()
        composeTestRule.waitForIdle()
        if (composeTestRule.onAllNodes(hasTestTag("privacy_consent_dialog")).fetchSemanticsNodes().isNotEmpty()) {
            composeTestRule.onNodeWithTag("privacy_accept_checkbox").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("privacy_confirm_btn").performClick()
            composeTestRule.waitForIdle()
        }
    }

    private fun openAgendaFromHub() {
        composeTestRule.onNodeWithTag("nav_tab_agenda").performClick()
        composeTestRule.waitForIdle()
        scrollVerticalListToTag("agenda_hub_card_agenda")
        composeTestRule.onNodeWithTag("agenda_hub_card_agenda").performClick()
        composeTestRule.waitForIdle()
    }

    private fun scrollVerticalListToTag(tag: String) {
        val scrollMatcher = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        val nodes = composeTestRule.onAllNodes(scrollMatcher).fetchSemanticsNodes()
        if (nodes.size <= 1) {
            composeTestRule.onNode(scrollMatcher).performScrollToNode(hasTestTag(tag))
        } else {
            val targetIdx = nodes.indexOfFirst {
                it.boundsInRoot.left in -10f..40f && it.boundsInRoot.width > 100f
            }.coerceAtLeast(0)
            composeTestRule.onAllNodes(scrollMatcher)[targetIdx].performScrollToNode(hasTestTag(tag))
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Başlayalım", appName)
    }

    @Test
    fun `main activity launches onboarding without crashing`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        UserPreferences(context).clear()
        composeTestRule.waitForIdle()
    }

    @Test
    fun `countdown formatter uses safak only for msu and gun kaldi for all other exams`() {
        assertEquals("Şafak 119", ExamWidgetUpdater.formatCountdownText("MSÜ 2027", 119L, isTr = true))
        assertEquals("211 gün kaldı", ExamWidgetUpdater.formatCountdownText("YKS (TYT) 2027", 211L, isTr = true))
        assertEquals("212 gün kaldı", ExamWidgetUpdater.formatCountdownText("YKS (AYT) 2027", 212L, isTr = true))
        assertEquals("198 gün kaldı", ExamWidgetUpdater.formatCountdownText("LGS 2027", 198L, isTr = true))
        assertEquals("240 gün kaldı", ExamWidgetUpdater.formatCountdownText("KPSS Lisans 2027", 240L, isTr = true))
        assertEquals("30 gün kaldı", ExamWidgetUpdater.formatCountdownText("Deneme", 30L, isTr = true))
        assertEquals("211 days left", ExamWidgetUpdater.formatCountdownText("YKS (TYT) 2027", 211L, isTr = false))
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `home tab is named Ana Sayfa and compact agenda and stats subtitle visibility behave properly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        runBlocking {
            val db = AppDatabase.getDatabase(context)
            db.studySessionDao().clearAllSessions()
            db.dailyNoteDao().clearAllNotes()
        }
        completeOnboarding("Ali", "Sayısal", "YKS")

        assertEquals("Ana Sayfa", TranslationHelper.getTranslation("tab_main", "TR"))
        composeTestRule.onNodeWithTag("nav_tab_main").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("Ana Sayfa").fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("nav_tab_main").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_tooltip_main").assertIsDisplayed()
        composeTestRule.onNodeWithText("Ana Sayfa").assertIsDisplayed()

        scrollVerticalListToTag("dashboard_stats_card")
        composeTestRule.onNodeWithTag("dashboard_stats_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Tüm zamanlayıcı ve ajanda kayıtlarından hesaplanır").assertIsDisplayed()

        // Navigate to Ajanda hub tab and verify Ajandam card is clean and opens Agenda screen
        composeTestRule.onNodeWithTag("nav_tab_agenda").performClick()
        composeTestRule.waitForIdle()
        scrollVerticalListToTag("agenda_hub_card_agenda")
        composeTestRule.onNodeWithTag("agenda_hub_card_agenda").assertIsDisplayed()
        val agendaCardText = composeTestRule.onNodeWithTag("agenda_hub_card_agenda")
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .joinToString(" ")
        assertTrue(agendaCardText.contains("Ajandam"))
        assertFalse(agendaCardText.contains("Henüz ekleme yapılmadı"))
        assertFalse(agendaCardText.contains("Tarih seç", ignoreCase = true))
        assertFalse(agendaCardText.contains("Soru çözümü", ignoreCase = true))
        assertFalse(agendaCardText.contains("Tekrar", ignoreCase = true))

        // Open Agenda and verify Kayıtlı Günler is collapsed behind toggle arrow until clicked
        composeTestRule.onNodeWithTag("agenda_hub_card_agenda").performClick()
        composeTestRule.waitForIdle()
        scrollVerticalListToTag("agenda_recent_toggle")
        composeTestRule.onNodeWithTag("agenda_recent_toggle").assertIsDisplayed()
        val collapsedEmptyNodes = composeTestRule.onAllNodesWithText("Henüz kayıtlı bir ajanda günü bulunmuyor.").fetchSemanticsNodes().size
        assertEquals(0, collapsedEmptyNodes)

        composeTestRule.onNodeWithTag("agenda_recent_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Henüz kayıtlı bir ajanda günü bulunmuyor.").assertIsDisplayed()
    }

    @Test
    fun `paused stopwatch renders visible delete trash button next to save`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        completeOnboarding("Test", "Sayısal", "YKS")

        ActiveTimerManager.startStopwatch(context, "Matematik")
        ActiveTimerManager.pauseStopwatch(context)

        composeTestRule.onNodeWithTag("nav_tab_stopwatch").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_save_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("stopwatch_delete_btn").assertIsDisplayed()

        ActiveTimerManager.resetStopwatch(context)
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `pomodoro starts directly without silent mode warning dialog`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ActiveTimerManager.resetPomodoro(context)
        completeOnboarding("Zeynep", "Eşit Ağırlık", "YKS")

        composeTestRule.onNodeWithTag("nav_tab_pomodoro").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pomo_start_btn").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("pomo_stage_KARISIK").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pomo_start_btn").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()

        assertEquals(0, composeTestRule.onAllNodesWithText("sessiz", substring = true, ignoreCase = true).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("silent", substring = true, ignoreCase = true).fetchSemanticsNodes().size)
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        assertEquals(PomodoroState.WORKING, vm.pomodoroState.value)

        ActiveTimerManager.resetPomodoro(context)
    }

    @Test
    fun `repository insertSession auto-records into agenda without overwriting existing note or double counting`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = StudyRepository(db.studySessionDao(), db.customTimerDao(), db.dailyNoteDao())
            val dateStr = "2026-10-15"

            repo.saveAgendaEntry(
                dateStr = dateStr,
                studyDurationMinutes = 10,
                subjectBullets = listOf(
                    AgendaSubjectBullet(
                        subject = "Matematik",
                        topic = "Türev",
                        studyType = AgendaSubjectBullet.STUDY_TYPE_PRACTICE,
                        testCount = 4
                    )
                ),
                noteText = "Bugün verimli geçti.",
                mood = "😀"
            )

            val sessionTs = 1760526000000L
            repo.insertSession(
                StudySession(
                    subject = "Fizik",
                    durationSeconds = 1500L,
                    sessionType = "POMODORO",
                    blocksCompleted = 1,
                    timestamp = sessionTs,
                    dateFormatted = dateStr
                )
            )

            val note = db.dailyNoteDao().getNoteForDateOnce(dateStr)
            assertNotNull(note)
            assertEquals("Bugün verimli geçti.", note!!.noteText)
            assertEquals(25, note.studyDurationMinutes)
            val bullets = note.getSubjectBullets()
            assertEquals(2, bullets.size)
            assertEquals(AgendaSubjectBullet.STUDY_TYPE_PRACTICE, bullets[0].studyType)
            assertEquals(4, bullets[0].testCount)
            assertEquals(AgendaSubjectBullet.STUDY_TYPE_TIMER, bullets[1].studyType)
            assertEquals("Fizik", bullets[1].subject)

            StudyRepository.appendSessionToAgenda(
                db.studySessionDao(),
                db.dailyNoteDao(),
                StudySession(
                    subject = "Fizik",
                    durationSeconds = 1500L,
                    sessionType = "POMODORO",
                    blocksCompleted = 1,
                    timestamp = sessionTs,
                    dateFormatted = dateStr
                )
            )
            val afterDup = db.dailyNoteDao().getNoteForDateOnce(dateStr)!!
            assertEquals(2, afterDup.getSubjectBullets().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `legacy backup restores cleanly and backfills agenda while v5 roundtrip preserves practice testCount`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        db.studySessionDao().clearAllSessions()
        db.customTimerDao().clearAllTimers()
        db.dailyNoteDao().clearAllNotes()
        UserPreferences(context).clear()

        val legacyJson = """
            {
              "version": 1,
              "userName": "AyseLegacy",
              "userTrack": "Sayısal",
              "sessions": [
                {
                  "subject": "Kimya",
                  "durationSeconds": 1800,
                  "sessionType": "KRONOMETRE",
                  "timestamp": 1760526000000
                }
              ],
              "dailyNotes": [
                {
                  "dateStr": "2026-10-14",
                  "noteText": "Eski not",
                  "studyDurationMinutes": 45,
                  "subjectBulletsJson": "[{\"subject\":\"Biyoloji\",\"note\":\"Hücre Bölünmesi\"}]"
                }
              ]
            }
        """.trimIndent()

        val legacyOk = BackupHelper.restoreFromBackupJson(context, legacyJson)
        assertTrue(legacyOk)
        assertEquals("AyseLegacy", UserPreferences(context).userName)

        val restoredSessions = db.studySessionDao().getAllSessionsOnce()
        assertEquals(1, restoredSessions.size)
        assertTrue(restoredSessions[0].dateFormatted.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))

        val restoredLegacyNote = db.dailyNoteDao().getNoteForDateOnce("2026-10-14")
        assertNotNull(restoredLegacyNote)
        val legacyBullets = restoredLegacyNote!!.getSubjectBullets()
        assertEquals(1, legacyBullets.size)
        assertEquals("Hücre Bölünmesi", legacyBullets[0].topic)
        assertEquals(AgendaSubjectBullet.STUDY_TYPE_LEGACY, legacyBullets[0].studyType)

        val backfilledNote = db.dailyNoteDao().getNoteForDateOnce(restoredSessions[0].dateFormatted)
        assertNotNull(backfilledNote)
        assertEquals(30, backfilledNote!!.studyDurationMinutes)
        assertTrue(backfilledNote.getSubjectBullets().any { it.subject == "Kimya" && it.studyType == AgendaSubjectBullet.STUDY_TYPE_TIMER })

        val v5Note = DailyNote(
            dateStr = "2026-10-16",
            noteText = "v5 kontrolü",
            mood = "🔥",
            studyDurationMinutes = 90,
            subjectBulletsJson = DailyNote.encodeBullets(
                listOf(
                    AgendaSubjectBullet("Matematik", "İntegral", AgendaSubjectBullet.STUDY_TYPE_PRACTICE, testCount = 5),
                    AgendaSubjectBullet("Türkçe", "Paragraf", AgendaSubjectBullet.STUDY_TYPE_REVIEW, testCount = 0)
                )
            )
        )
        db.dailyNoteDao().insertOrUpdateNote(v5Note)

        val exportedJson = BackupHelper.createBackupJson(
            context,
            db.studySessionDao().getAllSessionsOnce(),
            db.customTimerDao().getAllTimersOnce(),
            db.dailyNoteDao().getAllNotesOnce()
        )

        db.studySessionDao().clearAllSessions()
        db.customTimerDao().clearAllTimers()
        db.dailyNoteDao().clearAllNotes()

        assertTrue(BackupHelper.restoreFromBackupJson(context, exportedJson))
        val reimportedV5 = db.dailyNoteDao().getNoteForDateOnce("2026-10-16")
        assertNotNull(reimportedV5)
        val reBullets = reimportedV5!!.getSubjectBullets()
        assertEquals(2, reBullets.size)
        assertEquals("İntegral", reBullets[0].topic)
        assertEquals(AgendaSubjectBullet.STUDY_TYPE_PRACTICE, reBullets[0].studyType)
        assertEquals(5, reBullets[0].testCount)
        assertEquals(AgendaSubjectBullet.STUDY_TYPE_REVIEW, reBullets[1].studyType)

        val widgetStats = ExamWidgetUpdater.loadStudyStats(context)
        assertTrue(widgetStats.totalTestsSolved >= 5)
        assertTrue(widgetStats.totalAllTimeMinutes >= 90)
    }

    @Test
    fun `privacy safe bug report hides user data and internal architecture`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = UserPreferences(context)
        prefs.userName = "GizliKullaniciAdi123"
        prefs.syncKey = "9876"

        AppActionLogger.logAction(context, "NAV", "agenda")
        AppActionLogger.logAction(context, "POMODORO", "start_work:Matematik")
        AppActionLogger.logError(context, "TIMER", "CustomSecretException")

        val report = AppActionLogger.buildPrivacySafeReport(context)
        assertTrue(report.contains("BEGIN ENCRYPTED DIAGNOSTIC PACKET"))
        assertTrue(report.contains("Android"))
        assertTrue(report.contains("GNU GPLv3"))
        assertFalse(report.contains("DIAG_TOKEN_V1"))
        assertFalse(report.contains("Kişisel veriler"))
        assertFalse(report.contains("GizliKullaniciAdi123"))
        assertFalse(report.contains("9876"))
        assertFalse(report.contains("Matematik"))
        assertFalse(report.contains("AgendaScreen"))
        assertFalse(report.contains("PomodoroScreen"))
        assertFalse(report.contains("com.example"))
        assertFalse(report.contains("CustomSecretException"))
    }

    @Test
    fun `subjects separate paragraf problem and geometri across tracks`() {
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        listOf("Sayısal", "Eşit Ağırlık", "Sözel", "Dil").forEach { track ->
            val subjects = vm.getSubjectsForTrack(track, "YKS")
            assertTrue("Missing TYT Türkçe in $track", subjects.contains("TYT Türkçe"))
            assertTrue("Missing Paragraf in $track", subjects.contains("Paragraf"))
            assertTrue("Missing Matematik in $track", subjects.contains("Matematik"))
            assertTrue("Missing Problem in $track", subjects.contains("Problem"))
            assertTrue("Missing Geometri in $track", subjects.contains("Geometri"))
        }
    }

    @Test
    fun `practice automatically counts as reviewed and deneme calculates net accurately`() {
        val practice = AgendaSubjectBullet(
            subject = "Paragraf",
            topic = "Anlatım Bozuklukları",
            studyType = AgendaSubjectBullet.STUDY_TYPE_PRACTICE,
            testCount = 3,
            examStage = "TYT",
            sourceBook = "Bilgi Sarmal"
        )
        val deneme = AgendaSubjectBullet(
            subject = "Matematik",
            topic = "TYT Genel",
            studyType = AgendaSubjectBullet.STUDY_TYPE_DENEME,
            examStage = "TYT",
            trialType = "TYT",
            totalQuestions = 120,
            correctCount = 96,
            wrongCount = 12
        )
        assertEquals(12, deneme.blankCount)
        assertEquals(93.0, deneme.computeNet(), 0.001)

        val stats = com.example.data.model.StudyStatsCalculator.compute(
            sessions = emptyList(),
            notes = listOf(
                DailyNote(
                    dateStr = "2026-10-20",
                    noteText = "",
                    studyDurationMinutes = 120,
                    subjectBulletsJson = DailyNote.encodeBullets(listOf(practice, deneme))
                )
            )
        )
        assertEquals(3, stats.totalTestsSolved)
        assertEquals(1, stats.totalTopicsReviewed)
        assertEquals(1, stats.totalDenemesSolved)
    }

    @Test
    fun `editing and moving bullet or entire day merges cleanly without overwriting target date`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = StudyRepository(db.studySessionDao(), db.customTimerDao(), db.dailyNoteDao())
            val sourceDate = "2026-11-01"
            val targetDate = "2026-11-02"
            val sessionTs = 1762000000000L

            repo.saveAgendaEntry(
                dateStr = targetDate,
                studyDurationMinutes = 40,
                subjectBullets = listOf(
                    AgendaSubjectBullet(
                        subject = "Geometri",
                        topic = "Üçgenler",
                        studyType = AgendaSubjectBullet.STUDY_TYPE_REVIEW,
                        examStage = "TYT"
                    )
                ),
                noteText = "Hedef gün notu",
                mood = ""
            )

            repo.insertSession(
                StudySession(
                    subject = "Problem",
                    durationSeconds = 1800L,
                    sessionType = "KRONOMETRE",
                    blocksCompleted = 1,
                    timestamp = sessionTs,
                    dateFormatted = sourceDate,
                    examStage = "TYT"
                )
            )

            val sourceNoteBefore = db.dailyNoteDao().getNoteForDateOnce(sourceDate)!!
            val sourceBullets = sourceNoteBefore.getSubjectBullets()
            assertEquals(1, sourceBullets.size)

            // Edit source bullet in detail AND move it to targetDate
            val editedAndMoved = sourceBullets[0].copy(
                topic = "Yaş Problemleri",
                examStage = "AYT",
                sourceBook = "Acil Problemler"
            )
            repo.updateOrMoveBullet(
                sourceDateStr = sourceDate,
                bulletIndex = 0,
                updatedBullet = editedAndMoved,
                targetDateStr = targetDate
            )

            val mergedTarget = db.dailyNoteDao().getNoteForDateOnce(targetDate)!!
            assertEquals("Hedef gün notu", mergedTarget.noteText)
            val targetBullets = mergedTarget.getSubjectBullets()
            assertEquals(2, targetBullets.size)
            assertTrue(targetBullets.any { it.subject == "Geometri" && it.topic == "Üçgenler" })
            assertTrue(targetBullets.any { it.topic == "Yaş Problemleri" && it.examStage == "AYT" && it.sourceBook == "Acil Problemler" })

            val movedSession = db.studySessionDao().getAllSessionsOnce().first { it.timestamp == sessionTs }
            assertEquals(targetDate, movedSession.dateFormatted)
            assertEquals("AYT", movedSession.examStage)

            // Also test moving entire day cleanly merges into another existing day
            val dayA = "2026-11-05"
            val dayB = "2026-11-06"
            repo.saveAgendaEntry(
                dateStr = dayA,
                studyDurationMinutes = 50,
                subjectBullets = listOf(
                    AgendaSubjectBullet("Fizik", "Optik", AgendaSubjectBullet.STUDY_TYPE_PRACTICE, testCount = 2, examStage = "TYT")
                ),
                noteText = "Gün A notu",
                mood = ""
            )
            repo.saveAgendaEntry(
                dateStr = dayB,
                studyDurationMinutes = 30,
                subjectBullets = listOf(
                    AgendaSubjectBullet("Kimya", "Gazlar", AgendaSubjectBullet.STUDY_TYPE_REVIEW, examStage = "AYT")
                ),
                noteText = "Gün B notu",
                mood = ""
            )
            repo.moveEntireDayToDate(dayA, dayB)

            val afterDayMerge = db.dailyNoteDao().getNoteForDateOnce(dayB)!!
            assertEquals(80, afterDayMerge.studyDurationMinutes)
            assertTrue(afterDayMerge.noteText.contains("Gün B notu"))
            assertTrue(afterDayMerge.noteText.contains("Gün A notu"))
            assertEquals(2, afterDayMerge.getSubjectBullets().size)
            assertEquals(null, db.dailyNoteDao().getNoteForDateOnce(dayA))
        } finally {
            db.close()
        }
    }

    @Test
    fun `backup v6 roundtrip preserves examStage sourceBook and deneme metrics`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        db.studySessionDao().clearAllSessions()
        db.customTimerDao().clearAllTimers()
        db.dailyNoteDao().clearAllNotes()

        db.dailyNoteDao().insertOrUpdateNote(
            DailyNote(
                dateStr = "2026-11-10",
                noteText = "Deneme ve kaynak testi",
                studyDurationMinutes = 165,
                subjectBulletsJson = DailyNote.encodeBullets(
                    listOf(
                        AgendaSubjectBullet(
                            subject = "Matematik",
                            topic = "TYT Denemesi",
                            studyType = AgendaSubjectBullet.STUDY_TYPE_DENEME,
                            examStage = "TYT",
                            trialType = "TYT",
                            totalQuestions = 120,
                            correctCount = 100,
                            wrongCount = 8
                        ),
                        AgendaSubjectBullet(
                            subject = "Geometri",
                            topic = "Çember",
                            studyType = AgendaSubjectBullet.STUDY_TYPE_PRACTICE,
                            testCount = 3,
                            examStage = "AYT",
                            sourceBook = "Orijinal Geometri"
                        )
                    )
                )
            )
        )

        val json = BackupHelper.createBackupJson(
            context,
            db.studySessionDao().getAllSessionsOnce(),
            db.customTimerDao().getAllTimersOnce(),
            db.dailyNoteDao().getAllNotesOnce()
        )
        db.dailyNoteDao().clearAllNotes()

        assertTrue(BackupHelper.restoreFromBackupJson(context, json))
        val restored = db.dailyNoteDao().getNoteForDateOnce("2026-11-10")!!
        val bullets = restored.getSubjectBullets()
        assertEquals(2, bullets.size)
        assertEquals("TYT", bullets[0].examStage)
        assertEquals(AgendaSubjectBullet.STUDY_TYPE_DENEME, bullets[0].studyType)
        assertEquals(120, bullets[0].totalQuestions)
        assertEquals(100, bullets[0].correctCount)
        assertEquals(8, bullets[0].wrongCount)
        assertEquals("AYT", bullets[1].examStage)
        assertEquals("Orijinal Geometri", bullets[1].sourceBook)
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `manual corner lock enters fullscreen dark focus mode after 5s with zero buttons and settings removes amoled toggle`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ActiveTimerManager.resetPomodoro(context)
        completeOnboarding("Elif", "Sayısal", "YKS")

        // Verify AMOLED focus setting is removed from Settings
        composeTestRule.onNodeWithTag("dashboard_more_menu_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Ayarlar").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("settings_amoled")).fetchSemanticsNodes().size)
        composeTestRule.activity.onBackPressedDispatcher.onBackPressed()
        composeTestRule.waitForIdle()

        // Start Pomodoro and lock via corner lock icon button
        composeTestRule.onNodeWithTag("nav_tab_pomodoro").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pomo_stage_KARISIK").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pomo_start_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pomo_focus_lock_btn").assertIsDisplayed()
        val lockBounds = composeTestRule.onNodeWithTag("pomo_focus_lock_btn").fetchSemanticsNode().boundsInRoot
        val pauseBounds = composeTestRule.onNodeWithTag("pomo_pause_btn").fetchSemanticsNode().boundsInRoot
        assertFalse(lockBounds.overlaps(pauseBounds))

        composeTestRule.onNodeWithTag("pomo_focus_lock_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pomo_focus_lock_armed").assertIsDisplayed()

        // Advance both Compose test clock and Robolectric main looper past 5s threshold
        composeTestRule.mainClock.advanceTimeBy(5_500L)
        org.robolectric.shadows.ShadowLooper.idleMainLooper(6, java.util.concurrent.TimeUnit.SECONDS)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dark_focus_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dark_focus_digital_clock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dark_focus_time_text").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("Ana Sayfa").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("Acil Durum (Duraklat)").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("dark_focus_unlock_btn")).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("dark_focus_unlock_slider")).fetchSemanticsNodes().size)

        // First tap reveals the Lock button without exiting Focus Mode
        composeTestRule.onNodeWithTag("dark_focus_overlay").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dark_focus_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dark_focus_unlock_btn").assertIsDisplayed()

        // Tap Lock button to reveal slide-to-unlock bar
        composeTestRule.onNodeWithTag("dark_focus_unlock_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dark_focus_unlock_slider").assertIsDisplayed()

        // Slide across the thumb to unlock while keeping Pomodoro running
        composeTestRule.onNodeWithTag("dark_focus_unlock_slider").performTouchInput {
            swipeRight(startX = width * 0.08f, endX = width * 0.96f)
        }
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("dark_focus_overlay")).fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("nav_tab_main").assertIsDisplayed()
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        assertEquals(null, vm.focusLockedTarget.value)
        assertEquals(PomodoroState.WORKING, vm.pomodoroState.value)

        // Direct Pause shows Devam and Sonlandir without Acil Durum prompt
        composeTestRule.onNodeWithTag("pomo_pause_btn").assertTextEquals("Duraklat")
        composeTestRule.onNodeWithTag("pomo_pause_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithText("Acil Durum", substring = true, ignoreCase = true).fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("pomo_resume_btn").assertTextEquals("Devam")
        composeTestRule.onNodeWithTag("pomo_end_btn").assertTextEquals("Sonlandır")

        ActiveTimerManager.resetPomodoro(context)
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `agenda shows tyt ayt selector 3-way study types and hidden-arrow book section`() {
        completeOnboarding("Mert", "Sayısal", "YKS")
        openAgendaFromHub()

        scrollVerticalListToTag("agenda_stage_TYT")
        composeTestRule.onNodeWithTag("agenda_stage_TYT").assertIsDisplayed()
        composeTestRule.onNodeWithTag("agenda_stage_AYT").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("agenda_stage_GEN")).fetchSemanticsNodes().size)

        scrollVerticalListToTag("agenda_type_practice_btn")
        composeTestRule.onNodeWithTag("agenda_type_review_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("agenda_type_practice_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("agenda_type_deneme_btn").assertIsDisplayed()

        // Select Soru Çözümü -> Book input initially collapsed behind arrow toggle
        composeTestRule.onNodeWithTag("agenda_type_practice_btn").performClick()
        composeTestRule.waitForIdle()
        scrollVerticalListToTag("agenda_book_toggle")
        composeTestRule.onNodeWithTag("agenda_book_toggle").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("agenda_book_input")).fetchSemanticsNodes().size)

        // Expand book input via hidden arrow
        composeTestRule.onNodeWithTag("agenda_book_toggle").performClick()
        composeTestRule.waitForIdle()
        scrollVerticalListToTag("agenda_book_input")
        composeTestRule.onNodeWithTag("agenda_book_input").assertIsDisplayed()

        // Switch to Deneme -> shows TYT / AYT / Branş options + question count inputs
        scrollVerticalListToTag("agenda_type_deneme_btn")
        composeTestRule.onNodeWithTag("agenda_type_deneme_btn").performClick()
        composeTestRule.waitForIdle()
        scrollVerticalListToTag("agenda_deneme_questions_input")
        composeTestRule.onNodeWithTag("agenda_deneme_questions_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("agenda_deneme_correct_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("agenda_deneme_wrong_input").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `weekly stats exclude old entries while detailed statistics screen shows all time and back navigation`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStr = sdf.format(Date())
        val oldCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -21) }
        val oldDateStr = sdf.format(oldCal.time)

        val oldSession = StudySession(
            subject = "Fizik",
            durationSeconds = 3600L,
            sessionType = "POMODORO",
            blocksCompleted = 2,
            timestamp = oldCal.timeInMillis,
            dateFormatted = oldDateStr,
            examStage = "TYT"
        )
        val todaySession = StudySession(
            subject = "Matematik",
            durationSeconds = 1800L,
            sessionType = "KRONOMETRE",
            blocksCompleted = 1,
            timestamp = System.currentTimeMillis(),
            dateFormatted = todayStr,
            examStage = "TYT"
        )

        val weekly = StudyStatsCalculator.computeWeekly(listOf(oldSession, todaySession), emptyList())
        val allTime = StudyStatsCalculator.compute(listOf(oldSession, todaySession), emptyList())
        assertEquals(30, weekly.totalAllTimeMinutes)
        assertEquals(90, allTime.totalAllTimeMinutes)

        runBlocking {
            db.studySessionDao().clearAllSessions()
            db.dailyNoteDao().clearAllNotes()
            db.studySessionDao().insertSession(oldSession)
            db.studySessionDao().insertSession(todaySession)
        }

        completeOnboarding("Emir", "Sayısal", "YKS")

        scrollVerticalListToTag("dashboard_stats_detail_btn")
        composeTestRule.onNodeWithText("Bu Hafta").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_stats_detail_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("detailed_statistics_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("Detaylı İstatistikler").assertIsDisplayed()
        composeTestRule.onNodeWithTag("stats_period_dropdown_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stats_period_TODAY").assertIsDisplayed()
        composeTestRule.onNodeWithTag("stats_period_ALL").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("stats_back_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_tab_main").assertIsDisplayed()
    }

    @Test
    fun `strict TYT AYT stage filtering configures subjects per student track and YDT language`() {
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]

        val tytSay = vm.getSubjectsForTrackAndStage("Sayısal", "YKS", "TYT")
        assertTrue(tytSay.containsAll(listOf("TYT Türkçe", "Paragraf", "Matematik", "Problem", "Geometri", "Tarih", "Coğrafya", "Felsefe", "Din Kültürü", "Fizik", "Kimya", "Biyoloji")))

        val aytSay = vm.getSubjectsForTrackAndStage("Sayısal", "YKS", "AYT")
        assertEquals(listOf("Matematik", "Geometri", "Fizik", "Kimya", "Biyoloji"), aytSay)
        assertFalse(aytSay.contains("Paragraf"))
        assertFalse(aytSay.contains("Problem"))

        val aytEa = vm.getSubjectsForTrackAndStage("Eşit Ağırlık", "YKS", "AYT")
        assertEquals(listOf("Matematik", "Türk Dili ve Edebiyatı", "Tarih", "Coğrafya"), aytEa)
        assertFalse(aytEa.contains("Geometri"))
        assertFalse(aytEa.contains("Paragraf"))
        assertFalse(aytEa.contains("Problem"))

        val aytSoz = vm.getSubjectsForTrackAndStage("Sözel", "YKS", "AYT")
        assertFalse(aytSoz.contains("Geometri"))
        assertFalse(aytSoz.contains("Matematik"))
        assertFalse(aytSoz.contains("Paragraf"))
        assertTrue(aytSoz.containsAll(listOf("Türk Dili ve Edebiyatı", "Felsefe Grubu", "Psikoloji", "Sosyoloji", "Mantık", "Din Kültürü")))

        val ydtDe = vm.getSubjectsForTrackAndStage("Dil", "YKS", "YDT", "Almanca")
        assertTrue(ydtDe.contains("YDT Almanca"))
        assertTrue(ydtDe.contains("Kelime"))
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `timer screen replaces Deneme Sinavi with Brans Denemesi filtered by stage`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ActiveTimerManager.resetCustomTimer(context)
        completeOnboarding("Kaan", "Sayısal", "YKS")
        composeTestRule.onNodeWithTag("nav_tab_countdown").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("timer_stage_TYT").performClick()
        composeTestRule.waitForIdle()

        assertEquals(0, composeTestRule.onAllNodesWithText("Deneme Sınavı", ignoreCase = true).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("timer_stage_GEN")).fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("timer_brans_chip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("timer_brans_chip").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("timer_brans_deneme_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("branch_subject_TYT Türkçe").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("branch_subject_Paragraf").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("timer_stage_AYT").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("branch_subject_Paragraf")).fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("branch_subject_Fizik").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        assertEquals("Fizik", vm.branchMockSubject.value)
        assertEquals("AYT Branş Denemesi - Fizik", vm.denemeType.value)
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `onboarding offers wifi transfer dialog and settings removes clear data with exact about order`() {
        composeTestRule.runOnUiThread {
            ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java].resetProfileAndOnboarding()
        }
        composeTestRule.waitForIdle()

        // Step 0 shows restored highlights section and single Restore Progress entry button
        composeTestRule.onNodeWithTag("onboarding_highlights_section").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Bu Uygulamanın Sana Sunacakları").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("onboarding_sync_btn")).fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("onboarding_restore_entry_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_restore_entry_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("onboarding_restore_chooser_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_sync_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("onboarding_wifi_sync_dialog").assertIsDisplayed()
        assertTrue(
            composeTestRule.onAllNodesWithText("Yerel Ağ Üzerinden İlerleme Aktarımı", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        composeTestRule.onNodeWithTag("onboarding_wifi_legacy_menu_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("onboarding_legacy_menu_item").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("onboarding_sync_ip_input").assertIsDisplayed()
        composeTestRule.onNodeWithText("Kapat").performClick()
        composeTestRule.waitForIdle()

        // Step 1 hides restore/Wi-Fi buttons and shows Back button returning to Step 0
        advancePastOnboardingStep0()
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("onboarding_restore_entry_btn")).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("onboarding_restore_btn")).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("onboarding_sync_btn_step1")).fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("onboarding_back_step_0_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_back_step_0_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("onboarding_restore_entry_btn").assertIsDisplayed()

        completeOnboarding("Deniz", "Sayısal", "YKS")
        composeTestRule.onNodeWithTag("dashboard_more_menu_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Ayarlar").performClick()
        composeTestRule.waitForIdle()

        scrollVerticalListToTag("settings_about_card")
        assertEquals(0, composeTestRule.onAllNodesWithText("Tüm Verileri Sil", ignoreCase = true).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("settings_clear_data")).fetchSemanticsNodes().size)

        scrollVerticalListToTag("settings_license_footer")
        composeTestRule.onNodeWithTag("check_updates_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("github_releases_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("developer_apps_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("developer_apps_btn").assertTextEquals("Geliştirici: Ali Erdem Şenol")
        composeTestRule.onNodeWithText("Başlayalım 0.1.3 • GNU GPLv3").assertIsDisplayed()

        // Bug Report button is hidden until footer is tapped 7 times
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("bug_report_btn")).fetchSemanticsNodes().size)
        repeat(6) {
            composeTestRule.onNodeWithTag("settings_license_footer").performClick()
            composeTestRule.waitForIdle()
        }
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("bug_report_btn")).fetchSemanticsNodes().size)

        // 7th tap unlocks developer options and reveals Bug Report in place
        composeTestRule.onNodeWithTag("settings_license_footer").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Geliştirici seçenekleri açıldı", org.robolectric.shadows.ShadowToast.getTextOfLatestToast())
        scrollVerticalListToTag("settings_license_footer")
        composeTestRule.onNodeWithTag("bug_report_btn").assertIsDisplayed()

        val footerY = composeTestRule.onNodeWithTag("settings_license_footer").fetchSemanticsNode().boundsInRoot.top
        val bugY = composeTestRule.onNodeWithTag("bug_report_btn").fetchSemanticsNode().boundsInRoot.top
        val updY = composeTestRule.onNodeWithTag("check_updates_btn").fetchSemanticsNode().boundsInRoot.top
        val ghY = composeTestRule.onNodeWithTag("github_releases_btn").fetchSemanticsNode().boundsInRoot.top
        val devY = composeTestRule.onNodeWithTag("developer_apps_btn").fetchSemanticsNode().boundsInRoot.top
        assertTrue(footerY < bugY && bugY < updY && updY < ghY && ghY < devY)
    }

    @Test
    fun `daily motivation 06_00 and agenda reminder 22_45 compute future triggers and fire notifications`() {
        val now = System.currentTimeMillis()
        val motTrigger = NotificationHelper.computeNextDailyTriggerMillis(6, 0, now)
        val agendaTrigger = NotificationHelper.computeNextDailyTriggerMillis(22, 45, now)
        assertTrue(motTrigger > now)
        assertTrue(agendaTrigger > now)

        val calMot = Calendar.getInstance().apply { timeInMillis = motTrigger }
        assertEquals(6, calMot.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, calMot.get(Calendar.MINUTE))

        val calAg = Calendar.getInstance().apply { timeInMillis = agendaTrigger }
        assertEquals(22, calAg.get(Calendar.HOUR_OF_DAY))
        assertEquals(45, calAg.get(Calendar.MINUTE))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = UserPreferences(context)
        prefs.isMotivationNotificationEnabled = false
        prefs.isAgendaReminderEnabled = false
        prefs.lastManualAgendaSaveDateStr = ""

        val receiver = DailyReminderReceiver()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val initialCount = Shadows.shadowOf(nm).allNotifications.size

        // Default OFF suppresses both reminders
        receiver.onReceive(context, Intent(NotificationHelper.ACTION_DAILY_MOTIVATION))
        receiver.onReceive(context, Intent(NotificationHelper.ACTION_DAILY_AGENDA_REMINDER))
        assertEquals(initialCount, Shadows.shadowOf(nm).allNotifications.size)

        // Enabling sends both when not manually logged today
        prefs.isMotivationNotificationEnabled = true
        prefs.isAgendaReminderEnabled = true
        receiver.onReceive(context, Intent(NotificationHelper.ACTION_DAILY_MOTIVATION))
        receiver.onReceive(context, Intent(NotificationHelper.ACTION_DAILY_AGENDA_REMINDER))

        val afterEnabled = Shadows.shadowOf(nm).allNotifications
        assertTrue(afterEnabled.size >= initialCount + 2)

        // Manual save today suppresses evening agenda reminder
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        prefs.lastManualAgendaSaveDateStr = todayStr
        val countBeforeSuppressed = Shadows.shadowOf(nm).allNotifications.size
        receiver.onReceive(context, Intent(NotificationHelper.ACTION_DAILY_AGENDA_REMINDER))
        assertEquals(countBeforeSuppressed, Shadows.shadowOf(nm).allNotifications.size)

        prefs.isMotivationNotificationEnabled = false
        prefs.isAgendaReminderEnabled = false
        prefs.lastManualAgendaSaveDateStr = ""
    }

    @Test
    fun `savedBookHelper strictly isolates TYT and AYT books for same subject and backfills from notes`() {
        var books = emptyList<SavedBookEntry>()
        books = SavedBookHelper.upsertBook(books, "345 TYT Fizik", "TYT", "Fizik", 100L)
        books = SavedBookHelper.upsertBook(books, "Aydın AYT Fizik", "AYT", "Fizik", 200L)
        books = SavedBookHelper.upsertBook(books, "Orbital TYT Kimya", "TYT", "Kimya", 300L)

        val tytPhysics = SavedBookHelper.filterSuggestions(books, "TYT", "Fizik")
        assertEquals(listOf("345 TYT Fizik"), tytPhysics)

        val aytPhysics = SavedBookHelper.filterSuggestions(books, "AYT", "Fizik")
        assertEquals(listOf("Aydın AYT Fizik"), aytPhysics)

        val note = DailyNote(
            dateStr = "2026-11-18",
            noteText = "",
            subjectBulletsJson = DailyNote.encodeBullets(
                listOf(
                    AgendaSubjectBullet("Fizik", "Optik", AgendaSubjectBullet.STUDY_TYPE_PRACTICE, testCount = 2, examStage = "TYT", sourceBook = "Palme TYT Fizik")
                )
            )
        )
        val backfilled = SavedBookHelper.backfillFromNotes(books, listOf(note), "YKS")
        assertTrue(SavedBookHelper.filterSuggestions(backfilled, "TYT", "Fizik").contains("Palme TYT Fizik"))
        assertFalse(SavedBookHelper.filterSuggestions(backfilled, "AYT", "Fizik").contains("Palme TYT Fizik"))
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `brans denemesi enforces max 90 minutes in viewModel and timer presets`() {
        completeOnboarding("Kerem", "Sayısal", "YKS")
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        composeTestRule.runOnUiThread {
            vm.setCustomTimerDuration(150)
            vm.selectTimerSubject("Branş Denemesi")
            vm.setCustomTimerDuration(180)
        }
        composeTestRule.waitForIdle()
        assertEquals(90, vm.timerDurationMinutes.value)

        composeTestRule.onNodeWithTag("nav_tab_countdown").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("timer_brans_preset_90").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("timer_brans_preset_120")).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("timer_brans_preset_180")).fetchSemanticsNodes().size)
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `statistics screen renders TYT AYT stage breakdown card and filters by stage`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        runBlocking {
            db.studySessionDao().clearAllSessions()
            db.dailyNoteDao().clearAllNotes()
            db.studySessionDao().insertSession(
                StudySession(
                    subject = "Fizik",
                    durationSeconds = 1800L,
                    sessionType = "POMODORO",
                    blocksCompleted = 1,
                    timestamp = System.currentTimeMillis(),
                    dateFormatted = todayStr,
                    examStage = "TYT"
                )
            )
            db.studySessionDao().insertSession(
                StudySession(
                    subject = "Kimya",
                    durationSeconds = 2400L,
                    sessionType = "KRONOMETRE",
                    blocksCompleted = 1,
                    timestamp = System.currentTimeMillis(),
                    dateFormatted = todayStr,
                    examStage = "AYT"
                )
            )
        }
        completeOnboarding("Sude", "Sayısal", "YKS")
        scrollVerticalListToTag("dashboard_stats_detail_btn")
        composeTestRule.onNodeWithTag("dashboard_stats_detail_btn").performClick()
        composeTestRule.waitForIdle()

        scrollVerticalListToTag("stats_stage_breakdown_card")
        composeTestRule.onNodeWithTag("stats_stage_breakdown_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("stats_stage_filter_TYT").assertIsDisplayed()
        composeTestRule.onNodeWithTag("stats_stage_filter_AYT").assertIsDisplayed()
        composeTestRule.onNodeWithTag("stats_stage_filter_AYT").performClick()
        composeTestRule.waitForIdle()
        scrollVerticalListToTag("stats_subject_time_card")
        composeTestRule.onNodeWithText("Kimya").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("Fizik").fetchSemanticsNodes().size)
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `parent pairing menu is hidden when disabled and appears between calculator and settings when enabled`() {
        completeOnboarding("Batu", "Sayısal", "YKS")
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        composeTestRule.runOnUiThread { vm.setParentPairingEnabled(false) }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dashboard_more_menu_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("menu_parent_pairing")).fetchSemanticsNodes().size)

        // Enable switch inside Settings -> Tab 0 (Genel, directly below Profile)
        composeTestRule.onNodeWithText("Ayarlar").performClick()
        composeTestRule.waitForIdle()
        scrollVerticalListToTag("settings_parent_pairing_switch")
        composeTestRule.onNodeWithTag("settings_parent_pairing_switch").performClick()
        composeTestRule.waitForIdle()

        // Navigate back to Home and verify Veli Eşitlemesi sits between Hesap Makinesi and Ayarlar
        composeTestRule.activity.onBackPressedDispatcher.onBackPressed()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dashboard_more_menu_btn").performClick()
        composeTestRule.waitForIdle()

        val calcTop = composeTestRule.onNodeWithText("Hesap Makinesi").fetchSemanticsNode().boundsInRoot.top
        val pairTop = composeTestRule.onNodeWithTag("menu_parent_pairing").fetchSemanticsNode().boundsInRoot.top
        val setTop = composeTestRule.onNodeWithText("Ayarlar").fetchSemanticsNode().boundsInRoot.top
        assertTrue(calcTop < pairTop && pairTop < setTop)
    }

    @Test
    fun `localSyncHelper sanitizes brand and model with 5 digit unique code without banned terms`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Pixel", LocalSyncHelper.sanitizeBrand("Google", "google"))
        assertEquals("Samsung", LocalSyncHelper.sanitizeBrand("samsung"))
        assertEquals("Galaxy S5", LocalSyncHelper.sanitizeModel("Samsung Galaxy S5", "Samsung"))
        assertEquals("", LocalSyncHelper.sanitizeModel("Google SDK", "Pixel"))

        val pkt1 = LocalSyncHelper.encodeDiscoveryPacket("Samsung", "", UserPreferences.ROLE_STUDENT, "TRANSFER", 8888, model = "Galaxy S5", deviceCode = "10001")
        val pkt2 = LocalSyncHelper.encodeDiscoveryPacket("Samsung", "", UserPreferences.ROLE_STUDENT, "TRANSFER", 8888, model = "Galaxy S5", deviceCode = "10002")
        assertFalse(pkt1.contains("Google", ignoreCase = true))
        val parsed1 = LocalSyncHelper.parseDiscoveryPacket(pkt1, "192.168.1.44")
        val parsed2 = LocalSyncHelper.parseDiscoveryPacket(pkt2, "192.168.1.45")
        assertNotNull(parsed1)
        assertNotNull(parsed2)
        assertEquals("Samsung", parsed1!!.brand)
        assertEquals("Galaxy S5", parsed1.model)
        assertEquals("10001", parsed1.deviceCode)
        assertTrue(parsed1.compactSummary().contains("#10001"))
        assertTrue(parsed1.stableId != parsed2!!.stableId)

        val prefs = UserPreferences(context)
        assertEquals(5, prefs.deviceUniqueCode.length)
        assertTrue(prefs.deviceUniqueCode.all { it.isDigit() })
        prefs.userRole = UserPreferences.ROLE_PARENT
        prefs.userName = "AnneBaba"

        val snapJson = BackupHelper.createStudentSnapshotJson(context, "Samsung", "Ayse")
        val saved = BackupHelper.saveParentStudentSnapshot(context, snapJson)
        assertNotNull(saved)
        assertEquals(UserPreferences.ROLE_PARENT, prefs.userRole)
        assertEquals("AnneBaba", prefs.userName)
    }

    @Test
    fun `localSyncHelper status callbacks run on main looper and safely show Toast`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val callbackThreads = mutableListOf<Boolean>()
        var completed = false

        composeTestRule.activity.lifecycleScope.launch {
            LocalSyncHelper.connectAndSyncAutoPeer(
                context = context,
                hostIp = "127.0.0.1",
                port = 59991
            ) { status ->
                callbackThreads.add(Looper.myLooper() == Looper.getMainLooper())
                Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
            }

            LocalSyncHelper.pushStudentSnapshotToParent(
                context = context,
                hostIp = "127.0.0.1",
                port = 59992
            ) { status ->
                callbackThreads.add(Looper.myLooper() == Looper.getMainLooper())
                Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
            }
            completed = true
        }

        composeTestRule.waitUntil(timeoutMillis = 15_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            completed
        }
        assertTrue(callbackThreads.size >= 4)
        assertTrue(callbackThreads.all { it })
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `parent role onboarding hides exam targets and shows read only parent dashboard`() {
        composeTestRule.runOnUiThread {
            ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java].resetProfileAndOnboarding()
        }
        composeTestRule.waitForIdle()

        advancePastOnboardingStep0()

        composeTestRule.onNodeWithTag("onboarding_role_parent").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("parent_onboarding_info_card").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("Hedef Sınavın").fetchSemanticsNodes().size)

        composeTestRule.runOnUiThread {
            ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
                .saveUserProfile("Mehmet", "Sayısal", "YKS", role = UserPreferences.ROLE_PARENT)
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("parent_dashboard_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("parent_countdown_card").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("nav_tab_countdown")).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("nav_tab_pomodoro")).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("nav_tab_stopwatch")).fetchSemanticsNodes().size)
    }

    @Test
    fun `backupHelper mutual merge lets higher activity device win conflicts while filling blank gaps`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        val prefs = UserPreferences(context)
        db.studySessionDao().clearAllSessions()
        db.dailyNoteDao().clearAllNotes()
        db.customTimerDao().clearAllTimers()

        // Local device has low activity (1 session, empty userName, empty savedBooks, no note on 2026-11-10)
        prefs.userName = ""
        prefs.userTrack = "Sözel"
        val origCode = prefs.deviceUniqueCode
        db.studySessionDao().insertSession(
            StudySession(
                subject = "Tarih",
                durationSeconds = 900L,
                sessionType = "POMODORO",
                blocksCompleted = 1,
                timestamp = 100000L,
                dateFormatted = "2026-11-09",
                examStage = "TYT"
            )
        )
        db.dailyNoteDao().insertOrUpdateNote(
            DailyNote(
                dateStr = "2026-11-09",
                noteText = "Yerel not",
                subjectBulletsJson = DailyNote.encodeBullets(
                    listOf(AgendaSubjectBullet("Tarih", "İlk Çağ", AgendaSubjectBullet.STUDY_TYPE_REVIEW, examStage = "TYT"))
                ),
                studyDurationMinutes = 15,
                timestamp = 100000L
            )
        )

        // Incoming backup has higher activity (2 sessions, filled userName = "Elif", track = "Sayısal", pitchBlack = true)
        val incomingJson = """
            {
              "version": 8,
              "userName": "Elif",
              "userTrack": "Sayısal",
              "examTarget": "YKS",
              "ydtLanguage": "İngilizce",
              "themeMode": "DARK",
              "isPitchBlackDarkEnabled": true,
              "savedBooks": [{"bookName":"345 TYT Fizik","examStage":"TYT","subject":"Fizik","lastUsedAt":500}],
              "sessions": [
                {"subject":"Fizik","durationSeconds":1800,"sessionType":"POMODORO","blocksCompleted":1,"timestamp":200000,"dateFormatted":"2026-11-10","examStage":"TYT"},
                {"subject":"Kimya","durationSeconds":1500,"sessionType":"KRONOMETRE","blocksCompleted":1,"timestamp":300000,"dateFormatted":"2026-11-11","examStage":"AYT"}
              ],
              "dailyNotes": [
                {
                  "dateStr": "2026-11-09",
                  "noteText": "",
                  "subjectBulletsJson": "[{\"subject\":\"Matematik\",\"topic\":\"Türev\",\"studyType\":\"SORU\",\"testCount\":2,\"examStage\":\"AYT\"}]",
                  "studyDurationMinutes": 45,
                  "timestamp": 200000
                },
                {
                  "dateStr": "2026-11-10",
                  "noteText": "Gelen boşluk doldurma",
                  "subjectBulletsJson": "[]",
                  "studyDurationMinutes": 30,
                  "timestamp": 250000
                }
              ],
              "customTimers": []
            }
        """.trimIndent()

        val ok = BackupHelper.restoreFromBackupJson(context, incomingJson)
        assertTrue(ok)

        // Higher-activity incoming won scalar track, local empty name filled, legacy pitchBlack ignored, local identity preserved
        assertEquals("Elif", prefs.userName)
        assertEquals("Sayısal", prefs.userTrack)
        assertEquals(origCode, prefs.deviceUniqueCode)

        // Sessions unioned (1 local + 2 incoming = 3)
        val allSessions = db.studySessionDao().getAllSessionsOnce()
        assertEquals(3, allSessions.size)

        // Day 2026-11-09 merged bullets from both devices without overwriting non-blank noteText
        val mergedDay = db.dailyNoteDao().getNoteForDateOnce("2026-11-09")
        assertNotNull(mergedDay)
        assertEquals("Yerel not", mergedDay!!.noteText)
        assertEquals(2, mergedDay.getSubjectBullets().size)

        // Day 2026-11-10 gap filled from incoming
        val filledDay = db.dailyNoteDao().getNoteForDateOnce("2026-11-10")
        assertNotNull(filledDay)
        assertEquals("Gelen boşluk doldurma", filledDay!!.noteText)
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h1600dp")
    fun `settings uses Ayarlar Yedekleme Uygulama Bicemi pitch black switch and exam dates above custom timers`() {
        completeOnboarding("Zeynep", "Sayısal", "YKS")
        composeTestRule.onNodeWithTag("dashboard_more_menu_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Ayarlar").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Ayarlar").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("Profil & Ayarlar").fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("settings_tab_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_tab_1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Yedekleme").assertIsDisplayed()

        // Profili Düzenle is collapsed by default; role switcher lives inside it
        scrollVerticalListToTag("profile_expand_header")
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("settings_switch_role_btn")).fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("profile_expand_header").performClick()
        composeTestRule.waitForIdle()
        scrollVerticalListToTag("settings_switch_role_btn")
        composeTestRule.onNodeWithTag("settings_switch_role_btn").assertIsDisplayed()
        // Collapse again before checking items below
        scrollVerticalListToTag("profile_expand_header")
        composeTestRule.onNodeWithTag("profile_expand_header").performClick()
        composeTestRule.waitForIdle()

        scrollVerticalListToTag("settings_parent_pairing_switch")
        composeTestRule.onNodeWithTag("settings_parent_pairing_switch").assertIsDisplayed()

        // Uygulama Biçemi + 5 Theme Palettes (Alçin, names only) + Dark & Saf siyah modes for ALL themes
        scrollVerticalListToTag("settings_palette_MATERIAL")
        composeTestRule.onNodeWithTag("settings_palette_MATERIAL").assertIsDisplayed()
        composeTestRule.onNodeWithText("Alçin").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("Materyal").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("Krem, ekru, vizon sepya").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("Canlı şeftali ve başak sarısı").fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("settings_palette_SUBYE").assertIsDisplayed()
        scrollVerticalListToTag("settings_palette_BOZKIR")
        composeTestRule.onNodeWithTag("settings_palette_BOZKIR").assertIsDisplayed()

        // Selecting Sübye KEEPS Açık/Koyu/Sistem controls visible and interactive; no separate pitch-black switch exists
        scrollVerticalListToTag("settings_palette_SUBYE")
        composeTestRule.onNodeWithTag("settings_palette_SUBYE").performClick()
        composeTestRule.waitForIdle()
        scrollVerticalListToTag("settings_theme_mode_DARK")
        composeTestRule.onNodeWithTag("settings_theme_mode_DARK").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_theme_mode_DARK").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("settings_pitch_black_switch")).fetchSemanticsNodes().size)

        // Switching back to Alçin keeps appearance modes with dark theme being Pure Black directly
        scrollVerticalListToTag("settings_palette_MATERIAL")
        composeTestRule.onNodeWithTag("settings_palette_MATERIAL").performClick()
        composeTestRule.waitForIdle()

        scrollVerticalListToTag("settings_theme_mode_DARK")
        composeTestRule.onNodeWithText("Uygulama Biçemi").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("Koyu temayı saf siyah yap").fetchSemanticsNodes().size)
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        assertEquals("DARK", vm.themeMode.value)

        // Sınav Tarihlerini Düzenle merges custom countdown creation (+) button in its header
        scrollVerticalListToTag("settings_exam_dates_card")
        composeTestRule.onNodeWithText("ÖSYM ve MEB tarafından yapılan sınavların tarihlerini güncelleyebilirsin.").assertIsDisplayed()
        composeTestRule.onNodeWithTag("add_custom_timer_btn").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h1400dp")
    fun `agenda saved days renders only a single edit pencil per day even with multiple bullets`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        runBlocking {
            db.studySessionDao().clearAllSessions()
            db.dailyNoteDao().clearAllNotes()
            db.dailyNoteDao().insertOrUpdateNote(
                DailyNote(
                    dateStr = "2026-11-15",
                    noteText = "İki kayıtlı gün",
                    subjectBulletsJson = DailyNote.encodeBullets(
                        listOf(
                            AgendaSubjectBullet("Fizik", "Optik", AgendaSubjectBullet.STUDY_TYPE_PRACTICE, testCount = 2, examStage = "TYT", sourceBook = "345 TYT Fizik"),
                            AgendaSubjectBullet("Matematik", "Türev", AgendaSubjectBullet.STUDY_TYPE_REVIEW, examStage = "AYT")
                        )
                    ),
                    studyDurationMinutes = 90,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
        completeOnboarding("Efe", "Sayısal", "YKS")
        openAgendaFromHub()

        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.allNotes.value.any { it.dateStr == "2026-11-15" }
        }

        scrollVerticalListToTag("agenda_recent_toggle")
        composeTestRule.onNodeWithTag("agenda_recent_toggle").performClick()
        composeTestRule.waitForIdle()
        scrollVerticalListToTag("agenda_edit_day_btn_2026-11-15")
        composeTestRule.onNodeWithTag("agenda_edit_day_btn_2026-11-15").assertIsDisplayed()
        composeTestRule.onNodeWithTag("agenda_past_bullet_2026-11-15_0", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("agenda_past_bullet_2026-11-15_1", useUnmergedTree = true).assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodes(androidx.compose.ui.test.hasContentDescription("Kaydı Düzenle")).fetchSemanticsNodes().size)

        // Clicking the single day pencil opens dialog showing bullets for fine-grained edit
        composeTestRule.onNodeWithTag("agenda_edit_day_btn_2026-11-15").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edit_day_dialog_bullet_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_day_dialog_bullet_1").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `timer hub uses Geri Sayim label and pomodoro and stopwatch support Karisik stage`() {
        completeOnboarding("Mert", "Sayısal", "YKS")
        composeTestRule.onNodeWithTag("nav_tab_countdown").performClick()
        composeTestRule.waitForIdle()

        // Countdown screen is directly accessible as its own tab
        composeTestRule.onNodeWithTag("timer_start_btn").assertIsNotEnabled()

        // Switch to Pomodoro tab and verify Karışık stage pill works and hides subject list
        composeTestRule.onNodeWithTag("nav_tab_pomodoro").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pomo_stage_KARISIK").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pomo_stage_KARISIK").performClick()
        composeTestRule.waitForIdle()
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        assertEquals("KARISIK", vm.pomoExamStage.value)
        assertEquals("Karışık", vm.selectedSubject.value)
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("pomo_subject_list")).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("pomo_karisik_info")).fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("pomo_start_btn").assertIsEnabled()
        val mixedPomoSubjects = vm.getSubjectsForTrackAndStage(stage = vm.pomoExamStage.value)
        assertTrue(mixedPomoSubjects.contains("TYT Türkçe"))
        assertTrue(mixedPomoSubjects.contains("Fizik"))

        // Switch to Stopwatch tab and verify Karışık stage pill works and hides subject list
        composeTestRule.onNodeWithTag("nav_tab_stopwatch").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_stage_KARISIK").assertIsDisplayed()
        composeTestRule.onNodeWithTag("stopwatch_stage_KARISIK").performClick()
        composeTestRule.waitForIdle()
        assertEquals("KARISIK", vm.stopwatchExamStage.value)
        assertEquals("Karışık", vm.stopwatchSubject.value)
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("stopwatch_subject_list")).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("stopwatch_karisik_info")).fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("stopwatch_start_btn").assertIsEnabled()
        val mixedSwSubjects = vm.getSubjectsForTrackAndStage(stage = vm.stopwatchExamStage.value)
        assertTrue(mixedSwSubjects.contains("Paragraf"))
        assertTrue(mixedSwSubjects.contains("Geometri"))
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `widgets reflect unified pink light dark neutral border and pitch black pink edge border in real time`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        val vmContext = vm.getApplication<android.app.Application>()
        val pinkHex = "#E82555"
        val pinkColor = Color.parseColor(pinkHex)

        // 1. Material Light mode enforces refined #E82555 accent
        composeTestRule.runOnUiThread {
            vm.updateThemePalette(UserPreferences.PALETTE_MATERIAL)
            vm.updateAccentColorHex("#FF00BFA5")
            vm.updateThemeMode("LIGHT")
        }
        composeTestRule.waitForIdle()
        assertEquals(pinkHex, UserPreferences(vmContext).appAccentColorHex)
        val lightPalette = ExamWidgetUpdater.resolveWidgetTheme(vmContext)
        assertFalse(lightPalette.isDark)
        assertFalse(lightPalette.isPitchBlack)
        assertEquals(0xFFFFF8FA.toInt(), lightPalette.backgroundColor)
        assertEquals(0xFFE5CED7.toInt(), lightPalette.borderColor)
        assertEquals(pinkColor, lightPalette.primaryColor)

        // 2. Dark mode is ALWAYS pure #000000 background + pink-tinted narrow outer edge border
        composeTestRule.runOnUiThread {
            vm.updateThemeMode("DARK")
        }
        composeTestRule.waitForIdle()
        val pitchBlackPalette = ExamWidgetUpdater.resolveWidgetTheme(vmContext)
        assertTrue(pitchBlackPalette.isDark)
        assertTrue(pitchBlackPalette.isPitchBlack)
        assertEquals(Color.BLACK, pitchBlackPalette.backgroundColor)
        assertTrue(Color.red(pitchBlackPalette.borderColor) > Color.green(pitchBlackPalette.borderColor))

        // Sync context prefs & verify all 4 widget layouts inflate & apply dynamic RemoteViews without error
        UserPreferences(context).apply {
            appAccentColorHex = pinkHex
            appThemeMode = "DARK"
        }
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val shadowMgr = Shadows.shadowOf(appWidgetManager)
        val singleId = shadowMgr.createWidget(ExamCountdownWidgetProvider::class.java, R.layout.widget_exam_countdown)
        val allId = shadowMgr.createWidget(AllExamsWidgetProvider::class.java, R.layout.widget_all_exams)
        val statsId = shadowMgr.createWidget(StudyStatsWidgetProvider::class.java, R.layout.widget_study_stats)
        val swId = shadowMgr.createWidget(StopwatchWidgetProvider::class.java, R.layout.widget_stopwatch)

        ExamCountdownWidgetProvider().updateSingleWidget(
            context,
            appWidgetManager,
            singleId,
            ExamWidgetUpdater.loadExamItems(context)
        )
        AllExamsWidgetProvider().updateWidgets(context, appWidgetManager, intArrayOf(allId))
        StudyStatsWidgetProvider().updateWidgets(context, appWidgetManager, intArrayOf(statsId))
        StopwatchWidgetProvider().updateWidgets(context, appWidgetManager, intArrayOf(swId))

        assertNotNull(shadowMgr.getViewFor(singleId))
        assertNotNull(shadowMgr.getViewFor(allId))
        assertNotNull(shadowMgr.getViewFor(statsId))
        assertNotNull(shadowMgr.getViewFor(swId))

        // Restore default theme prefs for test isolation
        UserPreferences(context).clear()
        UserPreferences(vmContext).clear()
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `stopwatch widget controls start pause save and reset synchronized with ActiveTimerManager and ViewModel`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        db.studySessionDao().clearAllSessions()
        db.dailyNoteDao().clearAllNotes()
        ActiveTimerManager.resetStopwatch(context)

        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        val provider = StopwatchWidgetProvider()

        // 1. Start from widget broadcast with blank subject opens subject picker instead of starting immediately
        composeTestRule.runOnUiThread {
            provider.onReceive(context, Intent(StopwatchWidgetProvider.ACTION_SW_START))
        }
        composeTestRule.waitForIdle()
        assertFalse(ActiveTimerManager.snapshot.value.stopwatch.isRunning)

        // With a subject selected, widget start runs immediately and stays synchronized
        composeTestRule.runOnUiThread {
            ActiveTimerManager.startStopwatch(context, "Matematik")
        }
        composeTestRule.waitForIdle()
        assertTrue(ActiveTimerManager.snapshot.value.stopwatch.isRunning)
        assertTrue(vm.stopwatchIsRunning.value)

        // 2. Pause from widget broadcast
        Thread.sleep(50L)
        composeTestRule.runOnUiThread {
            provider.onReceive(context, Intent(StopwatchWidgetProvider.ACTION_SW_PAUSE))
        }
        composeTestRule.waitForIdle()
        assertFalse(ActiveTimerManager.snapshot.value.stopwatch.isRunning)
        assertFalse(vm.stopwatchIsRunning.value)
        assertTrue(ActiveTimerManager.snapshot.value.stopwatch.active)

        // 3. Reset from widget broadcast
        composeTestRule.runOnUiThread {
            provider.onReceive(context, Intent(StopwatchWidgetProvider.ACTION_SW_RESET))
        }
        composeTestRule.waitForIdle()
        assertFalse(ActiveTimerManager.snapshot.value.stopwatch.active)
        assertEquals(0L, ActiveTimerManager.snapshot.value.stopwatch.accumulatedMs)

        // 4. Save from widget with accumulated time -> saves KRONOMETRE session and resets
        val prefs = context.getSharedPreferences("baslayalim_timer_state", Context.MODE_PRIVATE)
        prefs.edit().putLong("sw_accumulated_ms", 125_000L).putBoolean("sw_active", true).commit()
        // Force reload snapshot in test by resetting field? Instead start+pause adds real elapsed or call save directly after manipulating elapsed:
        ActiveTimerManager.pauseStopwatch(context)
        // Simulate 125s via startEpoch in SharedPreferences doesn't bypass in-memory snap; instead verify via direct start -> shift snapshot via pause isn't needed if we start with accumulated:
        ActiveTimerManager.startStopwatch(context, "Matematik")
        val snapField = ActiveTimerManager::class.java.getDeclaredField("_snapshot")
        snapField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val snapFlow = snapField.get(ActiveTimerManager) as kotlinx.coroutines.flow.MutableStateFlow<com.example.util.ActiveTimerSnapshot>
        snapFlow.value = snapFlow.value.copy(
            stopwatch = snapFlow.value.stopwatch.copy(
                active = true,
                isRunning = false,
                startEpochMs = 0L,
                accumulatedMs = 125_000L,
                subject = "Fizik",
                examStage = "AYT"
            )
        )
        provider.saveCurrentStopwatchSession(context)
        val savedSessions = db.studySessionDao().getAllSessionsOnce()
        assertTrue(savedSessions.any { it.sessionType == "KRONOMETRE" && it.subject == "Fizik" && it.durationSeconds >= 120L })
        assertFalse(ActiveTimerManager.snapshot.value.stopwatch.active)
    }

    @Test
    fun `lan transfer automatically copies current progress json backup to clipboard before connecting`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        db.studySessionDao().clearAllSessions()
        db.studySessionDao().insertSession(
            StudySession(
                subject = "Matematik",
                durationSeconds = 1800L,
                sessionType = "POMODORO",
                blocksCompleted = 1,
                examStage = "TYT"
            )
        )
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        composeTestRule.runOnUiThread {
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("empty", ""))
        }
        composeTestRule.waitForIdle()

        var finished = false
        composeTestRule.activity.lifecycleScope.launch {
            LocalSyncHelper.connectAndSyncAutoPeer(
                context = context,
                hostIp = "127.0.0.1",
                port = 59994
            ) { status ->
                if (status.contains("Hata") || status.contains("Error")) {
                    finished = true
                }
            }
            finished = true
        }
        composeTestRule.waitUntil(timeoutMillis = 15_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            finished
        }
        val clipText = clipboard.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
        assertTrue(clipText.contains("\"sessions\""))
        assertTrue(clipText.contains("Matematik"))
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `onboarding and settings remove anonymous names and show developer button as Gelistirici`() {
        composeTestRule.runOnUiThread {
            ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java].resetProfileAndOnboarding()
        }
        composeTestRule.waitForIdle()
        advancePastOnboardingStep0()

        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("onboarding_refresh_username_btn")).fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("onboarding_network_identity").assertIsDisplayed()

        completeOnboarding("Kaan", "Sayısal", "YKS")
        composeTestRule.onNodeWithTag("dashboard_more_menu_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Ayarlar").performClick()
        composeTestRule.waitForIdle()

        scrollVerticalListToTag("developer_apps_btn")
        composeTestRule.onNodeWithTag("developer_apps_btn").assertTextEquals("Geliştirici: Ali Erdem Şenol")

        scrollVerticalListToTag("settings_tab_1")
        composeTestRule.onNodeWithTag("settings_tab_1").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("settings_refresh_username_btn")).fetchSemanticsNodes().size)
    }

    @Test
    fun `daily average counts unlogged days as zero since first app usage`() {
        val now = System.currentTimeMillis()
        val nineDaysAgo = now - (9L * 24L * 3600L * 1000L)
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now))
        val stats = StudyStatsCalculator.compute(
            sessions = emptyList(),
            notes = listOf(
                DailyNote(
                    dateStr = todayStr,
                    noteText = "Tek gün kayıt",
                    studyDurationMinutes = 100,
                    timestamp = now
                )
            ),
            firstUsageTimestampMillis = nineDaysAgo,
            nowMillis = now
        )
        // 10 inclusive calendar days (9 days ago .. today) -> 100 / 10 = 10 min/day
        assertEquals(100, stats.totalAllTimeMinutes)
        assertEquals(10, stats.averageDailyMinutes)
        assertEquals(1, stats.activeDaysCount)
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `statistics paydos notes start collapsed and countdown labels show TYT AYT without YKS`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        runBlocking {
            db.studySessionDao().clearAllSessions()
            db.dailyNoteDao().clearAllNotes()
            db.dailyNoteDao().insertOrUpdateNote(
                DailyNote(
                    dateStr = "2026-11-20",
                    noteText = "Bugün çok verimli paydos yaptım",
                    mood = "Motive & Özgüvenli",
                    studyDurationMinutes = 60,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
        completeOnboarding("Arda", "Sayısal", "YKS")
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        assertEquals("TYT 2027", vm.tytCountdown.value?.title)
        assertEquals("AYT 2027", vm.aytCountdown.value?.title)
        assertEquals("TYT 2027", ExamWidgetUpdater.loadExamItems(context).first().title)

        scrollVerticalListToTag("dashboard_stats_detail_btn")
        composeTestRule.onNodeWithTag("dashboard_stats_detail_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("stats_period_dropdown_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stats_period_ALL").performClick()
        composeTestRule.waitForIdle()

        scrollVerticalListToTag("stats_sessions_toggle")
        composeTestRule.onNodeWithTag("stats_sessions_toggle").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("Henüz kayıtlı çalışma oturumu bulunmuyor.").fetchSemanticsNodes().size)

        scrollVerticalListToTag("stats_notes_toggle")
        composeTestRule.onNodeWithTag("stats_notes_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithText("Gün Sonları (1)").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("Bugün çok verimli paydos yaptım").fetchSemanticsNodes().size)

        composeTestRule.onNodeWithTag("stats_notes_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .performScrollToNode(androidx.compose.ui.test.hasText("Bugün çok verimli paydos yaptım"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Bugün çok verimli paydos yaptım").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `selected exam counter persists across dashboard and small widget and stopwatch reset shows zero`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        UserPreferences(context).clear()
        completeOnboarding("Ece", "Sayısal", "YKS")
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]

        // Switch dashboard exam ticker to AYT 2027 and verify persisted preference
        composeTestRule.runOnUiThread {
            vm.selectDashboardExam(1, "AYT 2027")
        }
        composeTestRule.waitForIdle()
        val vmCtx = vm.getApplication<android.app.Application>()
        assertEquals(1, UserPreferences(vmCtx).selectedDashboardExamIndex)
        assertEquals("AYT 2027", UserPreferences(vmCtx).selectedDashboardExamTitle)

        // Verify pure-black widget uses pure black fill and cohesive rose outer border
        UserPreferences(context).apply {
            appThemePalette = UserPreferences.PALETTE_MATERIAL
            appAccentColorHex = "#FFE82555"
            appThemeMode = "DARK"
        }
        val pitchPalette = ExamWidgetUpdater.resolveWidgetTheme(context)
        assertEquals(Color.BLACK, pitchPalette.backgroundColor)
        assertEquals(255, Color.alpha(pitchPalette.borderColor))
        assertTrue(Color.red(pitchPalette.borderColor) in 50..110)

        // Verify stopwatch widget hides Chronometer & displays 00:00 after reset
        ActiveTimerManager.startStopwatch(context, "Matematik")
        ActiveTimerManager.resetStopwatch(context)
        assertEquals(0L, vm.stopwatchElapsedMillis.value)
        assertFalse(ActiveTimerManager.snapshot.value.stopwatch.active)

        val appWidgetManager = AppWidgetManager.getInstance(context)
        val shadowMgr = Shadows.shadowOf(appWidgetManager)
        val swId = shadowMgr.createWidget(StopwatchWidgetProvider::class.java, R.layout.widget_stopwatch)
        StopwatchWidgetProvider().updateWidgets(context, appWidgetManager, intArrayOf(swId))
        val swView = shadowMgr.getViewFor(swId)
        val staticTv = swView.findViewById<android.widget.TextView>(R.id.widget_sw_static_time)
        val chrono = swView.findViewById<android.widget.Chronometer>(R.id.widget_sw_chronometer)
        assertEquals(android.view.View.VISIBLE, staticTv.visibility)
        assertEquals("00:00", staticTv.text.toString())
        assertEquals(android.view.View.GONE, chrono.visibility)
        val swBgImg = swView.findViewById<android.widget.ImageView>(R.id.widget_bg_fill_layer)
        assertFalse(swBgImg.drawable is android.graphics.drawable.BitmapDrawable)

        // Verify small widget index & title persistence
        val singleId = shadowMgr.createWidget(ExamCountdownWidgetProvider::class.java, R.layout.widget_exam_countdown)
        val provider = ExamCountdownWidgetProvider()
        val items = ExamWidgetUpdater.loadExamItems(context)
        provider.onReceive(
            context,
            Intent(ExamCountdownWidgetProvider.ACTION_NEXT_EXAM).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, singleId)
        )
        val widgetPrefs = context.getSharedPreferences("baslayalim_widget_prefs", Context.MODE_PRIVATE)
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            widgetPrefs.getInt("idx_$singleId", -1) == 1
        }
        assertEquals(1, widgetPrefs.getInt("idx_$singleId", -1))
        assertEquals(items[1].title, widgetPrefs.getString("title_$singleId", ""))

        UserPreferences(context).clear()
        UserPreferences(vmCtx).clear()
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `applicationId is com alierdemsenol baslayalim and standardized labels have no emojis firar or dnd`() {
        assertEquals("com.alierdemsenol.baslayalim", BuildConfig.APPLICATION_ID)
        assertEquals("0.1.3", BuildConfig.VERSION_NAME)

        val forbidden = listOf("firar", "acil durum", "aynen devam", "rahatsız etmeyin", "rahatsiz etmeyin")
        val allTextKeys = listOf(
            "btn_pause", "btn_continue", "btn_end", "pomo_finish_session",
            "stopwatch_pause", "stopwatch_resume", "stopwatch_stop_save",
            "timer_footer_note", "app_name", "version_label", "dev_options_unlocked",
            "focus_unlock_tap_btn", "focus_slide_to_unlock"
        )
        for (lang in listOf("TR", "EN")) {
            for (key in allTextKeys) {
                val txt = TranslationHelper.getTranslation(key, lang)
                val lower = txt.lowercase(Locale.ROOT)
                forbidden.forEach { term ->
                    assertFalse("Forbidden term '$term' in $key ($lang): $txt", lower.contains(term))
                }
                assertFalse("Emoji found in $key ($lang): $txt", txt.any { ch ->
                    Character.isSurrogate(ch) || ch.code in 0x2600..0x27BF
                })
            }
        }

        completeOnboarding("Zeynep", "Sayısal", "YKS")
        composeTestRule.onNodeWithTag("nav_tab_countdown").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("timer_stage_TYT").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("timer_tyt_deneme_chip").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("timer_start_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("timer_focus_lock_btn").assertIsDisplayed()
        assertFalse(
            composeTestRule.onNodeWithTag("timer_focus_lock_btn").fetchSemanticsNode().boundsInRoot
                .overlaps(composeTestRule.onNodeWithTag("timer_pause_btn").fetchSemanticsNode().boundsInRoot)
        )
        composeTestRule.onNodeWithTag("timer_pause_btn").assertTextEquals("Duraklat")
        composeTestRule.onNodeWithTag("timer_pause_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("timer_resume_btn").assertTextEquals("Devam")
        composeTestRule.onNodeWithTag("timer_end_btn").assertTextEquals("Sonlandır")
        composeTestRule.onNodeWithTag("timer_end_btn").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `stopwatch karisik laps offer optional before and after lap subjects without requiring selection`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        db.studySessionDao().clearAllSessions()
        db.dailyNoteDao().clearAllNotes()
        ActiveTimerManager.resetStopwatch(context)

        completeOnboarding("Efe", "Sayısal", "YKS")
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]

        composeTestRule.onNodeWithTag("nav_tab_stopwatch").performClick()
        composeTestRule.waitForIdle()

        // Switch stopwatch to Karisik
        composeTestRule.onNodeWithTag("stopwatch_stage_KARISIK").performClick()
        composeTestRule.waitForIdle()

        // Simulate 120s running -> add lap -> 180s total -> pause
        val snapField = ActiveTimerManager::class.java.getDeclaredField("_snapshot")
        snapField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val snapFlow = snapField.get(ActiveTimerManager) as kotlinx.coroutines.flow.MutableStateFlow<com.example.util.ActiveTimerSnapshot>

        composeTestRule.runOnUiThread {
            ActiveTimerManager.startStopwatch(context, "Karışık")
            snapFlow.value = snapFlow.value.copy(
                stopwatch = snapFlow.value.stopwatch.copy(
                    active = true,
                    isRunning = true,
                    startEpochMs = 0L,
                    accumulatedMs = 120_000L,
                    subject = "Karışık",
                    examStage = "KARISIK"
                )
            )
            vm.addStopwatchLap()
            snapFlow.value = snapFlow.value.copy(
                stopwatch = snapFlow.value.stopwatch.copy(
                    active = true,
                    isRunning = false,
                    startEpochMs = 0L,
                    accumulatedMs = 180_000L,
                    subject = "Karışık",
                    examStage = "KARISIK"
                )
            )
        }
        composeTestRule.waitForIdle()

        // Tap Sonlandir -> dialog shows optional before & after lap sections
        composeTestRule.onNodeWithTag("stopwatch_save_btn").assertTextEquals("Sonlandır")
        composeTestRule.onNodeWithTag("stopwatch_save_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_save_stage_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("stopwatch_karisik_before_lap_section").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("stopwatch_karisik_after_lap_section").performScrollTo().assertIsDisplayed()

        // 1. Confirm WITHOUT choosing optional subjects -> saves single "Karışık" session
        composeTestRule.onNodeWithTag("stopwatch_confirm_save_btn").performClick()
        composeTestRule.waitForIdle()
        val sessionsAfterDefault = db.studySessionDao().getAllSessionsOnce()
        assertEquals(1, sessionsAfterDefault.size)
        assertEquals("Karışık", sessionsAfterDefault.first().subject)
        assertEquals("KARISIK", sessionsAfterDefault.first().examStage)

        // 2. Run again with lap and pick Matematik before lap, Fizik after lap -> splits into 2 sessions
        db.studySessionDao().clearAllSessions()
        composeTestRule.runOnUiThread {
            val baseNow = System.currentTimeMillis()
            ActiveTimerManager.startStopwatch(context, "Karışık")
            snapFlow.value = snapFlow.value.copy(
                stopwatch = snapFlow.value.stopwatch.copy(
                    active = true,
                    isRunning = true,
                    startEpochMs = baseNow - 120_000L,
                    accumulatedMs = 0L,
                    subject = "Karışık",
                    examStage = "KARISIK"
                )
            )
            vm.addStopwatchLap()
        }
        composeTestRule.waitForIdle()
        composeTestRule.runOnUiThread {
            val baseNow = System.currentTimeMillis()
            snapFlow.value = snapFlow.value.copy(
                stopwatch = snapFlow.value.stopwatch.copy(
                    startEpochMs = baseNow - 180_000L
                )
            )
            vm.pauseStopwatch()
        }
        composeTestRule.waitForIdle()
        assertTrue(vm.stopwatchElapsedMillis.value >= 180_000L)
        assertEquals(1, vm.stopwatchLaps.value.size)

        composeTestRule.onNodeWithTag("stopwatch_save_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_save_stage_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("stopwatch_karisik_before_lap_section").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("sw_before_lap_Matematik").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sw_after_lap_Fizik").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_confirm_save_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            runBlocking { db.studySessionDao().getAllSessionsOnce().size == 2 }
        }
        val splitSessions = db.studySessionDao().getAllSessionsOnce()
        assertEquals(2, splitSessions.size)
        assertTrue(splitSessions.any { it.subject == "Matematik" && it.durationSeconds in 118L..125L && it.examStage == "KARISIK" })
        assertTrue(splitSessions.any { it.subject == "Fizik" && it.durationSeconds in 55L..65L && it.examStage == "KARISIK" })
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `focus mode shows distraction-free media controls only when music is active and app includes GPLv3 assets`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        Shadows.shadowOf(audioManager).setIsMusicActive(true)

        // Verify bundled GPLv3 license asset exists and attributes Ali Erdem Şenol (2026)
        val licenseText = context.assets.open("LICENSE.txt").bufferedReader().use { it.readText() }
        assertTrue(licenseText.contains("GNU GENERAL PUBLIC LICENSE"))
        assertTrue(licenseText.contains("Version 3"))
        assertTrue(licenseText.contains("Ali Erdem Şenol"))
        assertTrue(licenseText.contains("2026"))

        completeOnboarding("Emre", "Sayısal", "YKS")
        composeTestRule.onNodeWithTag("nav_tab_pomodoro").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pomo_stage_KARISIK").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pomo_start_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pomo_focus_lock_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.mainClock.advanceTimeBy(5_500L)
        org.robolectric.shadows.ShadowLooper.idleMainLooper(6, java.util.concurrent.TimeUnit.SECONDS)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dark_focus_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dark_focus_digital_clock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dark_focus_media_controls").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dark_focus_media_prev").assertIsDisplayed().assertHasNoClickAction()
        composeTestRule.onNodeWithTag("dark_focus_media_play_pause").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dark_focus_media_next").assertIsDisplayed().assertHasNoClickAction()

        // Sliding center knob skips tracks and tapping center pauses/resumes without exiting focus lock
        composeTestRule.onNodeWithTag("dark_focus_media_play_pause").performTouchInput {
            swipeRight()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dark_focus_media_play_pause").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dark_focus_overlay").assertIsDisplayed()

        Shadows.shadowOf(audioManager).setIsMusicActive(false)
        ActiveTimerManager.resetPomodoro(context)
    }

    @Test
    fun `exam dates default to exact 0000 midnight times for TYT Jun 19 AYT Jun 20 MSU Mar 20 LGS Jun 6 and KPSS Jul 18`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        UserPreferences(context).clear()
        val prefs = UserPreferences(context)

        val tytCal = Calendar.getInstance().apply { timeInMillis = prefs.customTytExamDate }
        assertEquals(2027, tytCal.get(Calendar.YEAR))
        assertEquals(Calendar.JUNE, tytCal.get(Calendar.MONTH))
        assertEquals(19, tytCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, tytCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, tytCal.get(Calendar.MINUTE))
        assertEquals(0, tytCal.get(Calendar.SECOND))

        val aytCal = Calendar.getInstance().apply { timeInMillis = prefs.customAytExamDate }
        assertEquals(2027, aytCal.get(Calendar.YEAR))
        assertEquals(Calendar.JUNE, aytCal.get(Calendar.MONTH))
        assertEquals(20, aytCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, aytCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, aytCal.get(Calendar.MINUTE))
        assertEquals(0, aytCal.get(Calendar.SECOND))

        val msuCal = Calendar.getInstance().apply { timeInMillis = prefs.customMsuExamDate }
        assertEquals(2027, msuCal.get(Calendar.YEAR))
        assertEquals(Calendar.MARCH, msuCal.get(Calendar.MONTH))
        assertEquals(20, msuCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, msuCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, msuCal.get(Calendar.MINUTE))
        assertEquals(0, msuCal.get(Calendar.SECOND))

        val lgsCal = Calendar.getInstance().apply { timeInMillis = prefs.customLgsExamDate }
        assertEquals(2027, lgsCal.get(Calendar.YEAR))
        assertEquals(Calendar.JUNE, lgsCal.get(Calendar.MONTH))
        assertEquals(6, lgsCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, lgsCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, lgsCal.get(Calendar.MINUTE))
        assertEquals(0, lgsCal.get(Calendar.SECOND))

        val kpssCal = Calendar.getInstance().apply { timeInMillis = prefs.customKpssExamDate }
        assertEquals(2027, kpssCal.get(Calendar.YEAR))
        assertEquals(Calendar.JULY, kpssCal.get(Calendar.MONTH))
        assertEquals(18, kpssCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, kpssCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, kpssCal.get(Calendar.MINUTE))
        assertEquals(0, kpssCal.get(Calendar.SECOND))
    }

    @Test
    fun `focus overlay brightness scales with ambient light unless battery saver is active`() {
        // Battery saver forces ultra-low brightness regardless of high lux or light sensor availability
        assertEquals(0.02f, computeFocusOverlayBrightness(lux = 1200f, hasLightSensor = true, isBatterySaver = true), 0.001f)
        // Missing light sensor or disabled auto-brightness falls back to dimmed 0.05f
        assertEquals(0.05f, computeFocusOverlayBrightness(lux = null, hasLightSensor = false, isBatterySaver = false), 0.001f)
        assertEquals(0.05f, computeFocusOverlayBrightness(lux = 900f, hasLightSensor = true, isBatterySaver = false, isAutoBrightnessEnabled = false), 0.001f)
        // Ambient light sensor brightens comfortably in daylight without blinding darkness
        val darkEnv = computeFocusOverlayBrightness(lux = 5f, hasLightSensor = true, isBatterySaver = false)
        val brightEnv = computeFocusOverlayBrightness(lux = 900f, hasLightSensor = true, isBatterySaver = false)
        assertTrue(brightEnv > darkEnv)
        assertTrue(darkEnv >= 0.03f)
        assertTrue(brightEnv <= 0.55f)
    }

    @Test
    fun `periodic report evaluator triggers weekly and monthly summaries when period has data`() {
        val emptyEval = StudyReportEvaluator.evaluatePendingReport(
            sessions = emptyList(),
            notes = emptyList(),
            lastReportedWeekKey = "",
            lastReportedMonthKey = ""
        )
        assertEquals(null, emptyEval)

        // Monday 2026-06-08 after prior week (2026-06-01 .. 2026-06-07) and prior month (2026-05)
        val refCal = Calendar.getInstance().apply {
            set(2026, Calendar.JUNE, 8, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val maySessionCal = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 25, 14, 0, 0)
        }
        val prevWeekSessionCal = Calendar.getInstance().apply {
            set(2026, Calendar.JUNE, 3, 14, 0, 0)
        }
        val sessions = listOf(
            StudySession(
                subject = "Matematik",
                durationSeconds = 3600L,
                sessionType = "POMODORO",
                blocksCompleted = 2,
                dateFormatted = "2026-05-25",
                timestamp = maySessionCal.timeInMillis
            ),
            StudySession(
                subject = "Fizik",
                durationSeconds = 2400L,
                sessionType = "KRONOMETRE",
                dateFormatted = "2026-06-03",
                timestamp = prevWeekSessionCal.timeInMillis
            )
        )

        val monthlyReport = StudyReportEvaluator.evaluatePendingReport(
            sessions = sessions,
            notes = emptyList(),
            lastReportedWeekKey = "",
            lastReportedMonthKey = "",
            nowMillis = refCal.timeInMillis
        )
        assertNotNull(monthlyReport)
        assertEquals(PeriodReportType.MONTHLY, monthlyReport!!.periodType)
        assertEquals(60, monthlyReport.stats.totalAllTimeMinutes)

        val weeklyReport = StudyReportEvaluator.evaluatePendingReport(
            sessions = sessions,
            notes = emptyList(),
            lastReportedWeekKey = "",
            lastReportedMonthKey = monthlyReport.periodKey,
            nowMillis = refCal.timeInMillis
        )
        assertNotNull(weeklyReport)
        assertEquals(PeriodReportType.WEEKLY, weeklyReport!!.periodType)
        assertEquals("2026-06-01", weeklyReport.startDateStr)
        assertEquals("2026-06-07", weeklyReport.endDateStr)
        assertEquals(40, weeklyReport.stats.totalAllTimeMinutes)
    }

    @Test
    fun `pdf report helper produces valid PDF bytes from study stats sessions and notes`() {
        val now = System.currentTimeMillis()
        val sessions = listOf(
            StudySession(
                subject = "Matematik",
                durationSeconds = 3600L,
                sessionType = "POMODORO",
                blocksCompleted = 2,
                examStage = "TYT",
                dateFormatted = "2026-11-18",
                timestamp = now
            )
        )
        val notes = listOf(
            DailyNote(
                dateStr = "2026-11-18",
                noteText = "Olasılık ve Problemler tekrar edildi.",
                studyDurationMinutes = 60,
                subjectBulletsJson = DailyNote.encodeBullets(
                    listOf(
                        AgendaSubjectBullet(
                            subject = "Problem",
                            topic = "Yaş Problemleri",
                            studyType = AgendaSubjectBullet.STUDY_TYPE_PRACTICE,
                            testCount = 3,
                            examStage = "TYT",
                            sourceBook = "Bilgi Sarmal"
                        )
                    )
                ),
                timestamp = now
            )
        )
        val stats = StudyStatsCalculator.compute(sessions, notes, nowMillis = now, firstUsageTimestampMillis = now)
        val baos = ByteArrayOutputStream()
        StudyPdfReportHelper.writePdfReport(
            outputStream = baos,
            data = StudyPdfReportData(
                userName = "Deniz",
                examTarget = "YKS",
                userTrack = "Sayısal",
                lang = "TR",
                stats = stats,
                sessions = sessions,
                notes = notes
            )
        )
        val bytes = baos.toByteArray()
        assertTrue(bytes.size > 500)
        assertEquals("%PDF-", String(bytes, 0, 5, Charsets.US_ASCII))
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `focus lock drag holds at end and unlocks only on release while hiding stopwatch label and timer percent`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ActiveTimerManager.resetStopwatch(context)
        ActiveTimerManager.resetCustomTimer(context)
        completeOnboarding("Can", "Sayısal", "YKS")

        // 1. Countdown Timer Focus Mode hides % completion pill and unlocks only on release
        composeTestRule.onNodeWithTag("nav_tab_countdown").performClick()
        composeTestRule.waitForIdle()

        // Verify contextual side-by-side Full Mock + Branş chips based on TYT vs AYT stage selection
        composeTestRule.onNodeWithTag("timer_start_btn").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("timer_stage_TYT").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("timer_tyt_deneme_chip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("timer_brans_chip").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("timer_ayt_deneme_chip")).fetchSemanticsNodes().size)

        composeTestRule.onNodeWithTag("timer_tyt_deneme_chip").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("timer_full_deneme_card").assertIsDisplayed()
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        assertEquals(165 * 60, vm.timerTotalSeconds.value)

        composeTestRule.onNodeWithTag("timer_stage_AYT").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("timer_ayt_deneme_chip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("timer_brans_chip").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("timer_tyt_deneme_chip")).fetchSemanticsNodes().size)

        composeTestRule.onNodeWithTag("timer_ayt_deneme_chip").performClick()
        composeTestRule.waitForIdle()
        assertEquals(180 * 60, vm.timerTotalSeconds.value)

        composeTestRule.onNodeWithTag("timer_start_btn").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("timer_focus_lock_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.mainClock.advanceTimeBy(5_500L)
        org.robolectric.shadows.ShadowLooper.idleMainLooper(6, java.util.concurrent.TimeUnit.SECONDS)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dark_focus_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dark_focus_digital_clock").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("%0", substring = true).fetchSemanticsNodes().size)

        // First tap reveals unlock icon without unlocking
        composeTestRule.onNodeWithTag("dark_focus_overlay").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dark_focus_unlock_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dark_focus_unlock_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dark_focus_unlock_thumb").assertIsDisplayed()

        // Drag to end WITHOUT releasing -> still locked in overlay!
        composeTestRule.onNodeWithTag("dark_focus_unlock_thumb").performTouchInput {
            down(center)
            moveBy(androidx.compose.ui.geometry.Offset(300f, 0f))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dark_focus_overlay").assertIsDisplayed()
        // Now release at the end -> unlocks cleanly!
        composeTestRule.onNodeWithTag("dark_focus_unlock_thumb").performTouchInput {
            up()
        }
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("dark_focus_overlay")).fetchSemanticsNodes().size)

        // 2. Stopwatch Focus Mode shows digital clock and hides status label ("Kronometre Çalışıyor")
        composeTestRule.onNodeWithTag("nav_tab_stopwatch").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_stage_KARISIK").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_start_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_focus_lock_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(5_500L)
        org.robolectric.shadows.ShadowLooper.idleMainLooper(6, java.util.concurrent.TimeUnit.SECONDS)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dark_focus_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dark_focus_digital_clock").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("Kronometre Çalışıyor").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("Tur eklemek için basılı tut").fetchSemanticsNodes().size)

        composeTestRule.runOnUiThread { vm.clearFocusLock() }
        ActiveTimerManager.resetStopwatch(context)
        ActiveTimerManager.resetCustomTimer(context)
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `stopwatch book switch works in all modes and statistics exports pdf and agenda groups math`(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        db.studySessionDao().clearAllSessions()
        db.dailyNoteDao().clearAllNotes()
        ActiveTimerManager.resetStopwatch(context)

        completeOnboarding("Sude", "Sayısal", "YKS")
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]

        // 1. Stopwatch Subject mode with lap book switch
        composeTestRule.onNodeWithTag("nav_tab_stopwatch").performClick()
        composeTestRule.waitForIdle()
        val snapField = ActiveTimerManager::class.java.getDeclaredField("_snapshot")
        snapField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val snapFlow = snapField.get(ActiveTimerManager) as kotlinx.coroutines.flow.MutableStateFlow<com.example.util.ActiveTimerSnapshot>
        composeTestRule.runOnUiThread {
            val baseNow = System.currentTimeMillis()
            ActiveTimerManager.startStopwatch(context, "Matematik")
            snapFlow.value = snapFlow.value.copy(
                stopwatch = snapFlow.value.stopwatch.copy(
                    active = true,
                    isRunning = true,
                    startEpochMs = baseNow - 100_000L,
                    accumulatedMs = 0L,
                    subject = "Matematik",
                    examStage = "TYT"
                )
            )
            vm.addStopwatchLap()
            snapFlow.value = snapFlow.value.copy(
                stopwatch = snapFlow.value.stopwatch.copy(
                    startEpochMs = baseNow - 160_000L
                )
            )
            vm.pauseStopwatch()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_save_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_allmodes_lap_split_section").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("sw_before_book_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("sw_after_book_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("stopwatch_confirm_save_btn").performClick()
        composeTestRule.waitForIdle()

        // 2. Agenda Math Accordion groups Problem + Geometri into Matematik Toplami
        openAgendaFromHub()

        composeTestRule.onNodeWithTag("agenda_math_chip_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("agenda_math_chip_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("agenda_math_chips_row").assertIsDisplayed()

        // Add Problem (3 tests) + Geometri (2 tests) for today via ViewModel and verify collapsed combined summary (5 Tests)
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        composeTestRule.runOnUiThread {
            vm.saveAgendaEntry(
                dateStr = todayStr,
                studyDurationMinutes = 90,
                subjectBullets = listOf(
                    AgendaSubjectBullet("Problem", "Hız Problemleri", AgendaSubjectBullet.STUDY_TYPE_PRACTICE, testCount = 3, examStage = "TYT"),
                    AgendaSubjectBullet("Geometri", "Üçgenler", AgendaSubjectBullet.STUDY_TYPE_PRACTICE, testCount = 2, examStage = "TYT")
                ),
                noteText = "Matematik blok",
                showToast = false
            )
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeTestRule.onAllNodesWithText("2 kayıt • 5 Test", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        scrollVerticalListToTag("agenda_math_group_toggle")
        composeTestRule.onNodeWithTag("agenda_math_group_toggle").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("2 kayıt • 5 Test", substring = true).performScrollTo().assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("Hız Problemleri").fetchSemanticsNodes().size)

        // Expand math accordion to view Problem & Geometri rows
        composeTestRule.onNodeWithTag("agenda_math_group_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Hız Problemleri").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Üçgenler").performScrollTo().assertIsDisplayed()

        // 3. Statistics PDF export dialog via 3-dot overflow menu
        scrollVerticalListToTag("agenda_back_btn")
        composeTestRule.onNodeWithTag("agenda_back_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_tab_main").performClick()
        composeTestRule.waitForIdle()
        scrollVerticalListToTag("dashboard_stats_detail_btn")
        composeTestRule.onNodeWithTag("dashboard_stats_detail_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stats_more_menu_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stats_menu_export_pdf").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stats_pdf_export_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("stats_pdf_save_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("stats_pdf_share_btn").assertIsDisplayed()
        Unit
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `onboarding shows transparent pencil spotlight without guide step and proceeds to setup`() {
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        composeTestRule.runOnUiThread {
            vm.resetProfileAndOnboarding()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("onboarding_pencil_spotlight").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_pencil_image").performScrollTo().assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("onboarding_next_guide_btn")).fetchSemanticsNodes().size)

        composeTestRule.onNodeWithTag("onboarding_next_step_1").performScrollTo().assertIsDisplayed()
        advancePastOnboardingStep0()

        composeTestRule.onNodeWithTag("onboarding_name_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_start_btn").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `fresh start gating resets after finish and widget save dialog gates until stage and subject chosen`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ActiveTimerManager.resetStopwatch(context)
        ActiveTimerManager.resetCustomTimer(context)
        ActiveTimerManager.resetPomodoro(context)
        completeOnboarding("Lina", "Sayısal", "YKS")
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]

        // 1. All 3 counters start unselected with Start buttons disabled
        composeTestRule.onNodeWithTag("nav_tab_countdown").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("timer_start_btn").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("nav_tab_pomodoro").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pomo_start_btn").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("nav_tab_stopwatch").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_start_btn").assertIsNotEnabled()

        // 2. Selecting TYT + Matematik enables stopwatch, resetting clears back to disabled
        composeTestRule.onNodeWithTag("stopwatch_stage_TYT").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_start_btn").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("stopwatch_subject_Matematik").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_start_btn").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_pause_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_delete_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals("", vm.stopwatchExamStage.value)
        assertEquals("", vm.stopwatchSubject.value)
        composeTestRule.onNodeWithTag("stopwatch_start_btn").assertIsNotEnabled()

        // 3. Simulating widget Kaydet intent opens save dialog with unselected stage & gated confirm button
        val snapField = ActiveTimerManager::class.java.getDeclaredField("_snapshot")
        snapField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val snapFlow = snapField.get(ActiveTimerManager) as kotlinx.coroutines.flow.MutableStateFlow<com.example.util.ActiveTimerSnapshot>
        composeTestRule.runOnUiThread {
            snapFlow.value = snapFlow.value.copy(
                stopwatch = snapFlow.value.stopwatch.copy(
                    active = true,
                    isRunning = false,
                    startEpochMs = 0L,
                    accumulatedMs = 65_000L,
                    subject = "",
                    examStage = ""
                )
            )
            vm.requestOpenStopwatchSaveDialog()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_save_stage_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("stopwatch_confirm_save_btn").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("stopwatch_dialog_stage_KARISIK").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_confirm_save_btn").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()
        ActiveTimerManager.resetStopwatch(context)
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `statistics period switcher highlights and collapsible session history render and export peak metrics`(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        db.studySessionDao().clearAllSessions()
        db.dailyNoteDao().clearAllNotes()

        val now = System.currentTimeMillis()
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStr = fmt.format(Date(now))
        val prevDayCal = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, -2)
        }
        val prevDayStr = fmt.format(prevDayCal.time)

        db.studySessionDao().insertSession(
            StudySession(
                subject = "Fizik",
                durationSeconds = 7200L,
                sessionType = "POMODORO",
                blocksCompleted = 2,
                examStage = "AYT",
                dateFormatted = todayStr,
                timestamp = now
            )
        )
        db.studySessionDao().insertSession(
            StudySession(
                subject = "Türkçe",
                durationSeconds = 1800L,
                sessionType = "KRONOMETRE",
                examStage = "TYT",
                dateFormatted = prevDayStr,
                timestamp = prevDayCal.timeInMillis
            )
        )
        db.dailyNoteDao().insertOrUpdateNote(
            DailyNote(
                dateStr = todayStr,
                noteText = "Fizik ve Paragraf günü",
                studyDurationMinutes = 150,
                subjectBulletsJson = DailyNote.encodeBullets(
                    listOf(
                        AgendaSubjectBullet(
                            subject = "TYT Türkçe",
                            topic = "Paragraf",
                            studyType = AgendaSubjectBullet.STUDY_TYPE_PRACTICE,
                            testCount = 9,
                            examStage = "TYT"
                        )
                    )
                ),
                timestamp = now
            )
        )

        val stats = StudyStatsCalculator.compute(
            sessions = db.studySessionDao().getAllSessionsOnce(),
            notes = db.dailyNoteDao().getAllNotesOnce(),
            nowMillis = now,
            firstUsageTimestampMillis = prevDayCal.timeInMillis
        )
        assertEquals(todayStr, stats.bestDayDateStr)
        assertEquals(150, stats.bestDayMinutes)
        assertEquals("Fizik", stats.topSubjectByTime?.subject)
        assertEquals("TYT Türkçe", stats.topSubjectByTests?.subject)
        assertEquals(9, stats.topSubjectByTests?.totalTests)

        completeOnboarding("Kerem", "Sayısal", "YKS")
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        composeTestRule.runOnUiThread {
            vm.pendingPeriodicReport.value?.let { vm.dismissPeriodicReport(it) }
        }
        composeTestRule.waitForIdle()
        scrollVerticalListToTag("dashboard_stats_detail_btn")
        composeTestRule.onNodeWithTag("dashboard_stats_detail_btn").performClick()
        composeTestRule.waitForIdle()
        // Dismiss periodic report dialog if it arrived concurrently while navigating
        composeTestRule.runOnUiThread {
            vm.pendingPeriodicReport.value?.let { vm.dismissPeriodicReport(it) }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("stats_period_dropdown_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stats_period_TODAY").assertIsDisplayed()
        composeTestRule.onNodeWithTag("stats_period_WEEK").assertIsDisplayed()
        composeTestRule.onNodeWithTag("stats_period_MONTH").assertIsDisplayed()
        composeTestRule.onNodeWithTag("stats_period_ALL").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        scrollVerticalListToTag("stats_highlights_card")
        composeTestRule.onNodeWithTag("stats_highlights_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("stats_best_day_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("stats_longest_subject_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("stats_most_tests_row").assertIsDisplayed()

        // Session history starts collapsed, expands on tap
        scrollVerticalListToTag("stats_sessions_toggle")
        composeTestRule.onNodeWithText("Oturum Geçmişleri (2)").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("KRONOMETRE").fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("stats_sessions_toggle").performClick()
        composeTestRule.waitForIdle()
        scrollVerticalListToTag("stats_notes_toggle")
        composeTestRule.onNodeWithText("Gün Sonları (1)").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `focus mode keeps music controls at top and frameless digital clock below counter with center drag gesture`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        Shadows.shadowOf(audioManager).setIsMusicActive(true)
        ActiveTimerManager.resetStopwatch(context)
        ActiveTimerManager.resetCustomTimer(context)
        completeOnboarding("Arya", "Sayısal", "YKS")
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]

        try {
            composeTestRule.onNodeWithTag("nav_tab_stopwatch").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("stopwatch_stage_TYT").performClick()
            composeTestRule.onNodeWithTag("stopwatch_subject_Matematik").performClick()
            composeTestRule.onNodeWithTag("stopwatch_start_btn").performClick()
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithTag("stopwatch_focus_lock_btn").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.mainClock.advanceTimeBy(5_500L)
            org.robolectric.shadows.ShadowLooper.idleMainLooper(6, java.util.concurrent.TimeUnit.SECONDS)
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithTag("dark_focus_overlay").assertIsDisplayed()
            composeTestRule.onNodeWithTag("dark_focus_digital_clock").assertIsDisplayed()
            composeTestRule.onNodeWithTag("dark_focus_media_controls").assertIsDisplayed()
            composeTestRule.onNodeWithTag("dark_focus_media_play_pause").assertIsDisplayed()

            val mediaBounds = composeTestRule.onNodeWithTag("dark_focus_media_controls").fetchSemanticsNode().boundsInRoot
            val timeBounds = composeTestRule.onNodeWithTag("dark_focus_time_text").fetchSemanticsNode().boundsInRoot
            val clockBounds = composeTestRule.onNodeWithTag("dark_focus_digital_clock").fetchSemanticsNode().boundsInRoot
            assertTrue(mediaBounds.bottom <= timeBounds.top + 1f)
            assertTrue(timeBounds.bottom <= clockBounds.top + 1f)

            // Spring drag left/right on center button completes smoothly without error
            composeTestRule.onNodeWithTag("dark_focus_media_play_pause").performTouchInput {
                swipeRight()
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("dark_focus_media_play_pause").assertIsDisplayed()
        } finally {
            composeTestRule.runOnUiThread { vm.clearFocusLock() }
            Shadows.shadowOf(audioManager).setIsMusicActive(false)
            ActiveTimerManager.resetStopwatch(context)
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `comma separated books parse into distinct entries and paused stopwatch renders Sonlandir cleanly`() {
        assertEquals(
            listOf("Bilgi Sarmal", "3D Yayınları", "Orijinal"),
            SavedBookHelper.parseBookNames("Bilgi Sarmal, 3D Yayınları , Orijinal")
        )
        val saved = SavedBookHelper.upsertBook(
            emptyList(),
            "Bilgi Sarmal, 3D",
            "TYT",
            "Matematik",
            500L
        )
        assertEquals(2, saved.size)
        assertEquals(listOf("3D", "Bilgi Sarmal"), saved.map { it.bookName })

        val context = ApplicationProvider.getApplicationContext<Context>()
        ActiveTimerManager.resetStopwatch(context)
        completeOnboarding("Ece", "Sayısal", "YKS")
        composeTestRule.onNodeWithTag("nav_tab_stopwatch").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_stage_TYT").performClick()
        composeTestRule.onNodeWithTag("stopwatch_subject_Matematik").performClick()
        composeTestRule.onNodeWithTag("stopwatch_start_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_pause_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("stopwatch_save_btn").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sonlandır").assertIsDisplayed()
        ActiveTimerManager.resetStopwatch(context)
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `turkish and math arrows group Paragraf Problem Geometri across stopwatch pomodoro timer and agenda`(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        db.dailyNoteDao().clearAllNotes()
        ActiveTimerManager.resetStopwatch(context)
        ActiveTimerManager.resetCustomTimer(context)
        ActiveTimerManager.resetPomodoro(context)

        completeOnboarding("Bora", "Sayısal", "YKS")
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]

        // 1. Stopwatch: Paragraf sits behind TYT Türkçe toggle
        composeTestRule.onNodeWithTag("nav_tab_stopwatch").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_stage_TYT").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("stopwatch_subject_Paragraf")).fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("stopwatch_subject_TYT Türkçe").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_subject_Paragraf").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals("Paragraf", vm.stopwatchSubject.value)

        // 2. Pomodoro: TYT Türkçe & Matematik arrows work
        composeTestRule.onNodeWithTag("nav_tab_pomodoro").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pomo_stage_TYT").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pomo_subject_TYT Türkçe").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pomo_subject_Paragraf").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals("Paragraf", vm.selectedSubject.value)

        // 3. Countdown Timer: TYT Türkçe expands Paragraf
        composeTestRule.onNodeWithTag("nav_tab_countdown").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("timer_stage_TYT").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("timer_subject_TYT Türkçe").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("timer_subject_Paragraf").assertIsDisplayed()

        // 4. Agenda: both quick chip toggle AND summary bullet accordion for Turkish/Paragraf
        openAgendaFromHub()

        composeTestRule.onNodeWithTag("agenda_turkish_chip_toggle").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("agenda_turkish_chips_row").assertIsDisplayed()

        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        composeTestRule.runOnUiThread {
            vm.saveAgendaEntry(
                dateStr = todayStr,
                studyDurationMinutes = 60,
                subjectBullets = listOf(
                    AgendaSubjectBullet("TYT Türkçe", "Dil Bilgisi", AgendaSubjectBullet.STUDY_TYPE_PRACTICE, testCount = 2, examStage = "TYT"),
                    AgendaSubjectBullet("Paragraf", "Ana Düşünce", AgendaSubjectBullet.STUDY_TYPE_PRACTICE, testCount = 3, examStage = "TYT")
                ),
                noteText = "Türkçe blok",
                showToast = false
            )
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeTestRule.onAllNodes(hasTestTag("agenda_turkish_group_toggle")).fetchSemanticsNodes().isNotEmpty()
        }
        scrollVerticalListToTag("agenda_turkish_group_toggle")
        composeTestRule.onNodeWithTag("agenda_turkish_group_toggle").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("2 kayıt • 5 Test", substring = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("agenda_turkish_group_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Ana Düşünce").performScrollTo().assertIsDisplayed()
        Unit
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `onboarding and settings notification toggles start off and manual agenda save records date`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = UserPreferences(context)
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        composeTestRule.runOnUiThread {
            vm.resetProfileAndOnboarding()
        }
        composeTestRule.waitForIdle()

        advancePastOnboardingStep0()

        scrollVerticalListToTag("onboarding_notifications_card")
        composeTestRule.onNodeWithTag("onboarding_notifications_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_motivation_notif_switch").assertIsOff()
        composeTestRule.onNodeWithTag("onboarding_agenda_notif_switch").assertIsOff()

        // Finish onboarding leaving notifications OFF
        composeTestRule.runOnUiThread {
            vm.saveUserProfile("Nehir", "Sayısal", "YKS", role = UserPreferences.ROLE_STUDENT)
        }
        composeTestRule.waitForIdle()
        assertFalse(vm.isMotivationNotificationEnabled.value)
        assertFalse(vm.isAgendaReminderEnabled.value)

        // Dismiss first-visit tutorial overlays if present, then open Settings
        if (composeTestRule.onAllNodes(hasTestTag("tutorial_skip_btn")).fetchSemanticsNodes().isNotEmpty()) {
            composeTestRule.onNodeWithTag("tutorial_skip_btn").performClick()
            composeTestRule.waitForIdle()
        }
        composeTestRule.runOnUiThread {
            vm.markTutorialSeen("dashboard")
            vm.markTutorialSeen("agenda_hub")
            vm.markTutorialSeen("settings")
            vm.selectMainTab(0)
        }
        composeTestRule.waitForIdle()
        if (composeTestRule.onAllNodes(hasTestTag("nav_tab_main")).fetchSemanticsNodes().isNotEmpty()) {
            composeTestRule.onNodeWithTag("nav_tab_main").performClick()
            composeTestRule.waitForIdle()
        }

        // Settings also displays both switches OFF initially, and toggling ON persists
        composeTestRule.onNodeWithTag("dashboard_more_menu_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Ayarlar").performClick()
        composeTestRule.waitForIdle()

        scrollVerticalListToTag("settings_notifications_card")
        composeTestRule.onNodeWithTag("settings_notifications_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_motivation_notif_switch").assertIsOff()
        composeTestRule.onNodeWithTag("settings_agenda_notif_switch").assertIsOff()

        composeTestRule.runOnUiThread {
            vm.setMotivationNotificationEnabled(true)
            vm.setAgendaReminderEnabled(true)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_motivation_notif_switch").assertIsOn()
        composeTestRule.onNodeWithTag("settings_agenda_notif_switch").assertIsOn()

        // Toggling off and saving manual agenda entry for today records lastManualAgendaSaveDateStr
        composeTestRule.runOnUiThread {
            vm.setMotivationNotificationEnabled(false)
            vm.setAgendaReminderEnabled(false)
        }
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        composeTestRule.runOnUiThread {
            vm.saveAgendaEntry(
                dateStr = todayStr,
                studyDurationMinutes = 30,
                subjectBullets = emptyList(),
                noteText = "Bugün tamam",
                isBulletAutoSave = false
            )
        }
        composeTestRule.waitForIdle()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(todayStr, UserPreferences(vm.getApplication()).lastManualAgendaSaveDateStr)
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `agenda overflow menu opens two shelf bookshelf with accurate counts no spine titles and add edit delete`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        runBlocking {
            db.studySessionDao().clearAllSessions()
            db.dailyNoteDao().clearAllNotes()
        }
        UserPreferences(vm.getApplication()).savedBooksJson = "[]"
        UserPreferences(context).savedBooksJson = "[]"

        completeOnboarding("Zeynep", "Sayısal", "YKS")
        composeTestRule.runOnUiThread {
            vm.refreshPreferencesState()
        }
        composeTestRule.waitForIdle()
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        openAgendaFromHub()

        composeTestRule.onNodeWithTag("agenda_more_menu_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("agenda_menu_bookshelf").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("bookshelf_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bookshelf_tyt_shelf").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bookshelf_ayt_shelf").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bookshelf_tyt_count").assertTextEquals("0 Kitap")
        composeTestRule.onNodeWithTag("bookshelf_ayt_count").assertTextEquals("0 Kitap")

        // Add two comma-separated TYT books from 3-dot overflow menu
        composeTestRule.onNodeWithTag("bookshelf_more_menu_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bookshelf_add_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bookshelf_add_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bookshelf_add_name_input").performTextInput("345 TYT, Orijinal")
        composeTestRule.onNodeWithTag("bookshelf_confirm_add_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("bookshelf_tyt_count").assertTextEquals("2 Kitap")
        // Verify book titles are NOT rendered directly on the spines while inspector is idle
        assertEquals(0, composeTestRule.onAllNodesWithText("345 TYT").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("Orijinal").fetchSemanticsNodes().size)

        // Tap first book spine -> inspector displays title with zero edit button; drag upward to inspector to edit
        composeTestRule.onNodeWithTag("bookshelf_book_tyt_0").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bookshelf_inspector_book_name").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("bookshelf_inspector_edit_btn")).fetchSemanticsNodes().size)

        val bookBounds = composeTestRule.onNodeWithTag("bookshelf_book_tyt_0").fetchSemanticsNode().boundsInRoot
        val inspectorBounds = composeTestRule.onNodeWithTag("bookshelf_inspector_area").fetchSemanticsNode().boundsInRoot
        val dyToInspector = inspectorBounds.center.y - bookBounds.center.y
        composeTestRule.onNodeWithTag("bookshelf_book_tyt_0").performTouchInput {
            down(center)
            moveBy(Offset(0f, -45f))
            moveBy(Offset(0f, dyToInspector + 45f))
            up()
        }
        composeTestRule.waitForIdle()

        // Edit dialog deletes one book cleanly
        composeTestRule.onNodeWithTag("bookshelf_edit_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bookshelf_delete_book_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bookshelf_tyt_count").assertTextEquals("1 Kitap")
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `home removes bookshelf card and swiping quote demotes below stats until next day`() {
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        completeOnboarding("Elif", "Sayısal", "YKS")

        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("dashboard_bookshelf_card")).fetchSemanticsNodes().size)
        scrollVerticalListToTag("dashboard_quote_card")
        val initialQuoteBounds = composeTestRule.onNodeWithTag("dashboard_quote_card").fetchSemanticsNode().boundsInRoot
        scrollVerticalListToTag("dashboard_stats_card")
        val statsBounds = composeTestRule.onNodeWithTag("dashboard_stats_card").fetchSemanticsNode().boundsInRoot
        assertTrue(initialQuoteBounds.bottom <= statsBounds.top + 1f)

        scrollVerticalListToTag("dashboard_quote_card")
        composeTestRule.onNodeWithTag("dashboard_quote_card").performTouchInput {
            swipeRight()
        }
        composeTestRule.waitForIdle()
        assertTrue(vm.isTodayQuoteDemoted.value)

        scrollVerticalListToTag("dashboard_quote_card")
        val demotedQuoteBounds = composeTestRule.onNodeWithTag("dashboard_quote_card").fetchSemanticsNode().boundsInRoot
        val statsBoundsAfter = composeTestRule.onNodeWithTag("dashboard_stats_card").fetchSemanticsNode().boundsInRoot
        assertTrue(demotedQuoteBounds.top >= statsBoundsAfter.bottom - 1f)

        // New day restores quote to top automatically
        composeTestRule.runOnUiThread {
            UserPreferences(vm.getApplication()).quoteDemotedDateStr = "2020-01-01"
            vm.refreshPreferencesState()
        }
        composeTestRule.waitForIdle()
        assertFalse(vm.isTodayQuoteDemoted.value)

        // Verify Akış hub order: To-Do -> Bookshelf -> Agenda -> Weekly Plan (no stats card)
        composeTestRule.onNodeWithTag("nav_tab_agenda").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("agenda_hub_title").assertTextEquals("Akış")
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("agenda_hub_card_stats")).fetchSemanticsNodes().size)
        val todoBounds = composeTestRule.onNodeWithTag("agenda_hub_card_todo").fetchSemanticsNode().boundsInRoot
        val bookshelfHubBounds = composeTestRule.onNodeWithTag("agenda_hub_card_bookshelf").fetchSemanticsNode().boundsInRoot
        val ajandaBounds = composeTestRule.onNodeWithTag("agenda_hub_card_agenda").fetchSemanticsNode().boundsInRoot
        val weeklyPlanBounds = composeTestRule.onNodeWithTag("agenda_hub_card_weekly_plan").fetchSemanticsNode().boundsInRoot
        assertTrue(todoBounds.bottom <= bookshelfHubBounds.top + 1f)
        assertTrue(bookshelfHubBounds.bottom <= ajandaBounds.top + 1f)
        assertTrue(ajandaBounds.bottom <= weeklyPlanBounds.top + 1f)

        composeTestRule.onNodeWithTag("agenda_hub_card_bookshelf").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bookshelf_screen").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `notification times are configurable in onboarding and settings and reflected in scheduler`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        composeTestRule.runOnUiThread {
            vm.resetProfileAndOnboarding()
        }
        composeTestRule.waitForIdle()

        // Navigate from Step 0 to Step 2 where notification setup resides
        advancePastOnboardingStep0(scrollFirst = true)

        // Step 2 shows configurable Motivation (06:00) and Agenda (22:45) time pills
        composeTestRule.onNodeWithTag("onboarding_motivation_time_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("06:00").assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_agenda_time_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("22:45").assertIsDisplayed()

        composeTestRule.runOnUiThread {
            vm.setMotivationNotificationTime(7, 15)
            vm.setAgendaReminderTime(21, 30)
        }
        composeTestRule.waitForIdle()

        val motTrigger = NotificationHelper.computeNextDailyTriggerMillis(7, 15, System.currentTimeMillis())
        val motCal = Calendar.getInstance().apply { timeInMillis = motTrigger }
        assertEquals(7, motCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(15, motCal.get(Calendar.MINUTE))

        val agTrigger = NotificationHelper.computeNextDailyTriggerMillis(21, 30, System.currentTimeMillis())
        val agCal = Calendar.getInstance().apply { timeInMillis = agTrigger }
        assertEquals(21, agCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, agCal.get(Calendar.MINUTE))

        completeOnboarding("Kerem", "Sayısal", "YKS")
        composeTestRule.onNodeWithTag("dashboard_more_menu_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Ayarlar").performClick()
        composeTestRule.waitForIdle()

        scrollVerticalListToTag("settings_motivation_time_btn")
        composeTestRule.onNodeWithTag("settings_motivation_time_btn").assertIsDisplayed()
        composeTestRule.onNodeWithText("07:15").assertIsDisplayed()
        scrollVerticalListToTag("settings_agenda_time_btn")
        composeTestRule.onNodeWithTag("settings_agenda_time_btn").assertIsDisplayed()
        composeTestRule.onNodeWithText("21:30").assertIsDisplayed()
        assertEquals(7, UserPreferences(vm.getApplication()).motivationNotifHour)
        assertEquals(30, UserPreferences(vm.getApplication()).agendaNotifMinute)
        assertEquals(7, vm.motivationNotifHour.value)
        assertEquals(30, vm.agendaNotifMinute.value)
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `bookshelf supports LGS KPSS stages branch clustering publisher field and overflow slider`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        UserPreferences(vm.getApplication()).savedBooksJson = "[]"
        UserPreferences(context).savedBooksJson = "[]"

        // Branch clustering groups same subjects adjacent regardless of insertion order
        val clustered = SavedBookHelper.sortBooksByBranch(
            listOf(
                SavedBookEntry("3D Fizik", "TYT", "TYT Fizik", publisher = "3D"),
                SavedBookEntry("Orijinal Mat", "TYT", "TYT Matematik", publisher = "Orijinal"),
                SavedBookEntry("Palme Fizik", "TYT", "TYT Fizik", publisher = "Palme"),
                SavedBookEntry("345 Mat", "TYT", "TYT Matematik", publisher = "ÜçDörtBeş")
            )
        )
        assertEquals(listOf("Orijinal Mat", "345 Mat", "3D Fizik", "Palme Fizik"), clustered.map { it.bookName })

        // Verify Sayısal track localizes TYT Türkçe -> Türkçe everywhere
        assertEquals("Türkçe", TranslationHelper.localizeSubject("TYT Türkçe", "TR", "Sayısal"))
        assertEquals("Turkish", TranslationHelper.localizeSubject("TYT Türkçe", "EN", "Sayısal"))
        assertEquals("TYT Türkçe", TranslationHelper.localizeSubject("TYT Türkçe", "TR", "Eşit Ağırlık"))

        completeOnboarding("Mert", "Sayısal", "YKS")
        // Verify Stopwatch TYT Türkçe displays "Türkçe" for Sayısal while keeping Paragraf arrow
        composeTestRule.onNodeWithTag("nav_tab_stopwatch").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_stage_TYT").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Türkçe").assertIsDisplayed()

        // Switch exam target to LGS and open Bookshelf
        composeTestRule.runOnUiThread {
            vm.saveUserProfile("Mert", "LGS Genel", "LGS")
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_tab_agenda").performClick()
        composeTestRule.waitForIdle()
        scrollVerticalListToTag("agenda_hub_card_bookshelf")
        composeTestRule.onNodeWithTag("agenda_hub_card_bookshelf").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("LGS Sözel Rafı").assertIsDisplayed()
        composeTestRule.onNodeWithText("LGS Sayısal Rafı").assertIsDisplayed()

        composeTestRule.onNodeWithTag("bookshelf_more_menu_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bookshelf_add_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bookshelf_add_name_input").performTextInput("LGS Master")
        composeTestRule.onNodeWithTag("bookshelf_publisher_input").performTextInput("Okyanus")
        composeTestRule.onNodeWithTag("bookshelf_confirm_add_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("bookshelf_book_tyt_0").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bookshelf_inspector_book_name").assertTextEquals("Okyanus LGS Master")
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("bookshelf_inspector_publisher")).fetchSemanticsNodes().size)

        // Switch to KPSS and verify GY-GK / ALAN shelves
        composeTestRule.runOnUiThread {
            vm.saveUserProfile("Mert", "KPSS Genel", "KPSS")
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Genel Yetenek - Genel Kültür").assertIsDisplayed()
        composeTestRule.onNodeWithText("Eğitim & Alan Rafı").assertIsDisplayed()

        // Overflowing YKS shelf displays bottom horizontal rail slider
        composeTestRule.runOnUiThread {
            vm.saveUserProfile("Mert", "Sayısal", "YKS")
            repeat(15) { i ->
                vm.addBookToLibrary("Kitap $i", "TYT", "TYT Matematik", "Yayın $i")
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bookshelf_tyt_scroll_slider").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `stopwatch save menu supports publisher topic tests and questions with unified publisher book title`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        completeOnboarding("Emre", "Sayısal", "YKS")

        composeTestRule.onNodeWithTag("nav_tab_stopwatch").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_stage_TYT").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_subject_Matematik").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_start_btn").performClick()
        Thread.sleep(80)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_pause_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stopwatch_save_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("stopwatch_save_stage_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("stopwatch_confirm_save_btn").assertIsEnabled()
        composeTestRule.onNodeWithTag("stopwatch_publisher_input").performScrollTo().performTextInput("345")
        composeTestRule.onNodeWithTag("stopwatch_single_book_input").performScrollTo().performTextInput("TYT Matematik")
        composeTestRule.onNodeWithTag("stopwatch_review_topic_input").performScrollTo().performTextInput("Türev")
        composeTestRule.onNodeWithTag("stopwatch_test_count_input").performScrollTo().performTextInput("2")
        composeTestRule.onNodeWithTag("stopwatch_question_count_input").performScrollTo().performTextInput("45")
        composeTestRule.onNodeWithTag("stopwatch_confirm_save_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(
            "Save dialog should close after clicking confirm!",
            0,
            composeTestRule.onAllNodes(hasTestTag("stopwatch_save_stage_dialog")).fetchSemanticsNodes().size
        )

        val rawBooksJson = UserPreferences(vm.getApplication()).savedBooksJson
        val savedBooks = SavedBookHelper.decodeList(rawBooksJson)
        assertTrue(
            "Expected 345 + TYT Matematik in raw=$rawBooksJson vmBooks=${vm.savedBooks.value}",
            savedBooks.any { it.publisher == "345" && it.bookName == "TYT Matematik" && it.displayFullTitle() == "345 TYT Matematik" }
        )

        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val note = runBlocking { AppDatabase.getDatabase(context).dailyNoteDao().getNoteForDateOnce(todayStr) }
        assertNotNull(note)
        val bullets = note!!.getSubjectBullets()
        assertTrue(bullets.any {
            it.sourceBook == "345 TYT Matematik" &&
                it.topic == "Türev" &&
                it.testCount == 2 &&
                it.totalQuestions == 45
        })
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `bookshelf overflow sync toggle and drag completion moves book to student completed statistics`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        completeOnboarding("Zeynep", "Sayısal", "YKS")

        composeTestRule.runOnUiThread {
            vm.addBookToLibrary("Paragraf Soru Bankası", "TYT", "Paragraf", "Bilgi Sarmal")
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nav_tab_agenda").performClick()
        composeTestRule.waitForIdle()
        scrollVerticalListToTag("agenda_hub_card_bookshelf")
        composeTestRule.onNodeWithTag("agenda_hub_card_bookshelf").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("bookshelf_tyt_count").assertTextEquals("1 Kitap")
        composeTestRule.onNodeWithTag("bookshelf_complete_drop_zone").assertIsDisplayed()

        // Toggle sync books off via 3-dot overflow menu -> backup omits savedBooksJson
        composeTestRule.onNodeWithTag("bookshelf_more_menu_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bookshelf_sync_toggle_menu_item").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertFalse(UserPreferences(vm.getApplication()).includeBooksInSync)
        val syncJsonWithoutBooks = runBlocking {
            BackupHelper.createBackupJson(
                context = vm.getApplication(),
                sessions = emptyList(),
                customTimers = emptyList(),
                dailyNotes = emptyList(),
                includeBooks = UserPreferences(vm.getApplication()).includeBooksInSync
            )
        }
        assertFalse(syncJsonWithoutBooks.contains("Paragraf Soru Bankası"))

        // Select book and tap completion box -> moves out of active shelf into Completed Books
        composeTestRule.onNodeWithTag("bookshelf_book_tyt_0").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bookshelf_inspector_book_name").assertTextEquals("Bilgi Sarmal Paragraf Soru Bankası")
        composeTestRule.onNodeWithTag("bookshelf_complete_drop_zone").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bookshelf_tyt_count").assertTextEquals("0 Kitap")

        // Open Student Detailed Statistics and verify Bitirilen Kitaplar card displays unified publisher + book name
        composeTestRule.onNodeWithTag("bookshelf_back_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_tab_main").performClick()
        composeTestRule.waitForIdle()
        scrollVerticalListToTag("dashboard_stats_card")
        composeTestRule.onNodeWithTag("dashboard_stats_card").performClick()
        composeTestRule.waitForIdle()

        scrollVerticalListToTag("stats_completed_books_card")
        composeTestRule.onNodeWithTag("stats_completed_books_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bilgi Sarmal Paragraf Soru Bankası").assertIsDisplayed()
        scrollVerticalListToTag("stats_license_footer")
        composeTestRule.onNodeWithTag("stats_license_footer").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `parent dashboard simplifies metrics hides motivation notifications and uses gun kaldi for msu`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = UserPreferences(context)
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]

        // Seed student notes & sessions then capture student snapshot
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        runBlocking {
            val db = AppDatabase.getDatabase(context)
            db.studySessionDao().insertSession(
                StudySession(
                    subject = "TYT Matematik",
                    durationSeconds = 3600,
                    sessionType = "KRONOMETRE",
                    examStage = "TYT",
                    timestamp = System.currentTimeMillis()
                )
            )
            db.dailyNoteDao().insertOrUpdateNote(
                DailyNote(
                    dateStr = todayStr,
                    noteText = "Güzel geçti",
                    studyDurationMinutes = 60,
                    subjectBulletsJson = DailyNote.encodeBullets(
                        listOf(
                            AgendaSubjectBullet(
                                subject = "TYT Matematik",
                                topic = "Fonksiyonlar",
                                studyType = AgendaSubjectBullet.STUDY_TYPE_PRACTICE,
                                testCount = 3,
                                totalQuestions = 60,
                                examStage = "TYT"
                            )
                        )
                    )
                )
            )
            val snapJson = BackupHelper.createStudentSnapshotJson(vm.getApplication(), "OgrenciTel", "Deniz")
            val savedSnap = BackupHelper.saveParentStudentSnapshot(vm.getApplication(), snapJson)
            assertNotNull(savedSnap)
        }

        // Parent role blocks Daily Motivation notification trigger
        prefs.userRole = UserPreferences.ROLE_PARENT
        prefs.isMotivationNotificationEnabled = true
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val beforeParentNotifCount = Shadows.shadowOf(nm).allNotifications.size
        DailyReminderReceiver().onReceive(context, Intent(NotificationHelper.ACTION_DAILY_MOTIVATION))
        assertEquals(beforeParentNotifCount, Shadows.shadowOf(nm).allNotifications.size)

        // Parent exam countdown never renders Şafak for MSÜ
        val msuParentText = ExamWidgetUpdater.formatCountdownText("MSÜ 2027", 96L, isTr = true, isParent = true)
        assertEquals("96 gün kaldı", msuParentText)
        assertFalse(msuParentText.contains("Şafak"))

        composeTestRule.runOnUiThread {
            vm.saveUserProfile("Ayşe", "Sayısal", "YKS", role = UserPreferences.ROLE_PARENT)
            vm.refreshPreferencesState()
        }
        composeTestRule.waitForIdle()

        // Verify waiting text is "Öğrenci bekleniyor" and pd_stage_breakdown does not exist
        assertNotNull("Parent snapshot should be loaded in ViewModel", vm.parentSnapshot.value)
        composeTestRule.onNodeWithTag("parent_dashboard_screen").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("pd_stage_breakdown")).fetchSemanticsNodes().size)
        assertTrue(TranslationHelper.getTranslation("parent_wifi_listen_active", "TR") == "Öğrenci bekleniyor")

        // Student agenda starts expanded by default and displays daily per-subject question counts
        if (composeTestRule.onAllNodes(hasTestTag("parent_agenda_daily_questions_$todayStr")).fetchSemanticsNodes().isEmpty()) {
            if (composeTestRule.onAllNodes(hasTestTag("parent_agenda_toggle")).fetchSemanticsNodes().isEmpty()) {
                scrollVerticalListToTag("parent_agenda_toggle")
            }
            composeTestRule.onNodeWithTag("parent_agenda_toggle").performClick()
            composeTestRule.waitForIdle()
        }
        scrollVerticalListToTag("parent_agenda_daily_questions_$todayStr")
        composeTestRule.onNodeWithTag("parent_agenda_daily_questions_$todayStr").assertIsDisplayed()
        composeTestRule.onNodeWithText("TYT Matematik: 60 Soru").assertIsDisplayed()

        // Verify Parent Settings hides daily notification card
        composeTestRule.onNodeWithTag("parent_more_menu_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("parent_settings_menu").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("settings_notifications_card")).fetchSemanticsNodes().size)
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `settings bug report dialog shows privacy notice github issues link and hides filename`() {
        completeOnboarding("Can", "Sayısal", "YKS")
        composeTestRule.onNodeWithTag("dashboard_more_menu_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Ayarlar").performClick()
        composeTestRule.waitForIdle()

        scrollVerticalListToTag("settings_license_footer")
        repeat(7) {
            composeTestRule.onNodeWithTag("settings_license_footer").performClick()
        }
        composeTestRule.waitForIdle()

        scrollVerticalListToTag("bug_report_btn")
        composeTestRule.onNodeWithTag("bug_report_btn").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodes(hasTestTag("bug_report_github_btn")).fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithText(TranslationHelper.getTranslation("bug_report_privacy_note", "TR")).assertIsDisplayed()
        composeTestRule.onNodeWithTag("bug_report_github_btn").performScrollTo().assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("diag_report_", substring = true).fetchSemanticsNodes().size)
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `floating pill bottom bar hides labels at rest and shows tooltip on long press`() {
        completeOnboarding("Ece", "Sayısal", "YKS")

        composeTestRule.onNodeWithTag("floating_pill_bottom_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_main").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_agenda").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_countdown").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_pomodoro").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_stopwatch").assertIsDisplayed()
        val inBottomBar = androidx.compose.ui.test.hasAnyAncestor(hasTestTag("floating_pill_bottom_bar"))
        assertEquals(0, composeTestRule.onAllNodes(androidx.compose.ui.test.hasText("Ana Sayfa") and inBottomBar).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodes(androidx.compose.ui.test.hasText("Akış") and inBottomBar).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodes(androidx.compose.ui.test.hasText("Ajanda") and inBottomBar).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodes(androidx.compose.ui.test.hasText("Geri Sayım") and inBottomBar).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodes(androidx.compose.ui.test.hasText("Pomodoro") and inBottomBar).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodes(androidx.compose.ui.test.hasText("Kronometre") and inBottomBar).fetchSemanticsNodes().size)

        composeTestRule.onNodeWithTag("nav_tab_main").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_tooltip_main").assertIsDisplayed()
        composeTestRule.onNodeWithText("Ana Sayfa").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `first visit shows interactive tutorial overlay and backup round trip preserves visited pages`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        completeOnboarding("Kerem", "Sayısal", "YKS", markTutorialsSeen = false)

        composeTestRule.onNodeWithTag("tutorial_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tutorial_next_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tutorial_skip_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("tutorial_overlay")).fetchSemanticsNodes().size)

        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        assertTrue(vm.hasSeenTutorial("dashboard"))

        val backupJson = runBlocking { vm.exportBackupJson() }
        assertTrue(backupJson.contains("completedTutorials"))
        assertTrue(backupJson.contains("dashboard"))

        // Clear local tutorial state and restore backup
        UserPreferences(vm.getApplication()).completedTutorialsJson = "[]"
        composeTestRule.runOnUiThread { vm.refreshPreferencesState() }
        composeTestRule.waitForIdle()
        assertFalse(vm.hasSeenTutorial("dashboard"))

        val restored = runBlocking { vm.importBackupJson(backupJson) }
        assertTrue(restored)
        assertTrue(vm.hasSeenTutorial("dashboard"))
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `todo notebook adds and toggles task and weekly planner creates study item`() {
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        completeOnboarding("Zeynep", "Dil", "YKS")

        composeTestRule.onNodeWithTag("nav_tab_agenda").performClick()
        composeTestRule.waitForIdle()
        scrollVerticalListToTag("agenda_hub_card_todo")
        composeTestRule.onNodeWithTag("agenda_hub_card_todo").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("todo_notebook_sheet").assertIsDisplayed()

        // Past dates disabled on today; moving forward enables back and Bugüne Dön
        composeTestRule.onNodeWithTag("todo_prev_day_btn").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("todo_next_day_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("todo_prev_day_btn").assertIsEnabled()
        composeTestRule.onNodeWithTag("todo_today_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("todo_prev_day_btn").assertIsNotEnabled()

        composeTestRule.onNodeWithTag("todo_input_field").performTextInput("Paragraf 20 soru")
        composeTestRule.onNodeWithTag("todo_add_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, vm.todoTasks.value.size)
        assertFalse(vm.todoTasks.value.first().isDone)

        val addedId = vm.todoTasks.value.first().id
        composeTestRule.onNodeWithTag("todo_item_$addedId").performClick()
        composeTestRule.waitForIdle()
        assertTrue(vm.todoTasks.value.first().isDone)

        composeTestRule.onNodeWithTag("todo_back_btn").performClick()
        composeTestRule.waitForIdle()

        scrollVerticalListToTag("agenda_hub_card_weekly_plan")
        composeTestRule.onNodeWithTag("agenda_hub_card_weekly_plan").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("weekly_plan_fab").performClick()
        composeTestRule.waitForIdle()

        // Verify no hardcoded 09:00 / 10:00 default times appear in editor
        assertEquals(0, composeTestRule.onAllNodesWithText("09:00").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("10:00").fetchSemanticsNodes().size)

        // Dil track exposes YDT stage; choose Genel Deneme and fill detail fields
        composeTestRule.onNodeWithText("YDT").performClick()
        composeTestRule.onNodeWithText("Genel Deneme").performClick()
        composeTestRule.onNodeWithTag("weekly_plan_topic_input").performScrollTo().performTextInput("Reading")
        composeTestRule.onNodeWithTag("weekly_plan_questions_input").performScrollTo().performTextInput("40")
        composeTestRule.onNodeWithTag("weekly_plan_minutes_input").performScrollTo().performTextInput("75")
        composeTestRule.onNodeWithTag("weekly_plan_save_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, vm.weeklyPlans.value.size)
        val savedPlan = vm.weeklyPlans.value.first()
        assertEquals("YDT", savedPlan.examStage)
        assertEquals("", savedPlan.startTime)
        assertEquals("", savedPlan.endTime)
        assertEquals("Reading", savedPlan.topic)
        assertEquals(40, savedPlan.targetQuestions)
        assertEquals(75, savedPlan.targetMinutes)
    }

    @Test
    fun `todoTaskHelper round trips and merges by updatedAt`() {
        val base = com.example.data.model.TodoTaskHelper.addTask(emptyList(), "Matematik tekrar", "2026-12-21")
        assertEquals(1, base.size)
        val toggled = com.example.data.model.TodoTaskHelper.toggleTask(base, base.first().id)
        assertTrue(toggled.first().isDone)
        val encoded = com.example.data.model.TodoTaskHelper.encodeList(toggled)
        val decoded = com.example.data.model.TodoTaskHelper.decodeList(encoded)
        assertEquals(1, decoded.size)
        assertTrue(decoded.first().isDone)
        assertEquals("2026-12-21", decoded.first().dateKey)
    }

    @Test
    fun `weeklyPlanAndTutorialHelpers round trip and sort by time`() {
        val defaultPlan = com.example.data.model.WeeklyPlanItem(
            id = "p0",
            dateKey = "2026-12-21",
            examStage = "TYT",
            entryType = com.example.data.model.WeeklyPlanItem.TYPE_SUBJECT,
            subject = "Türkçe",
            topic = "Paragraf",
            targetQuestions = 30,
            targetMinutes = 40,
            priority = com.example.data.model.WeeklyPlanItem.PRIORITY_HIGH
        )
        assertEquals("", defaultPlan.startTime)
        assertEquals("", defaultPlan.endTime)

        val itemLate = com.example.data.model.WeeklyPlanItem(
            id = "p2",
            dateKey = "2026-12-21",
            examStage = "AYT",
            entryType = com.example.data.model.WeeklyPlanItem.TYPE_BRANCH_MOCK,
            subject = "Fizik",
            startTime = "14:00",
            endTime = "15:00"
        )
        val itemEarly = com.example.data.model.WeeklyPlanItem(
            id = "p1",
            dateKey = "2026-12-21",
            examStage = "TYT",
            entryType = com.example.data.model.WeeklyPlanItem.TYPE_SUBJECT,
            subject = "Matematik",
            startTime = "09:00",
            endTime = "10:30"
        )
        val list = com.example.data.model.WeeklyPlanHelper.upsertItem(listOf(defaultPlan, itemLate), itemEarly)
        val encoded = com.example.data.model.WeeklyPlanHelper.encodeList(list)
        val decoded = com.example.data.model.WeeklyPlanHelper.decodeList(encoded)
        assertEquals(listOf("p1", "p2", "p0"), decoded.map { it.id })
        assertEquals("Paragraf", decoded.last().topic)
        assertEquals(30, decoded.last().targetQuestions)
        assertEquals(40, decoded.last().targetMinutes)
        assertEquals(com.example.data.model.WeeklyPlanItem.PRIORITY_HIGH, decoded.last().priority)
        assertEquals(7, com.example.data.model.WeeklyPlanHelper.currentWeekDates("2026-12-21").size)

        val tutEncoded = com.example.data.model.WeeklyPlanHelper.encodeTutorialSet(setOf("dashboard", "todo", "weekly_plan"))
        val tutDecoded = com.example.data.model.WeeklyPlanHelper.decodeTutorialSet(tutEncoded)
        assertEquals(setOf("dashboard", "todo", "weekly_plan"), tutDecoded)
    }

    @Test
    fun `theme palettes resolve distinct widgets and tab 4 persists`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = UserPreferences(context)
        prefs.clear()

        // Default palette is MATERIAL (#E82555), and tab 4 (Kronometre) persists without clamping
        assertEquals(UserPreferences.PALETTE_MATERIAL, prefs.appThemePalette)
        assertEquals("#E82555", prefs.appAccentColorHex)
        prefs.selectedMainTab = 4
        assertEquals(4, prefs.selectedMainTab)

        // Verify Bozkır anchors #EDD19E and #E5BF88 harmony and Sübye/Gökçe/Ayder resolve distinct non-dark themes
        prefs.appThemePalette = UserPreferences.PALETTE_BOZKIR
        val bozkirWidget = ExamWidgetUpdater.resolveWidgetTheme(context)
        assertFalse(bozkirWidget.isDark)
        assertEquals(0xFFEDD19E.toInt(), bozkirWidget.pillBackgroundColor)

        prefs.appThemePalette = UserPreferences.PALETTE_SUBYE
        assertEquals(0xFF7D5A44.toInt(), ExamWidgetUpdater.resolveWidgetTheme(context).primaryColor)

        prefs.appThemePalette = UserPreferences.PALETTE_GOKCE
        assertEquals(0xFF2E7BB8.toInt(), ExamWidgetUpdater.resolveWidgetTheme(context).primaryColor)

        prefs.appThemePalette = UserPreferences.PALETTE_AYDER
        assertEquals(0xFF3B7A57.toInt(), ExamWidgetUpdater.resolveWidgetTheme(context).primaryColor)

        // Ensure zero "simsiyah" remains and dark mode explicitly mentions pure black ("saf siyah")
        val themeDesc = TranslationHelper.getTranslation("theme_section_desc", "TR").lowercase(Locale.ROOT)
        assertFalse(themeDesc.contains("simsiyah"))
        assertTrue(themeDesc.contains("saf siyah"))

        prefs.clear()
    }

    @Test
    fun `all five palettes resolve pure black directly in dark mode`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = UserPreferences(context)
        prefs.clear()

        val allPalettes = listOf(
            UserPreferences.PALETTE_MATERIAL,
            UserPreferences.PALETTE_SUBYE,
            UserPreferences.PALETTE_GOKCE,
            UserPreferences.PALETTE_AYDER,
            UserPreferences.PALETTE_BOZKIR
        )
        allPalettes.forEach { palette ->
            prefs.appThemePalette = palette
            prefs.appThemeMode = "DARK"
            val darkTheme = ExamWidgetUpdater.resolveWidgetTheme(context)
            assertTrue("Expected dark mode for $palette", darkTheme.isDark)
            assertTrue("Expected pure black for $palette", darkTheme.isPitchBlack)
            assertEquals("Expected Color.BLACK for $palette", Color.BLACK, darkTheme.backgroundColor)
        }

        prefs.clear()
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h1600dp")
    fun `countdown and pomodoro screens show uniform header titles matching stopwatch`() {
        completeOnboarding("Elif", "Sayısal", "YKS")

        composeTestRule.onNodeWithTag("nav_tab_countdown").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("timer_header_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("timer_header_title").assertTextEquals("Geri Sayım")

        composeTestRule.onNodeWithTag("nav_tab_pomodoro").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pomo_header_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pomo_header_title").assertTextEquals("Pomodoro")

        composeTestRule.onNodeWithTag("nav_tab_stopwatch").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Kronometre").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h1600dp")
    fun `backup tab shows interactive tutorial on first visit and marks backup seen`() {
        composeTestRule.runOnUiThread {
            val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
            listOf(
                "dashboard", "agenda_hub", "countdown", "pomodoro", "timers", "stopwatch", "focus_mode", "agenda",
                "todo", "weekly_plan", "bookshelf", "stats", "settings"
            ).forEach { vm.markTutorialSeen(it) }
        }
        completeOnboarding("Can", "Sayısal", "YKS", markTutorialsSeen = false)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dashboard_more_menu_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Ayarlar").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_tab_1").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tutorial_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithText("JSON Yedekleme ve Geri Yükleme").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tutorial_next_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Otomatik Wi-Fi Eşitleme").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tutorial_next_btn").performClick()
        composeTestRule.waitForIdle()

        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        assertTrue(vm.completedTutorials.value.contains("backup"))
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h1600dp")
    fun `onboarding step 1 allows selecting theme palette and mode without exiting setup`() {
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        composeTestRule.runOnUiThread {
            vm.resetProfileAndOnboarding()
        }
        composeTestRule.waitForIdle()

        advancePastOnboardingStep0(scrollFirst = true)

        composeTestRule.onNodeWithTag("onboarding_theme_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_palette_SUBYE").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("onboarding_theme_mode_DARK").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertFalse(vm.isOnboarded.value)
        assertEquals(UserPreferences.PALETTE_SUBYE, vm.themePalette.value)
        assertEquals("DARK", vm.themeMode.value)
        composeTestRule.onNodeWithTag("onboarding_start_btn").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w915dp-h412dp")
    fun `landscape mode renders vertical pill rail on left side`() {
        completeOnboarding("Deniz", "Sayısal", "YKS")
        composeTestRule.onNodeWithTag("landscape_vertical_nav_rail").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("floating_pill_bottom_bar")).fetchSemanticsNodes().size)
        val railBounds = composeTestRule.onNodeWithTag("landscape_vertical_nav_rail").fetchSemanticsNode().boundsInRoot
        assertTrue("Expected vertical rail on left edge, got left=${railBounds.left}", railBounds.left < 120f)
        assertTrue("Expected rail taller than wide", railBounds.height > railBounds.width)
        composeTestRule.onNodeWithTag("nav_tab_agenda").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("agenda_hub_screen").assertIsDisplayed()
    }

    @Test
    fun `mergeBooks and repository mergeBookReferencesInNotes preserve all bullet activity`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        db.dailyNoteDao().clearAllNotes()
        val repo = StudyRepository(db.studySessionDao(), db.customTimerDao(), db.dailyNoteDao())

        val source = SavedBookEntry(bookName = "Paragraf", publisher = "Apotemi", examStage = "TYT", subject = "TYT Türkçe", lastUsedAt = 100L)
        val target = SavedBookEntry(bookName = "Paragraf Yeni", publisher = "Apotemi", examStage = "TYT", subject = "TYT Türkçe", lastUsedAt = 200L)
        val mergedBooks = SavedBookHelper.mergeBooks(listOf(source, target), source, target, mergedAt = 500L)
        assertEquals(1, mergedBooks.size)
        assertEquals("Paragraf Yeni", mergedBooks.first().bookName)
        assertEquals(500L, mergedBooks.first().lastUsedAt)

        db.dailyNoteDao().insertOrUpdateNote(
            DailyNote(
                dateStr = "2026-12-28",
                noteText = "Paragraf günü",
                subjectBulletsJson = DailyNote.encodeBullets(
                    listOf(
                        AgendaSubjectBullet("Paragraf", "Ana Fikir", AgendaSubjectBullet.STUDY_TYPE_PRACTICE, testCount = 3, totalQuestions = 42, examStage = "TYT", sourceBook = "Apotemi Paragraf"),
                        AgendaSubjectBullet("Paragraf", "Yapı", AgendaSubjectBullet.STUDY_TYPE_PRACTICE, testCount = 2, totalQuestions = 28, examStage = "TYT", sourceBook = "Paragraf")
                    )
                ),
                studyDurationMinutes = 60,
                timestamp = 1000L
            )
        )
        val updatedCount = repo.mergeBookReferencesInNotes(
            sourceTitlesLower = setOf("apotemi paragraf", "paragraf"),
            targetTitle = "Apotemi Paragraf Yeni"
        )
        assertEquals(2, updatedCount)
        val reloaded = db.dailyNoteDao().getNoteForDateOnce("2026-12-28")!!
        val bullets = reloaded.getSubjectBullets()
        assertEquals(2, bullets.size)
        assertEquals(3, bullets[0].testCount)
        assertEquals(42, bullets[0].totalQuestions)
        assertEquals("Apotemi Paragraf Yeni", bullets[0].sourceBook)
        assertEquals(2, bullets[1].testCount)
        assertEquals(28, bullets[1].totalQuestions)
        assertEquals("Apotemi Paragraf Yeni", bullets[1].sourceBook)
    }

    @Test
    fun `todoTask reminder fields round trip and preserve backward compatibility`() {
        val withReminder = com.example.data.model.TodoTaskHelper.addTask(
            emptyList(), "Deneme çöz", "2026-12-29", reminderHour = 9, reminderMinute = 5
        )
        assertTrue(withReminder.first().hasReminder)
        assertEquals("09:05", withReminder.first().formattedReminderTime())
        val decoded = com.example.data.model.TodoTaskHelper.decodeList(
            com.example.data.model.TodoTaskHelper.encodeList(withReminder)
        )
        assertEquals(9, decoded.first().reminderHour)
        assertEquals(5, decoded.first().reminderMinute)

        val legacyJson = """[{"id":"old1","title":"Eski görev","dateKey":"2026-12-29","isDone":false,"updatedAt":123}]"""
        val legacyDecoded = com.example.data.model.TodoTaskHelper.decodeList(legacyJson)
        assertEquals(1, legacyDecoded.size)
        assertFalse(legacyDecoded.first().hasReminder)
        assertEquals(null, legacyDecoded.first().formattedReminderTime())
    }

    @Test
    fun `turkish trial localization never leaks branch and agenda hub tutorial exists`() {
        assertEquals("Branş", TranslationHelper.localizeTrialType("BRANCH", "TR"))
        assertEquals("Branş", TranslationHelper.localizeTrialType("branch", "TR"))
        assertEquals("Subject Mock", TranslationHelper.localizeTrialType("BRANCH", "EN"))
        val agendaHubSteps = com.example.ui.components.TutorialCatalog.stepsFor(
            com.example.ui.components.TutorialCatalog.KEY_AGENDA_HUB
        )
        assertTrue(agendaHubSteps.isNotEmpty())
        val backupSteps = com.example.ui.components.TutorialCatalog.stepsFor(
            com.example.ui.components.TutorialCatalog.KEY_BACKUP
        )
        assertTrue(backupSteps.any {
            TranslationHelper.getTranslation(it.titleKey, "TR").contains("Otomatik Wi-Fi")
        })
    }

    @Test
    fun `isIdleForAutoLanSync blocks sync while editing agenda or timer is active`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        composeTestRule.runOnUiThread {
            vm.saveUserProfile("Kerem", "Sayısal", "YKS", role = UserPreferences.ROLE_STUDENT)
            vm.setAgendaEditing(false)
        }
        ActiveTimerManager.resetStopwatch(context)
        ActiveTimerManager.resetCustomTimer(context)
        ActiveTimerManager.resetPomodoro(context)
        composeTestRule.waitForIdle()
        assertTrue(vm.isIdleForAutoLanSync())

        composeTestRule.runOnUiThread { vm.setAgendaEditing(true) }
        composeTestRule.waitForIdle()
        assertFalse(vm.isIdleForAutoLanSync())

        composeTestRule.runOnUiThread { vm.setAgendaEditing(false) }
        ActiveTimerManager.startStopwatch(context, "Matematik")
        composeTestRule.waitForIdle()
        assertFalse(vm.isIdleForAutoLanSync())
        ActiveTimerManager.resetStopwatch(context)
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h1400dp")
    fun `agenda repeating stepper disables minus at minimum value`() {
        completeOnboarding("Ali", "Sayısal", "YKS")
        openAgendaFromHub()
        scrollVerticalListToTag("agenda_type_practice_btn")
        composeTestRule.onNodeWithTag("agenda_type_practice_btn").performClick()
        composeTestRule.waitForIdle()
        scrollVerticalListToTag("agenda_test_minus_btn")
        composeTestRule.onNodeWithTag("agenda_test_minus_btn").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("agenda_test_plus_btn").assertIsEnabled()
    }

    @Test
    fun `session time splitter splits across midnight preserving exact duration`() {
        val tz = java.util.TimeZone.getTimeZone("Europe/Istanbul")
        val cal = java.util.Calendar.getInstance(tz).apply {
            set(2026, java.util.Calendar.DECEMBER, 29, 23, 40, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val startMs = cal.timeInMillis
        val endMs = startMs + 55L * 60L * 1000L // 23:40 -> 00:35 next day (3300s)
        val base = StudySession(
            subject = "Matematik",
            durationSeconds = 3300L,
            sessionType = "STOPWATCH",
            blocksCompleted = 2,
            timestamp = endMs,
            dateFormatted = "2026-12-30"
        )
        val slices = com.example.util.SessionTimeSplitter.splitSessionAcrossMidnights(
            baseSession = base,
            startEpochMs = startMs,
            endEpochMs = endMs,
            timeZone = tz
        )
        assertEquals(2, slices.size)
        assertEquals("2026-12-29", slices[0].dateFormatted)
        assertEquals(1200L, slices[0].durationSeconds)
        assertEquals(0, slices[0].blocksCompleted)
        assertEquals("2026-12-30", slices[1].dateFormatted)
        assertEquals(2100L, slices[1].durationSeconds)
        assertEquals(2, slices[1].blocksCompleted)
        assertEquals(3300L, slices.sumOf { it.durationSeconds })

        // Same-day session remains a single slice
        val sameDayStart = startMs - 30L * 60L * 1000L
        val sameDayEnd = startMs - 10L * 60L * 1000L
        val sameSlices = com.example.util.SessionTimeSplitter.splitSessionAcrossMidnights(
            baseSession = base.copy(durationSeconds = 1200L, timestamp = sameDayEnd),
            startEpochMs = sameDayStart,
            endEpochMs = sameDayEnd,
            timeZone = tz
        )
        assertEquals(1, sameSlices.size)
        assertEquals("2026-12-29", sameSlices[0].dateFormatted)
        assertEquals(1200L, sameSlices[0].durationSeconds)
    }

    @Test
    fun `saved book helper preserves addedAt on json round trip merge and uncomplete`() {
        val older = SavedBookEntry(
            bookName = "Soru Bankası",
            examStage = "TYT",
            subject = "TYT Matematik",
            publisher = "345",
            lastUsedAt = 5000L,
            isCompleted = false,
            addedAt = 1000L
        )
        val newer = SavedBookEntry(
            bookName = "Soru Bankası Yeni",
            examStage = "TYT",
            subject = "TYT Matematik",
            publisher = "345",
            lastUsedAt = 6000L,
            isCompleted = true,
            completedAt = 9000L,
            addedAt = 3000L
        )
        val encoded = SavedBookHelper.encodeList(listOf(older, newer))
        val decoded = SavedBookHelper.decodeList(encoded)
        assertEquals(1000L, decoded[0].addedAt)
        assertEquals(3000L, decoded[1].addedAt)

        // Legacy JSON missing addedAt falls back to lastUsedAt
        val legacyJson = """[{"bookName":"Eski","examStage":"TYT","subject":"TYT Matematik","publisher":"","lastUsedAt":4242}]"""
        assertEquals(4242L, SavedBookHelper.decodeList(legacyJson).first().addedAt)

        // Merge preserves earliest non-zero addedAt
        val merged = SavedBookHelper.mergeBooks(listOf(older, newer), older, newer)
        assertEquals(1, merged.size)
        assertEquals(1000L, merged.first().addedAt)

        // Uncomplete clears completion while preserving addedAt
        val restored = SavedBookHelper.uncompleteBook(merged, merged.first(), restoredAt = 12000L)
        assertFalse(restored.first().isCompleted)
        assertEquals(0L, restored.first().completedAt)
        assertEquals(1000L, restored.first().addedAt)
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `akis hub shows incomplete badges for todo and bookshelf and hides stats`() {
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        completeOnboarding("Deniz", "Sayısal", "YKS")
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        composeTestRule.runOnUiThread {
            vm.addTodoTask("Fizik tekrarı", todayStr)
            vm.addTodoTask("Kimya deneme", todayStr)
            vm.addBookToLibrary("Problem", "TYT", "TYT Matematik", "Bilgi Sarmal")
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nav_tab_agenda").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("agenda_hub_title").assertTextEquals("Akış")
        assertEquals(0, composeTestRule.onAllNodes(hasTestTag("agenda_hub_card_stats")).fetchSemanticsNodes().size)
        composeTestRule.onNode(
            androidx.compose.ui.test.hasText("2") and androidx.compose.ui.test.hasAnyAncestor(hasTestTag("agenda_hub_todo_badge")),
            useUnmergedTree = true
        ).assertIsDisplayed()
        composeTestRule.onNode(
            androidx.compose.ui.test.hasText("1") and androidx.compose.ui.test.hasAnyAncestor(hasTestTag("agenda_hub_bookshelf_badge")),
            useUnmergedTree = true
        ).assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `bookshelf merge dialog shows select book placeholder and completed book can be restored`() {
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        completeOnboarding("Selin", "Sayısal", "YKS")
        composeTestRule.runOnUiThread {
            vm.addBookToLibrary("Geometri 1", "TYT", "TYT Matematik", "Karekök")
            vm.addBookToLibrary("Geometri 2", "TYT", "TYT Matematik", "Karekök")
        }
        composeTestRule.waitForIdle()

        // Open Bookshelf from Akış
        composeTestRule.onNodeWithTag("nav_tab_agenda").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("agenda_hub_card_bookshelf").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("bookshelf_more_menu_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bookshelf_merge_menu_item").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bookshelf_merge_source_btn").assertTextEquals("Kitap seç")
        composeTestRule.onNodeWithTag("bookshelf_merge_target_btn").assertTextEquals("Kitap seç")
        composeTestRule.onNodeWithTag("bookshelf_merge_confirm_btn").assertIsNotEnabled()
        composeTestRule.onNodeWithText("İptal").performClick()
        composeTestRule.waitForIdle()

        // Mark first book completed and verify it appears with dates and can be restored from Statistics
        val firstBook = vm.savedBooks.value.first()
        composeTestRule.runOnUiThread {
            vm.markBookCompleted(firstBook)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bookshelf_back_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_tab_main").performClick()
        composeTestRule.waitForIdle()
        scrollVerticalListToTag("dashboard_stats_card")
        composeTestRule.onNodeWithTag("dashboard_stats_card").performClick()
        composeTestRule.waitForIdle()
        scrollVerticalListToTag("stats_completed_books_card")
        composeTestRule.onNodeWithTag("stats_completed_book_menu_0").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stats_completed_restore_btn").performClick()
        composeTestRule.waitForIdle()
        assertTrue(vm.savedBooks.value.none { it.isCompleted })
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-rTR-w412dp-h915dp")
    fun `onboarding step 0 gates progress behind unchecked KVKK and GPLv3 consent dialog`() {
        val vm = ViewModelProvider(composeTestRule.activity)[StudyViewModel::class.java]
        composeTestRule.runOnUiThread {
            vm.resetProfileAndOnboarding()
        }
        composeTestRule.waitForIdle()
        assertFalse(vm.privacyPolicyAccepted.value)

        composeTestRule.onNodeWithTag("onboarding_next_step_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("privacy_consent_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("privacy_accept_checkbox").assertIsOff()
        composeTestRule.onNodeWithTag("privacy_confirm_btn").assertIsNotEnabled()

        composeTestRule.onNodeWithTag("privacy_link_kvkk_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("privacy_full_doc_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("privacy_full_doc_close_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("privacy_accept_checkbox").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("privacy_accept_checkbox").assertIsOn()
        composeTestRule.onNodeWithTag("privacy_confirm_btn").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()

        assertTrue(vm.privacyPolicyAccepted.value)
        composeTestRule.onNodeWithTag("onboarding_name_input").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `syncTombstoneHelper merges latest timestamps and suppresses older entities`() {
        val now = System.currentTimeMillis()
        val key = com.example.util.SyncTombstoneHelper.bookKey("Paragraf", "TYT Türkçe", "TYT")
        val localJson = com.example.util.SyncTombstoneHelper.record("", key, deletedAtMs = now - 5_000L)
        val remoteJson = com.example.util.SyncTombstoneHelper.record("", key, deletedAtMs = now - 1_000L)

        val merged = com.example.util.SyncTombstoneHelper.merge(localJson, remoteJson, nowMs = now)
        assertEquals(now - 1_000L, merged[key])
        assertTrue(com.example.util.SyncTombstoneHelper.isDeleted(merged, key, now - 2_000L))
        assertFalse(com.example.util.SyncTombstoneHelper.isDeleted(merged, key, now))
    }

    @Test
    fun `backupHelper v11 excludes themes and notifications strips todo reminders and enforces tombstones`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        val prefs = UserPreferences(context)
        prefs.clear()
        db.studySessionDao().clearAllSessions()
        db.customTimerDao().clearAllTimers()
        db.dailyNoteDao().clearAllNotes()

        prefs.appThemePalette = UserPreferences.PALETTE_AYDER
        prefs.appThemeMode = "DARK"
        prefs.appAccentColorHex = "#FF123456"
        prefs.isAmoledModeEnabled = true
        prefs.isMotivationNotificationEnabled = true
        prefs.isAgendaReminderEnabled = true
        prefs.motivationNotifHour = 7
        prefs.agendaNotifHour = 21
        prefs.selectedDashboardExamIndex = 2
        prefs.selectedDashboardExamTitle = "MSÜ 2027"
        val taskWithReminder = com.example.data.model.TodoTaskHelper.addTask(
            emptyList(), "Matematik tekrar", "2026-12-30", reminderHour = 8, reminderMinute = 30
        )
        prefs.todoTasksJson = com.example.data.model.TodoTaskHelper.encodeList(taskWithReminder)

        val now = System.currentTimeMillis()
        val deletedBook = SavedBookEntry("Eski Kitap", "TYT", "TYT Türkçe", "X", lastUsedAt = now - 10_000L, addedAt = now - 10_000L)
        val activeBook = SavedBookEntry("Yeni Kitap", "TYT", "TYT Matematik", "Y", lastUsedAt = now - 2_000L, addedAt = now - 2_000L)
        prefs.savedBooksJson = SavedBookHelper.encodeList(listOf(activeBook))
        val deletedKey = com.example.util.SyncTombstoneHelper.bookKey(
            deletedBook.bookName, deletedBook.subject, deletedBook.examStage
        )
        prefs.syncTombstonesJson = com.example.util.SyncTombstoneHelper.record("", deletedKey, deletedAtMs = now - 1_000L)

        val exportedJson = BackupHelper.createBackupJson(context, emptyList(), emptyList(), emptyList(), includeBooks = true)
        val exportedObj = org.json.JSONObject(exportedJson)
        assertEquals(11, exportedObj.getInt("version"))
        assertFalse(exportedObj.has("appThemePalette"))
        assertFalse(exportedObj.has("appThemeMode"))
        assertFalse(exportedObj.has("appAccentColorHex"))
        assertFalse(exportedObj.has("isAmoledModeEnabled"))
        assertFalse(exportedObj.has("isMotivationNotificationEnabled"))
        assertFalse(exportedObj.has("isAgendaReminderEnabled"))
        assertFalse(exportedObj.has("motivationNotifHour"))
        assertFalse(exportedObj.has("agendaNotifHour"))
        assertEquals("MSÜ 2027", exportedObj.getString("selectedDashboardExamTitle"))
        val exportedTodos = com.example.data.model.TodoTaskHelper.decodeList(exportedObj.getString("todoTasksJson"))
        assertFalse(exportedTodos.first().hasReminder)

        // Restore onto a device with its own theme, notifications, and the stale deletedBook
        prefs.appThemePalette = UserPreferences.PALETTE_SUBYE
        prefs.appThemeMode = "LIGHT"
        prefs.isMotivationNotificationEnabled = false
        prefs.motivationNotifHour = 6
        prefs.selectedDashboardExamTitle = "TYT 2027"
        prefs.savedBooksJson = SavedBookHelper.encodeList(listOf(deletedBook))
        prefs.syncTombstonesJson = ""

        assertTrue(BackupHelper.restoreFromBackupJson(context, exportedJson))
        assertEquals(UserPreferences.PALETTE_SUBYE, prefs.appThemePalette)
        assertEquals("LIGHT", prefs.appThemeMode)
        assertFalse(prefs.isMotivationNotificationEnabled)
        assertEquals(6, prefs.motivationNotifHour)
        assertEquals("MSÜ 2027", prefs.selectedDashboardExamTitle)
        val restoredBooks = SavedBookHelper.decodeList(prefs.savedBooksJson)
        assertEquals(listOf("Yeni Kitap"), restoredBooks.map { it.bookName })
    }

    @Test
    fun `multi device backup merge keeps exact test count parity and timer tests`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        val prefs = UserPreferences(context)
        prefs.clear()
        db.studySessionDao().clearAllSessions()
        db.dailyNoteDao().clearAllNotes()

        val now = System.currentTimeMillis()
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStr = fmt.format(Date(now))
        val yestCal = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, -1)
        }
        val yesterdayStr = fmt.format(yestCal.time)

        val yesterdayNote = DailyNote(
            dateStr = yesterdayStr,
            noteText = "Dün 10 test",
            studyDurationMinutes = 90,
            subjectBulletsJson = DailyNote.encodeBullets(
                listOf(
                    AgendaSubjectBullet(
                        subject = "TYT Matematik",
                        topic = "Problemler",
                        studyType = AgendaSubjectBullet.STUDY_TYPE_PRACTICE,
                        testCount = 10,
                        totalQuestions = 120,
                        examStage = "TYT"
                    )
                )
            ),
            timestamp = now - 86_400_000L
        )
        val todayNote = DailyNote(
            dateStr = todayStr,
            noteText = "Bugün 1 süreli test",
            studyDurationMinutes = 25,
            subjectBulletsJson = DailyNote.encodeBullets(
                listOf(
                    AgendaSubjectBullet(
                        subject = "TYT Türkçe",
                        topic = "Paragraf",
                        studyType = AgendaSubjectBullet.STUDY_TYPE_TIMER,
                        testCount = 1,
                        totalQuestions = 20,
                        examStage = "TYT"
                    )
                )
            ),
            timestamp = now
        )

        val deviceAPayload = BackupHelper.createBackupJson(context, emptyList(), emptyList(), listOf(yesterdayNote, todayNote))
        val deviceBPayload = BackupHelper.createBackupJson(context, emptyList(), emptyList(), listOf(todayNote))

        // Device C starts empty and merges B then A (and A again)
        assertTrue(BackupHelper.restoreFromBackupJson(context, deviceBPayload))
        assertTrue(BackupHelper.restoreFromBackupJson(context, deviceAPayload))
        assertTrue(BackupHelper.restoreFromBackupJson(context, deviceAPayload))

        val allNotes = db.dailyNoteDao().getAllNotesOnce()
        val stats = StudyStatsCalculator.compute(emptyList(), allNotes, nowMillis = now)
        assertEquals(11, stats.totalTestsSolved)
        assertEquals(140, stats.totalQuestionsSolved)
    }

    @Test
    fun `computeComparison computes deltas for TODAY WEEK MONTH ALL without multiplying questions by testCount`() {
        val nowCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 30, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = nowCal.timeInMillis
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStr = fmt.format(Date(now))
        val yesterdayStr = fmt.format(Date(now - 24L * 3600L * 1000L))

        val notes = listOf(
            DailyNote(
                dateStr = yesterdayStr,
                noteText = "Dün",
                studyDurationMinutes = 60,
                subjectBulletsJson = DailyNote.encodeBullets(
                    listOf(
                        AgendaSubjectBullet("Matematik", "Türev", AgendaSubjectBullet.STUDY_TYPE_PRACTICE, testCount = 2, totalQuestions = 30, examStage = "AYT")
                    )
                ),
                timestamp = now - 24L * 3600L * 1000L
            ),
            DailyNote(
                dateStr = todayStr,
                noteText = "Bugün",
                studyDurationMinutes = 120,
                subjectBulletsJson = DailyNote.encodeBullets(
                    listOf(
                        AgendaSubjectBullet("Matematik", "İntegral", AgendaSubjectBullet.STUDY_TYPE_TIMER, testCount = 3, totalQuestions = 45, examStage = "AYT")
                    )
                ),
                timestamp = now
            )
        )

        val todayStats = StudyStatsCalculator.computeToday(emptyList(), notes, now)
        assertEquals(3, todayStats.totalTestsSolved)
        assertEquals(45, todayStats.totalQuestionsSolved) // NOT 3 * 45

        val todayCmp = StudyStatsCalculator.computeComparison("TODAY", emptyList(), notes, now)
        assertEquals(120, todayCmp.currentMinutes)
        assertEquals(60, todayCmp.referenceMinutes)
        assertEquals(45, todayCmp.currentQuestions)
        assertEquals(30, todayCmp.referenceQuestions)

        val weekCmp = StudyStatsCalculator.computeComparison("WEEK", emptyList(), notes, now)
        assertEquals(180, weekCmp.currentMinutes)
        assertEquals(75, weekCmp.currentQuestions)
        val monthCmp = StudyStatsCalculator.computeComparison("MONTH", emptyList(), notes, now)
        assertEquals(180, monthCmp.currentMinutes)
        val allCmp = StudyStatsCalculator.computeComparison("ALL", emptyList(), notes, now)
        assertEquals(180, allCmp.currentMinutes)
    }

    @Test
    fun `motivational quotes have no baslayalim guidance and translations match v013 copy`() {
        for (day in 1..40) {
            val tr = com.example.util.MotivationalQuotes.getQuoteForUsageDay(day, "TR")
            val en = com.example.util.MotivationalQuotes.getQuoteForUsageDay(day, "EN")
            assertFalse("Unexpected TR guidance author: ${tr.author}", tr.author.contains("Rehberlik", ignoreCase = true))
            assertFalse("Unexpected EN guidance author: ${en.author}", en.author.contains("Guidance", ignoreCase = true))
        }
        assertEquals(
            "Açıldığında ana sayfada 3 noktaya basınca görünür.",
            TranslationHelper.getTranslation("parent_pairing_switch_desc", "TR")
        )
        assertEquals(
            "Verilerini JSON olarak yedekle veya eski ilerlemeni aktar.",
            TranslationHelper.getTranslation("backup_desc", "TR")
        )
        assertEquals("Toplam Soru Sayısı", TranslationHelper.getTranslation("sw_question_count_optional", "TR"))
        assertEquals("Tümü", TranslationHelper.getTranslation("stats_period_all", "TR"))
        assertEquals("Bugün", TranslationHelper.getTranslation("stats_period_today", "TR"))
    }
}


