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
import com.example.data.database.AppDatabase
import com.example.data.model.AgendaSubjectBullet
import com.example.data.model.CustomTimer
import com.example.data.model.DailyNote
import com.example.data.model.StudySession
import com.example.data.preferences.UserPreferences
import com.example.data.repository.StudyRepository
import com.example.widget.ExamWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BackupHelper {

    private fun stripTodoReminders(rawJson: String): String {
        if (rawJson.isBlank() || rawJson == "[]") return "[]"
        return try {
            val arr = JSONArray(rawJson)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                obj.remove("reminderHour")
                obj.remove("reminderMinute")
            }
            arr.toString()
        } catch (_: Exception) {
            rawJson
        }
    }

    private fun todoTombstoneKey(t: com.example.data.model.TodoTask): String =
        SyncTombstoneHelper.todoKey(t.dateKey, t.title, t.createdAt)

    private fun planTombstoneKey(p: com.example.data.model.WeeklyPlanItem): String {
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

    private fun bookTombstoneKey(b: com.example.data.model.SavedBookEntry): String =
        SyncTombstoneHelper.bookKey(b.bookName, b.subject, b.examStage)

    private fun bulletTombstoneKey(dateStr: String, b: AgendaSubjectBullet): String =
        SyncTombstoneHelper.bulletKey(
            dateStr = dateStr,
            bulletId = if (b.sessionTimestamp > 0L) b.sessionTimestamp else b.uniqueKey().hashCode().toLong(),
            subject = b.subject,
            createdAt = if (b.sessionTimestamp > 0L) b.sessionTimestamp else 0L
        )

    suspend fun createBackupJson(
        context: Context,
        sessions: List<StudySession>,
        customTimers: List<CustomTimer>,
        dailyNotes: List<DailyNote> = emptyList(),
        includeBooks: Boolean = true
    ): String = withContext(Dispatchers.IO) {
        val prefs = UserPreferences(context)
        val root = JSONObject()

        root.put("version", 11)
        root.put("userName", prefs.userName)
        root.put("userTrack", prefs.userTrack)
        root.put("examTarget", prefs.examTarget)
        root.put("isOnboarded", prefs.isOnboarded)
        root.put("customTytExamDate", prefs.customTytExamDate)
        root.put("customAytExamDate", prefs.customAytExamDate)
        root.put("customMsuExamDate", prefs.customMsuExamDate)
        root.put("customLgsExamDate", prefs.customLgsExamDate)
        root.put("customKpssExamDate", prefs.customKpssExamDate)
        root.put("firstUsageTime", prefs.firstUsageTimestamp)
        root.put("syncKey", prefs.syncKey)
        root.put("ydtLanguage", prefs.ydtLanguage)
        root.put("isParentPairingEnabled", prefs.isParentPairingEnabled)
        root.put("includeBooksInSync", prefs.includeBooksInSync)
        root.put("selectedDashboardExamIndex", prefs.selectedDashboardExamIndex)
        root.put("selectedDashboardExamTitle", prefs.selectedDashboardExamTitle)
        root.put("selectedTimerHubTab", prefs.selectedTimerHubTab)
        root.put("selectedMainTab", prefs.selectedMainTab)
        root.put("lastReportedWeekKey", prefs.lastReportedWeekKey)
        root.put("lastReportedMonthKey", prefs.lastReportedMonthKey)
        root.put("quoteDemotedDateStr", prefs.quoteDemotedDateStr)
        root.put("lastManualAgendaSaveDateStr", prefs.lastManualAgendaSaveDateStr)
        root.put("privacyPolicyAccepted", prefs.privacyPolicyAccepted)
        root.put("syncTombstonesJson", SyncTombstoneHelper.encode(SyncTombstoneHelper.decode(prefs.syncTombstonesJson)))
        if (includeBooks) {
            root.put("savedBooksJson", prefs.savedBooksJson)
        }
        val tutorialKeys = com.example.data.model.WeeklyPlanHelper.decodeTutorialSet(prefs.completedTutorialsJson)
        val tutorialsArr = JSONArray()
        tutorialKeys.sorted().forEach { tutorialsArr.put(it) }
        root.put("completedTutorials", tutorialsArr)
        root.put("todoTasksJson", stripTodoReminders(prefs.todoTasksJson))
        root.put("weeklyPlansJson", prefs.weeklyPlansJson)
        root.put("deviceBrand", LocalSyncHelper.getDeviceBrandOnly())
        root.put("deviceModel", LocalSyncHelper.getDeviceModelOnly())

        val sessionsArray = JSONArray()
        for (session in sessions) {
            val sessionObj = JSONObject().apply {
                put("subject", session.subject)
                put("durationSeconds", session.durationSeconds)
                put("sessionType", session.sessionType)
                put("blocksCompleted", session.blocksCompleted)
                put("emergencyCount", session.emergencyCount)
                put("timestamp", session.timestamp)
                put("dateFormatted", session.dateFormatted)
                if (session.examStage.isNotBlank()) {
                    put("examStage", session.examStage)
                }
            }
            sessionsArray.put(sessionObj)
        }
        root.put("sessions", sessionsArray)

        val timersArray = JSONArray()
        for (timer in customTimers) {
            val timerObj = JSONObject().apply {
                put("title", timer.title)
                put("targetTimestamp", timer.targetTimestamp)
            }
            timersArray.put(timerObj)
        }
        root.put("customTimers", timersArray)

        val notesArray = JSONArray()
        for (note in dailyNotes) {
            val noteObj = JSONObject().apply {
                put("dateStr", note.dateStr)
                put("noteText", note.noteText)
                put("mood", note.mood)
                put("timestamp", note.timestamp)
                put("studyDurationMinutes", note.studyDurationMinutes)
                put("subjectBulletsJson", note.subjectBulletsJson)
            }
            notesArray.put(noteObj)
        }
        root.put("dailyNotes", notesArray)

        AppActionLogger.logAction(context, "BACKUP", "export")
        root.toString(2)
    }

    suspend fun restoreFromBackupJson(
        context: Context,
        jsonString: String
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val trimmedJson = jsonString.trim()
            if (trimmedJson.isEmpty()) return@withContext false

            val root = JSONObject(trimmedJson)
            val prefs = UserPreferences(context)
            val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val db = AppDatabase.getDatabase(context)

            // Merge tombstones first so deletions from either side are respected uniformly.
            val incomingTombstonesRaw = root.optString("syncTombstonesJson", "")
            val mergedTombstones = SyncTombstoneHelper.merge(prefs.syncTombstonesJson, incomingTombstonesRaw)
            prefs.syncTombstonesJson = SyncTombstoneHelper.encode(mergedTombstones)

            val existingSessions = db.studySessionDao().getAllSessionsOnce()
            val existingTimers = db.customTimerDao().getAllTimersOnce()
            val existingNotes = db.dailyNoteDao().getAllNotesOnce()

            // Remove existing local records superseded by tombstones.
            val survivingSessions = mutableListOf<StudySession>()
            existingSessions.forEach { s ->
                val key = sessionTombstoneKey(s)
                if (SyncTombstoneHelper.isDeleted(mergedTombstones, key, s.timestamp)) {
                    db.studySessionDao().deleteSession(s)
                } else {
                    survivingSessions.add(s)
                }
            }

            val survivingTimers = mutableListOf<CustomTimer>()
            existingTimers.forEach { t ->
                val key = timerTombstoneKey(t)
                if (SyncTombstoneHelper.isDeleted(mergedTombstones, key, 0L)) {
                    db.customTimerDao().deleteTimer(t)
                } else {
                    survivingTimers.add(t)
                }
            }

            val survivingNotes = mutableListOf<DailyNote>()
            existingNotes.forEach { n ->
                val nKey = SyncTombstoneHelper.noteKey(n.dateStr)
                if (SyncTombstoneHelper.isDeleted(mergedTombstones, nKey, n.timestamp)) {
                    db.dailyNoteDao().deleteNote(n)
                } else {
                    val filteredBullets = n.getSubjectBullets().filterNot { b ->
                        val bKey = bulletTombstoneKey(n.dateStr, b)
                        SyncTombstoneHelper.isDeleted(mergedTombstones, bKey, if (b.sessionTimestamp > 0L) b.sessionTimestamp else 0L)
                    }
                    if (filteredBullets.size != n.getSubjectBullets().size) {
                        val cleaned = n.copy(subjectBulletsJson = DailyNote.encodeBullets(filteredBullets))
                        db.dailyNoteDao().insertOrUpdateNote(cleaned)
                        survivingNotes.add(cleaned)
                    } else {
                        survivingNotes.add(n)
                    }
                }
            }

            val localActivityScore: Long =
                survivingSessions.size * 10L +
                    (survivingSessions.sumOf { it.durationSeconds } / 60L) +
                    survivingNotes.size * 5L +
                    survivingNotes.sumOf { it.studyDurationMinutes.toLong() + it.getSubjectBullets().size * 3L }

            val incomingSessionsArray = root.optJSONArray("sessions")
            var incomingActivityScore = 0L
            if (incomingSessionsArray != null) {
                incomingActivityScore += incomingSessionsArray.length() * 10L
                for (i in 0 until incomingSessionsArray.length()) {
                    val sObj = incomingSessionsArray.optJSONObject(i) ?: continue
                    incomingActivityScore += (sObj.optLong("durationSeconds", 0L).coerceAtLeast(0L) / 60L)
                }
            }
            val incomingNotesArray = root.optJSONArray("dailyNotes")
            if (incomingNotesArray != null) {
                incomingActivityScore += incomingNotesArray.length() * 5L
                for (i in 0 until incomingNotesArray.length()) {
                    val nObj = incomingNotesArray.optJSONObject(i) ?: continue
                    incomingActivityScore += nObj.optInt("studyDurationMinutes", 0).coerceAtLeast(0).toLong()
                    val bulletsRaw = nObj.optString("subjectBulletsJson", "[]")
                    incomingActivityScore += try {
                        JSONArray(bulletsRaw).length() * 3L
                    } catch (_: Exception) {
                        0L
                    }
                }
            }

            val incomingWinsConflicts = (!prefs.isOnboarded) || (localActivityScore == 0L) || (incomingActivityScore >= localActivityScore)

            if (root.has("userName")) {
                val incName = root.optString("userName", "").trim()
                if (incName.isNotEmpty() && (prefs.userName.isBlank() || incomingWinsConflicts)) {
                    prefs.userName = incName
                }
            }
            if (root.has("userTrack")) {
                val trk = root.optString("userTrack", "").trim()
                if (trk.isNotEmpty() && (prefs.userTrack.isBlank() || incomingWinsConflicts)) {
                    prefs.userTrack = trk
                }
            }
            if (root.has("examTarget")) {
                val tgt = root.optString("examTarget", "").trim()
                if ((tgt == "YKS" || tgt == "LGS" || tgt == "KPSS") && (prefs.examTarget.isBlank() || incomingWinsConflicts)) {
                    prefs.examTarget = tgt
                }
            }
            // Note: theme settings (isAmoledModeEnabled, appThemeMode, appThemePalette, appAccentColorHex)
            // and notification/reminder settings are intentionally NOT synced or restored.
            if (root.has("customTytExamDate")) {
                val tyt = root.optLong("customTytExamDate", 0L)
                if (tyt > 0L && (incomingWinsConflicts || prefs.customTytExamDate == UserPreferences.defaultTytExamMillis())) {
                    prefs.customTytExamDate = tyt
                }
            }
            if (root.has("customAytExamDate")) {
                val ayt = root.optLong("customAytExamDate", 0L)
                if (ayt > 0L && (incomingWinsConflicts || prefs.customAytExamDate == UserPreferences.defaultAytExamMillis())) {
                    prefs.customAytExamDate = ayt
                }
            }
            if (root.has("customMsuExamDate")) {
                val msu = root.optLong("customMsuExamDate", 0L)
                if (msu > 0L && (incomingWinsConflicts || prefs.customMsuExamDate == UserPreferences.defaultMsuExamMillis())) {
                    prefs.customMsuExamDate = msu
                }
            }
            if (root.has("customLgsExamDate")) {
                val lgs = root.optLong("customLgsExamDate", 0L)
                if (lgs > 0L && (incomingWinsConflicts || prefs.customLgsExamDate == UserPreferences.defaultLgsExamMillis())) {
                    prefs.customLgsExamDate = lgs
                }
            }
            if (root.has("customKpssExamDate")) {
                val kpss = root.optLong("customKpssExamDate", 0L)
                if (kpss > 0L && (incomingWinsConflicts || prefs.customKpssExamDate == UserPreferences.defaultKpssExamMillis())) {
                    prefs.customKpssExamDate = kpss
                }
            }
            if (root.has("firstUsageTime")) {
                val fut = root.optLong("firstUsageTime", 0L)
                if (fut > 0L) {
                    val cur = prefs.firstUsageTimestamp
                    prefs.firstUsageTimestamp = if (cur > 0L) minOf(cur, fut) else fut
                }
            }
            if (root.has("syncKey") && (!prefs.isOnboarded || localActivityScore == 0L)) {
                val key = root.optString("syncKey", "")
                if (key.length == 4 && key.all { it.isDigit() }) {
                    prefs.syncKey = key
                }
            }
            if (root.has("ydtLanguage")) {
                val ydt = root.optString("ydtLanguage", "").trim()
                if (ydt.isNotEmpty() && (prefs.ydtLanguage.isBlank() || incomingWinsConflicts)) {
                    prefs.ydtLanguage = ydt
                }
            }
            if (root.has("isParentPairingEnabled") && incomingWinsConflicts) {
                prefs.isParentPairingEnabled = root.optBoolean("isParentPairingEnabled", false)
            }
            if (root.has("includeBooksInSync") && incomingWinsConflicts) {
                prefs.includeBooksInSync = root.optBoolean("includeBooksInSync", true)
            }
            if (root.has("selectedDashboardExamIndex") && incomingWinsConflicts) {
                prefs.selectedDashboardExamIndex = root.optInt("selectedDashboardExamIndex", 0)
            }
            if (root.has("selectedDashboardExamTitle") && incomingWinsConflicts) {
                prefs.selectedDashboardExamTitle = root.optString("selectedDashboardExamTitle", "")
            }
            if (root.has("selectedTimerHubTab") && incomingWinsConflicts) {
                prefs.selectedTimerHubTab = root.optInt("selectedTimerHubTab", 0)
            }
            if (root.has("selectedMainTab") && incomingWinsConflicts) {
                prefs.selectedMainTab = root.optInt("selectedMainTab", 0)
            }
            if (root.has("lastReportedWeekKey")) {
                val incW = root.optString("lastReportedWeekKey", "").trim()
                if (incW.isNotEmpty() && incW > prefs.lastReportedWeekKey) {
                    prefs.lastReportedWeekKey = incW
                }
            }
            if (root.has("lastReportedMonthKey")) {
                val incM = root.optString("lastReportedMonthKey", "").trim()
                if (incM.isNotEmpty() && incM > prefs.lastReportedMonthKey) {
                    prefs.lastReportedMonthKey = incM
                }
            }
            if (root.has("quoteDemotedDateStr")) {
                val incQ = root.optString("quoteDemotedDateStr", "").trim()
                if (incQ.isNotEmpty() && incQ > prefs.quoteDemotedDateStr) {
                    prefs.quoteDemotedDateStr = incQ
                }
            }
            if (root.has("lastManualAgendaSaveDateStr")) {
                val incA = root.optString("lastManualAgendaSaveDateStr", "").trim()
                if (incA.isNotEmpty() && incA > prefs.lastManualAgendaSaveDateStr) {
                    prefs.lastManualAgendaSaveDateStr = incA
                }
            }
            if (root.has("privacyPolicyAccepted") && root.optBoolean("privacyPolicyAccepted", false)) {
                prefs.privacyPolicyAccepted = true
            }
            if (root.has("savedBooksJson")) {
                val incomingBooks = com.example.data.model.SavedBookHelper.decodeList(
                    root.optString("savedBooksJson", "[]")
                )
                var mergedBooks = com.example.data.model.SavedBookHelper.decodeList(prefs.savedBooksJson)
                incomingBooks.forEach { b ->
                    val bTs = maxOf(b.lastUsedAt, b.completedAt, b.addedAt)
                    if (!SyncTombstoneHelper.isDeleted(mergedTombstones, bookTombstoneKey(b), bTs)) {
                        mergedBooks = com.example.data.model.SavedBookHelper.mergeBookEntry(mergedBooks, b)
                    }
                }
                mergedBooks = mergedBooks.filterNot { b ->
                    val bTs = maxOf(b.lastUsedAt, b.completedAt, b.addedAt)
                    SyncTombstoneHelper.isDeleted(mergedTombstones, bookTombstoneKey(b), bTs)
                }
                prefs.savedBooksJson = com.example.data.model.SavedBookHelper.encodeList(mergedBooks)
            } else {
                val localBooks = com.example.data.model.SavedBookHelper.decodeList(prefs.savedBooksJson)
                    .filterNot { b ->
                        val bTs = maxOf(b.lastUsedAt, b.completedAt, b.addedAt)
                        SyncTombstoneHelper.isDeleted(mergedTombstones, bookTombstoneKey(b), bTs)
                    }
                prefs.savedBooksJson = com.example.data.model.SavedBookHelper.encodeList(localBooks)
            }
            if (root.has("completedTutorials")) {
                val incTutorialsArr = root.optJSONArray("completedTutorials")
                val localTutorials = com.example.data.model.WeeklyPlanHelper.decodeTutorialSet(prefs.completedTutorialsJson)
                val mergedTutorials = localTutorials.toMutableSet()
                if (incTutorialsArr != null) {
                    for (i in 0 until incTutorialsArr.length()) {
                        val key = incTutorialsArr.optString(i, "").trim()
                        if (key.isNotEmpty()) mergedTutorials.add(key)
                    }
                }
                prefs.completedTutorialsJson = com.example.data.model.WeeklyPlanHelper.encodeTutorialSet(mergedTutorials)
            }
            if (root.has("todoTasksJson")) {
                val localTodos = com.example.data.model.TodoTaskHelper.decodeList(prefs.todoTasksJson)
                val localById = localTodos.associateBy { it.id }
                // Strip incoming reminder times and preserve local reminder times so reminders stay device-local.
                val incTodos = com.example.data.model.TodoTaskHelper.decodeList(root.optString("todoTasksJson", "[]"))
                    .map { inc ->
                        val local = localById[inc.id]
                        inc.copy(
                            reminderHour = local?.reminderHour,
                            reminderMinute = local?.reminderMinute
                        )
                    }
                    .filterNot { t ->
                        SyncTombstoneHelper.isDeleted(mergedTombstones, todoTombstoneKey(t), t.updatedAt)
                    }
                val filteredLocalTodos = localTodos.filterNot { t ->
                    SyncTombstoneHelper.isDeleted(mergedTombstones, todoTombstoneKey(t), t.updatedAt)
                }
                val mergedTodos = com.example.data.model.TodoTaskHelper.mergeLists(filteredLocalTodos, incTodos)
                prefs.todoTasksJson = com.example.data.model.TodoTaskHelper.encodeList(mergedTodos)
            }
            if (root.has("weeklyPlansJson")) {
                val localPlans = com.example.data.model.WeeklyPlanHelper.decodeList(prefs.weeklyPlansJson)
                    .filterNot { p ->
                        SyncTombstoneHelper.isDeleted(mergedTombstones, planTombstoneKey(p), p.updatedAt)
                    }
                val incPlans = com.example.data.model.WeeklyPlanHelper.decodeList(root.optString("weeklyPlansJson", "[]"))
                    .filterNot { p ->
                        SyncTombstoneHelper.isDeleted(mergedTombstones, planTombstoneKey(p), p.updatedAt)
                    }
                val mergedPlans = com.example.data.model.WeeklyPlanHelper.mergeLists(localPlans, incPlans)
                prefs.weeklyPlansJson = com.example.data.model.WeeklyPlanHelper.encodeList(mergedPlans)
            }
            prefs.isOnboarded = true

            val newlyImportedSessions = mutableListOf<StudySession>()

            val sessionsArray = incomingSessionsArray
            if (sessionsArray != null) {
                val existingSignatures = survivingSessions.map {
                    "${it.timestamp}_${it.subject}_${it.durationSeconds}_${it.sessionType}"
                }.toMutableSet()

                for (i in 0 until sessionsArray.length()) {
                    val sObj = sessionsArray.optJSONObject(i) ?: continue
                    val timestamp = sObj.optLong("timestamp", System.currentTimeMillis())
                    val subject = sObj.optString("subject", "Genel").ifBlank { "Genel" }
                    val durationSeconds = sObj.optLong("durationSeconds", 0L).coerceAtLeast(0L)
                    val sessionType = sObj.optString("sessionType", "POMODORO").ifBlank { "POMODORO" }
                    val examStage = sObj.optString("examStage", "").trim()
                    val rawDate = sObj.optString("dateFormatted", "").trim()
                    val dateFormatted = if (rawDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                        rawDate
                    } else {
                        dateFmt.format(Date(timestamp))
                    }
                    val session = StudySession(
                        subject = subject,
                        durationSeconds = durationSeconds,
                        sessionType = sessionType,
                        blocksCompleted = sObj.optInt("blocksCompleted", 1).coerceAtLeast(0),
                        emergencyCount = sObj.optInt("emergencyCount", 0).coerceAtLeast(0),
                        timestamp = timestamp,
                        dateFormatted = dateFormatted,
                        examStage = examStage
                    )
                    if (SyncTombstoneHelper.isDeleted(mergedTombstones, sessionTombstoneKey(session), session.timestamp)) {
                        continue
                    }
                    val sig = "${timestamp}_${subject}_${durationSeconds}_${sessionType}"

                    if (!existingSignatures.contains(sig)) {
                        existingSignatures.add(sig)
                        db.studySessionDao().insertSession(session)
                        newlyImportedSessions.add(session)
                    }
                }
            }

            val timersArray = root.optJSONArray("customTimers")
            if (timersArray != null) {
                val existingTimerSigs = survivingTimers.map {
                    "${it.title}_${it.targetTimestamp}"
                }.toMutableSet()

                for (i in 0 until timersArray.length()) {
                    val tObj = timersArray.optJSONObject(i) ?: continue
                    val title = tObj.optString("title", "Özel Sayaç").ifBlank { "Özel Sayaç" }
                    val targetTimestamp = tObj.optLong("targetTimestamp", System.currentTimeMillis())
                    val timer = CustomTimer(title = title, targetTimestamp = targetTimestamp)
                    if (SyncTombstoneHelper.isDeleted(mergedTombstones, timerTombstoneKey(timer), 0L)) {
                        continue
                    }
                    val sig = "${title}_${targetTimestamp}"

                    if (!existingTimerSigs.contains(sig)) {
                        existingTimerSigs.add(sig)
                        db.customTimerDao().insertTimer(timer)
                    }
                }
            }

            val notesArray = incomingNotesArray
            if (notesArray != null) {
                val existingByDate = survivingNotes.associateBy { it.dateStr }.toMutableMap()
                for (i in 0 until notesArray.length()) {
                    val nObj = notesArray.optJSONObject(i) ?: continue
                    val dateStr = nObj.optString("dateStr", "").trim()
                    val incomingNoteText = nObj.optString("noteText", "").trim()
                    val incomingMood = nObj.optString("mood", "").trim()
                    val incomingTs = nObj.optLong("timestamp", System.currentTimeMillis())
                    val incomingMinutes = nObj.optInt("studyDurationMinutes", 0).coerceAtLeast(0)
                    val incomingBulletsJson = nObj.optString("subjectBulletsJson", "[]").ifBlank { "[]" }

                    if (dateStr.isNotBlank()) {
                        val nKey = SyncTombstoneHelper.noteKey(dateStr)
                        if (SyncTombstoneHelper.isDeleted(mergedTombstones, nKey, incomingTs)) {
                            continue
                        }
                        val rawIncomingNote = DailyNote(
                            dateStr = dateStr,
                            noteText = incomingNoteText,
                            mood = incomingMood,
                            timestamp = incomingTs,
                            studyDurationMinutes = incomingMinutes,
                            subjectBulletsJson = incomingBulletsJson
                        )
                        val incomingBullets = rawIncomingNote.getSubjectBullets().filterNot { b ->
                            SyncTombstoneHelper.isDeleted(
                                mergedTombstones,
                                bulletTombstoneKey(dateStr, b),
                                if (b.sessionTimestamp > 0L) b.sessionTimestamp else 0L
                            )
                        }
                        val incomingNote = rawIncomingNote.copy(
                            subjectBulletsJson = DailyNote.encodeBullets(incomingBullets)
                        )

                        val existing = existingByDate[dateStr]
                        val mergedNote = if (existing == null) {
                            incomingNote
                        } else {
                            val incomingIsNewer = incomingNote.timestamp >= existing.timestamp
                            val primaryFirst = if (incomingIsNewer) {
                                incomingNote.getSubjectBullets() + existing.getSubjectBullets()
                            } else {
                                existing.getSubjectBullets() + incomingNote.getSubjectBullets()
                            }
                            val deduped = linkedMapOf<String, AgendaSubjectBullet>()
                            primaryFirst.forEach { b ->
                                if (SyncTombstoneHelper.isDeleted(
                                        mergedTombstones,
                                        bulletTombstoneKey(dateStr, b),
                                        if (b.sessionTimestamp > 0L) b.sessionTimestamp else 0L
                                    )
                                ) {
                                    return@forEach
                                }
                                val key = b.uniqueKey()
                                val prev = deduped[key]
                                if (prev == null) {
                                    deduped[key] = b
                                } else {
                                    deduped[key] = prev.copy(
                                        testCount = maxOf(prev.testCount, b.testCount),
                                        sourceBook = prev.sourceBook.ifBlank { b.sourceBook },
                                        examStage = prev.examStage.ifBlank { b.examStage },
                                        trialType = prev.trialType.ifBlank { b.trialType },
                                        totalQuestions = maxOf(prev.totalQuestions, b.totalQuestions),
                                        correctCount = maxOf(prev.correctCount, b.correctCount),
                                        wrongCount = maxOf(prev.wrongCount, b.wrongCount)
                                    )
                                }
                            }

                            val mergedText = when {
                                existing.noteText.isBlank() -> incomingNote.noteText
                                incomingNote.noteText.isBlank() -> existing.noteText
                                existing.noteText == incomingNote.noteText -> existing.noteText
                                incomingNote.noteText.contains(existing.noteText) -> incomingNote.noteText
                                existing.noteText.contains(incomingNote.noteText) -> existing.noteText
                                incomingIsNewer -> "${incomingNote.noteText}\n${existing.noteText}"
                                else -> "${existing.noteText}\n${incomingNote.noteText}"
                            }

                            val mergedMood = when {
                                existing.mood.isBlank() -> incomingNote.mood
                                incomingNote.mood.isBlank() -> existing.mood
                                incomingIsNewer -> incomingNote.mood
                                else -> existing.mood
                            }

                            DailyNote(
                                dateStr = dateStr,
                                noteText = mergedText,
                                mood = mergedMood,
                                timestamp = maxOf(existing.timestamp, incomingNote.timestamp),
                                studyDurationMinutes = maxOf(existing.studyDurationMinutes, incomingNote.studyDurationMinutes),
                                subjectBulletsJson = DailyNote.encodeBullets(deduped.values.toList())
                            )
                        }
                        db.dailyNoteDao().insertOrUpdateNote(mergedNote)
                        existingByDate[dateStr] = mergedNote
                    }
                }
            }

            // Backfill legacy backups (where dailyNotes were absent or lacked session entries) into Agenda safely
            newlyImportedSessions.forEach { session ->
                StudyRepository.appendSessionToAgenda(
                    db.studySessionDao(),
                    db.dailyNoteDao(),
                    session
                )
            }

            // Backfill source books from all notes while respecting book tombstones
            val allNotesNow = db.dailyNoteDao().getAllNotesOnce()
            val existingBooks = com.example.data.model.SavedBookHelper.decodeList(prefs.savedBooksJson)
            val backfilledBooks = com.example.data.model.SavedBookHelper.backfillFromNotes(
                existingBooks,
                allNotesNow,
                prefs.examTarget
            ).filterNot { b ->
                val bTs = maxOf(b.lastUsedAt, b.completedAt, b.addedAt)
                SyncTombstoneHelper.isDeleted(mergedTombstones, bookTombstoneKey(b), bTs)
            }
            prefs.savedBooksJson = com.example.data.model.SavedBookHelper.encodeList(backfilledBooks)

            ExamWidgetUpdater.updateAllWidgets(context)
            AppActionLogger.logAction(context, "BACKUP", "restore_ok")
            true
        } catch (e: Exception) {
            e.printStackTrace()
            AppActionLogger.logError(context, "BACKUP", "restore_err:${e.javaClass.simpleName}")
            false
        }
    }

    suspend fun createStudentSnapshotJson(
        context: Context,
        senderBrand: String,
        senderUsername: String,
        senderModel: String = "",
        senderDeviceCode: String = ""
    ): String = withContext(Dispatchers.IO) {
        val db = AppDatabase.getDatabase(context)
        val freshSessions = db.studySessionDao().getAllSessionsOnce()
        val freshTimers = db.customTimerDao().getAllTimersOnce()
        val freshNotes = db.dailyNoteDao().getAllNotesOnce()
        val raw = createBackupJson(
            context = context,
            sessions = freshSessions,
            customTimers = freshTimers,
            dailyNotes = freshNotes,
            includeBooks = UserPreferences(context).includeBooksInSync
        )
        val obj = JSONObject(raw)
        obj.put("payloadType", "PARENT_SNAPSHOT_V1")
        obj.put("studentBrand", senderBrand)
        obj.put("studentModel", senderModel)
        obj.put("studentDeviceCode", senderDeviceCode)
        obj.put("studentUsername", senderUsername)
        obj.put("syncedAtMillis", System.currentTimeMillis())
        obj.toString()
    }

    fun parseParentStudentSnapshot(jsonString: String): com.example.data.model.ParentStudentSnapshot? {
        if (jsonString.isBlank()) return null
        return try {
            val root = JSONObject(jsonString.trim())
            val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

            val sessions = mutableListOf<StudySession>()
            val sessionsArray = root.optJSONArray("sessions")
            if (sessionsArray != null) {
                for (i in 0 until sessionsArray.length()) {
                    val sObj = sessionsArray.optJSONObject(i) ?: continue
                    val ts = sObj.optLong("timestamp", System.currentTimeMillis())
                    val rawDate = sObj.optString("dateFormatted", "").trim()
                    val dateFormatted = if (rawDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                        rawDate
                    } else {
                        dateFmt.format(Date(ts))
                    }
                    sessions.add(
                        StudySession(
                            id = i.toLong() + 1L,
                            subject = sObj.optString("subject", "Genel").ifBlank { "Genel" },
                            durationSeconds = sObj.optLong("durationSeconds", 0L).coerceAtLeast(0L),
                            sessionType = sObj.optString("sessionType", "POMODORO").ifBlank { "POMODORO" },
                            blocksCompleted = sObj.optInt("blocksCompleted", 1).coerceAtLeast(0),
                            emergencyCount = sObj.optInt("emergencyCount", 0).coerceAtLeast(0),
                            timestamp = ts,
                            dateFormatted = dateFormatted,
                            examStage = sObj.optString("examStage", "").trim()
                        )
                    )
                }
            }

            val timers = mutableListOf<CustomTimer>()
            val timersArray = root.optJSONArray("customTimers")
            if (timersArray != null) {
                for (i in 0 until timersArray.length()) {
                    val tObj = timersArray.optJSONObject(i) ?: continue
                    timers.add(
                        CustomTimer(
                            id = i.toLong() + 1L,
                            title = tObj.optString("title", "Özel Sayaç").ifBlank { "Özel Sayaç" },
                            targetTimestamp = tObj.optLong("targetTimestamp", System.currentTimeMillis())
                        )
                    )
                }
            }

            val notes = mutableListOf<DailyNote>()
            val notesArray = root.optJSONArray("dailyNotes")
            if (notesArray != null) {
                for (i in 0 until notesArray.length()) {
                    val nObj = notesArray.optJSONObject(i) ?: continue
                    val dateStr = nObj.optString("dateStr", "").trim()
                    if (dateStr.isNotBlank()) {
                        notes.add(
                            DailyNote(
                                dateStr = dateStr,
                                noteText = nObj.optString("noteText", "").trim(),
                                mood = nObj.optString("mood", "").trim(),
                                timestamp = nObj.optLong("timestamp", System.currentTimeMillis()),
                                studyDurationMinutes = nObj.optInt("studyDurationMinutes", 0).coerceAtLeast(0),
                                subjectBulletsJson = nObj.optString("subjectBulletsJson", "[]").ifBlank { "[]" }
                            )
                        )
                    }
                }
            }

            com.example.data.model.ParentStudentSnapshot(
                studentName = root.optString("userName", "").trim(),
                studentUsername = root.optString("studentUsername", root.optString("networkUsername", "")).trim(),
                studentBrand = root.optString("studentBrand", "").trim(),
                studentModel = root.optString("studentModel", "").trim(),
                studentDeviceCode = root.optString("studentDeviceCode", "").trim(),
                examTarget = root.optString("examTarget", "YKS").ifBlank { "YKS" },
                userTrack = root.optString("userTrack", "Sayısal").ifBlank { "Sayısal" },
                ydtLanguage = root.optString("ydtLanguage", "İngilizce").ifBlank { "İngilizce" },
                syncedAtMillis = root.optLong("syncedAtMillis", System.currentTimeMillis()),
                firstUsageTimestamp = root.optLong("firstUsageTime", 0L),
                customTytExamDate = root.optLong("customTytExamDate", UserPreferences.defaultTytExamMillis()),
                customAytExamDate = root.optLong("customAytExamDate", UserPreferences.defaultAytExamMillis()),
                customMsuExamDate = root.optLong("customMsuExamDate", UserPreferences.defaultMsuExamMillis()),
                customLgsExamDate = root.optLong("customLgsExamDate", UserPreferences.defaultLgsExamMillis()),
                customKpssExamDate = root.optLong("customKpssExamDate", UserPreferences.defaultKpssExamMillis()),
                sessions = sessions.sortedByDescending { it.timestamp },
                customTimers = timers,
                dailyNotes = notes.sortedByDescending { it.dateStr }
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveParentStudentSnapshot(
        context: Context,
        jsonString: String
    ): com.example.data.model.ParentStudentSnapshot? = withContext(Dispatchers.IO) {
        val parsed = parseParentStudentSnapshot(jsonString) ?: return@withContext null
        val prefs = UserPreferences(context)
        val stampedJson = try {
            val obj = JSONObject(jsonString.trim())
            if (!obj.has("syncedAtMillis") || obj.optLong("syncedAtMillis", 0L) <= 0L) {
                obj.put("syncedAtMillis", System.currentTimeMillis())
            }
            obj.toString()
        } catch (_: Exception) {
            jsonString.trim()
        }
        prefs.parentSyncedPayloadJson = stampedJson
        prefs.parentLastSyncAt = parsed.syncedAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
        ExamWidgetUpdater.updateAllWidgets(context)
        AppActionLogger.logAction(context, "SYNC", "parent_snapshot_saved")
        parseParentStudentSnapshot(stampedJson) ?: parsed
    }
}
