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

package com.example.data.model

import com.example.util.TranslationHelper
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class SavedPeerDevice(
    val id: String,
    val brand: String,
    val model: String = "",
    val deviceCode: String = "",
    val username: String = "",
    val ip: String,
    val port: Int = 8888,
    val role: String = "STUDENT",
    val lastSeenAt: Long = System.currentTimeMillis()
) {
    fun hardwareLabel(): String {
        val b = brand.trim()
        val m = model.trim()
        return when {
            b.isNotEmpty() && m.isNotEmpty() && !m.equals(b, ignoreCase = true) -> "$b $m"
            m.isNotEmpty() -> m
            b.isNotEmpty() -> b
            else -> "Android"
        }
    }

    fun compactSummary(): String {
        val hw = hardwareLabel()
        return if (deviceCode.isNotBlank()) "$hw • #$deviceCode" else hw
    }

    companion object {
        fun encodeList(items: List<SavedPeerDevice>): String {
            val arr = JSONArray()
            items.forEach { d ->
                arr.put(JSONObject().apply {
                    put("id", d.id)
                    put("brand", d.brand)
                    put("model", d.model)
                    put("deviceCode", d.deviceCode)
                    put("username", d.username)
                    put("ip", d.ip)
                    put("port", d.port)
                    put("role", d.role)
                    put("lastSeenAt", d.lastSeenAt)
                })
            }
            return arr.toString()
        }

        fun decodeList(raw: String): List<SavedPeerDevice> {
            if (raw.isBlank() || raw == "[]") return emptyList()
            return try {
                val arr = JSONArray(raw)
                buildList(arr.length()) {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val id = o.optString("id", "").trim()
                        val brand = o.optString("brand", "").trim()
                        val model = o.optString("model", "").trim()
                        val deviceCode = o.optString("deviceCode", "").trim()
                        val username = o.optString("username", "").trim()
                        val ip = o.optString("ip", "").trim()
                        if (ip.isNotEmpty() || deviceCode.isNotEmpty() || username.isNotEmpty()) {
                            add(
                                SavedPeerDevice(
                                    id = id.ifBlank { deviceCode.ifBlank { "${brand}_${model}_$ip" } },
                                    brand = brand.ifBlank { "Android" },
                                    model = model,
                                    deviceCode = deviceCode,
                                    username = username,
                                    ip = ip,
                                    port = o.optInt("port", 8888),
                                    role = o.optString("role", "STUDENT"),
                                    lastSeenAt = o.optLong("lastSeenAt", 0L)
                                )
                            )
                        }
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}

data class DiscoveredPeer(
    val brand: String,
    val model: String = "",
    val deviceCode: String = "",
    val username: String = "",
    val ip: String,
    val port: Int,
    val role: String,   // "STUDENT" or "PARENT"
    val mode: String,   // "TRANSFER" or "PARENT_PAIRING"
    val lastSeenMs: Long = System.currentTimeMillis()
) {
    val stableId: String get() = deviceCode.takeIf { it.isNotBlank() } ?: "${brand.lowercase(Locale.US)}|${model.lowercase(Locale.US)}|$ip"

    fun hardwareLabel(): String {
        val b = brand.trim()
        val m = model.trim()
        return when {
            b.isNotEmpty() && m.isNotEmpty() && !m.equals(b, ignoreCase = true) -> "$b $m"
            m.isNotEmpty() -> m
            b.isNotEmpty() -> b
            else -> "Android"
        }
    }

    fun compactSummary(): String {
        val hw = hardwareLabel()
        return if (deviceCode.isNotBlank()) "$hw • #$deviceCode" else hw
    }
}

data class SavedBookEntry(
    val bookName: String,
    val examStage: String, // "TYT", "AYT", "YDT", "SÖZEL", "SAYISAL", "GY-GK", "ALAN", or ""
    val subject: String,
    val publisher: String = "",
    val lastUsedAt: Long = System.currentTimeMillis(),
    val isCompleted: Boolean = false,
    val completedAt: Long = 0L
) {
    fun displayFullTitle(): String = SavedBookHelper.formatCombinedName(publisher, bookName)
}

object SavedBookHelper {

    fun formatCombinedName(publisher: String, bookName: String): String {
        val cleanBook = bookName.trim()
        val cleanPub = publisher.trim()
        return when {
            cleanBook.isEmpty() -> cleanPub
            cleanPub.isEmpty() -> cleanBook
            cleanBook.startsWith("$cleanPub ", ignoreCase = true) || cleanBook.equals(cleanPub, ignoreCase = true) -> cleanBook
            else -> "$cleanPub $cleanBook"
        }
    }

    fun encodeList(items: List<SavedBookEntry>): String {
        val arr = JSONArray()
        items.forEach { b ->
            arr.put(JSONObject().apply {
                put("bookName", b.bookName)
                put("examStage", b.examStage)
                put("subject", b.subject)
                put("publisher", b.publisher)
                put("lastUsedAt", b.lastUsedAt)
                if (b.isCompleted) {
                    put("isCompleted", true)
                    put("completedAt", b.completedAt)
                }
            })
        }
        return arr.toString()
    }

    fun decodeList(raw: String): List<SavedBookEntry> {
        if (raw.isBlank() || raw == "[]") return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val name = o.optString("bookName", "").trim()
                    val subj = o.optString("subject", "").trim()
                    val stage = o.optString("examStage", "").trim().uppercase(Locale.forLanguageTag("tr"))
                    val pub = o.optString("publisher", "").trim()
                    val completed = o.optBoolean("isCompleted", false)
                    val completedAt = o.optLong("completedAt", 0L)
                    if (name.isNotEmpty() && subj.isNotEmpty()) {
                        add(
                            SavedBookEntry(
                                bookName = name,
                                examStage = stage,
                                subject = subj,
                                publisher = pub,
                                lastUsedAt = o.optLong("lastUsedAt", 0L),
                                isCompleted = completed,
                                completedAt = if (completed) completedAt else 0L
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun normalizeSubject(subject: String): String {
        val trForm = TranslationHelper.canonicalSubject(subject).trim().lowercase(Locale.forLanguageTag("tr"))
        return trForm
    }

    private fun normalizeStage(stage: String): String {
        return stage.trim().uppercase(Locale.forLanguageTag("tr"))
    }

    fun parseBookNames(rawInput: String): List<String> {
        if (rawInput.isBlank()) return emptyList()
        val tr = Locale.forLanguageTag("tr")
        val seen = HashSet<String>()
        return rawInput.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .filter { seen.add(it.lowercase(tr)) }
    }

    private fun upsertSingleBook(
        existing: List<SavedBookEntry>,
        singleBookName: String,
        examStage: String,
        subject: String,
        publisher: String = "",
        timestamp: Long = System.currentTimeMillis(),
        isCompleted: Boolean? = null,
        completedAt: Long? = null
    ): List<SavedBookEntry> {
        val cleanSubj = TranslationHelper.canonicalSubject(subject).trim()
        val cleanStage = normalizeStage(examStage)
        var cleanPublisher = publisher.trim()
        var cleanBook = singleBookName.trim()
        if (cleanPublisher.isNotEmpty() && cleanBook.startsWith("$cleanPublisher ", ignoreCase = true)) {
            val stripped = cleanBook.substring(cleanPublisher.length).trim()
            if (stripped.isNotEmpty()) {
                cleanBook = stripped
            }
        }
        if (cleanBook.isEmpty() || cleanSubj.isEmpty()) return existing

        val tr = Locale.forLanguageTag("tr")
        val normBook = cleanBook.lowercase(tr)
        val normSubj = normalizeSubject(cleanSubj)

        val prevMatch = existing.firstOrNull {
            val sameStageAndSubj = normalizeStage(it.examStage) == cleanStage &&
                normalizeSubject(it.subject) == normSubj
            if (!sameStageAndSubj) return@firstOrNull false
            val existingBookLower = it.bookName.trim().lowercase(tr)
            val existingCombinedLower = it.displayFullTitle().lowercase(tr)
            existingBookLower == normBook ||
                (cleanPublisher.isEmpty() && existingCombinedLower == normBook)
        }
        val resolvedBookName = prevMatch?.bookName?.trim() ?: cleanBook
        val resolvedPublisher = cleanPublisher.ifEmpty { prevMatch?.publisher.orEmpty() }
        val resolvedCompleted = isCompleted ?: prevMatch?.isCompleted ?: false
        val resolvedCompletedAt = if (resolvedCompleted) {
            maxOf(completedAt ?: 0L, prevMatch?.completedAt ?: 0L).let {
                if (it > 0L) it else timestamp
            }
        } else 0L

        val updated = existing.filterNot { it === prevMatch || (
            it.bookName.trim().lowercase(tr) == resolvedBookName.lowercase(tr) &&
                normalizeStage(it.examStage) == cleanStage &&
                normalizeSubject(it.subject) == normSubj
            )
        }.toMutableList()

        updated.add(
            0,
            SavedBookEntry(
                bookName = resolvedBookName,
                examStage = cleanStage,
                subject = cleanSubj,
                publisher = resolvedPublisher,
                lastUsedAt = maxOf(timestamp, prevMatch?.lastUsedAt ?: 0L),
                isCompleted = resolvedCompleted,
                completedAt = resolvedCompletedAt
            )
        )
        return updated.sortedByDescending { it.lastUsedAt }.take(200)
    }

    fun upsertBook(
        existing: List<SavedBookEntry>,
        bookName: String,
        examStage: String,
        subject: String,
        timestamp: Long = System.currentTimeMillis(),
        publisher: String = ""
    ): List<SavedBookEntry> {
        val names = parseBookNames(bookName)
        if (names.isEmpty()) return existing
        var current = existing
        names.forEachIndexed { idx, singleName ->
            current = upsertSingleBook(
                existing = current,
                singleBookName = singleName,
                examStage = examStage,
                subject = subject,
                publisher = publisher,
                timestamp = timestamp + idx
            )
        }
        return current
    }

    fun mergeBookEntry(existing: List<SavedBookEntry>, incoming: SavedBookEntry): List<SavedBookEntry> {
        return upsertSingleBook(
            existing = existing,
            singleBookName = incoming.bookName,
            examStage = incoming.examStage,
            subject = incoming.subject,
            publisher = incoming.publisher,
            timestamp = incoming.lastUsedAt,
            isCompleted = if (incoming.isCompleted) true else null,
            completedAt = if (incoming.isCompleted) incoming.completedAt else null
        )
    }

    fun markCompleted(
        existing: List<SavedBookEntry>,
        target: SavedBookEntry,
        completedAt: Long = System.currentTimeMillis()
    ): List<SavedBookEntry> {
        val tr = Locale.forLanguageTag("tr")
        val normBook = target.bookName.trim().lowercase(tr)
        val normStage = normalizeStage(target.examStage)
        val normSubj = normalizeSubject(target.subject)
        return existing.map { entry ->
            if (entry.bookName.trim().lowercase(tr) == normBook &&
                normalizeStage(entry.examStage) == normStage &&
                normalizeSubject(entry.subject) == normSubj
            ) {
                entry.copy(
                    isCompleted = true,
                    completedAt = completedAt,
                    lastUsedAt = maxOf(entry.lastUsedAt, completedAt)
                )
            } else entry
        }
    }

    fun deleteBook(
        existing: List<SavedBookEntry>,
        target: SavedBookEntry
    ): List<SavedBookEntry> {
        val tr = Locale.forLanguageTag("tr")
        val normBook = target.bookName.trim().lowercase(tr)
        val normStage = normalizeStage(target.examStage)
        val normSubj = normalizeSubject(target.subject)
        return existing.filterNot { entry ->
            entry.bookName.trim().lowercase(tr) == normBook &&
                normalizeStage(entry.examStage) == normStage &&
                normalizeSubject(entry.subject) == normSubj
        }
    }

    fun replaceBook(
        existing: List<SavedBookEntry>,
        oldEntry: SavedBookEntry,
        newBookNameInput: String,
        newExamStage: String,
        newSubject: String,
        newPublisher: String = "",
        timestamp: Long = System.currentTimeMillis()
    ): List<SavedBookEntry> {
        val parsed = parseBookNames(newBookNameInput)
        val cleanSubj = TranslationHelper.canonicalSubject(newSubject).trim()
        if (parsed.isEmpty() || cleanSubj.isEmpty()) return existing
        val withoutOld = deleteBook(existing, oldEntry)
        var current = withoutOld
        parsed.forEachIndexed { idx, singleName ->
            current = upsertSingleBook(
                existing = current,
                singleBookName = singleName,
                examStage = newExamStage,
                subject = cleanSubj,
                publisher = newPublisher,
                timestamp = timestamp + idx,
                isCompleted = oldEntry.isCompleted,
                completedAt = oldEntry.completedAt
            )
        }
        return current
    }

    fun branchSortRank(subject: String): Int {
        val raw = normalizeSubject(subject)
        val s = raw
            .removePrefix("tyt ")
            .removePrefix("ayt ")
            .removePrefix("ydt ")
            .removePrefix("lgs ")
            .removePrefix("kpss ")
            .trim()
        return when {
            s == "türkçe" -> 10
            s == "paragraf" -> 11
            s == "türk dili ve edebiyatı" || s == "edebiyat" -> 12
            s == "matematik" -> 20
            s == "problem" -> 21
            s == "geometri" -> 22
            s == "fizik" -> 30
            s == "kimya" -> 31
            s == "biyoloji" -> 32
            s == "fen bilimleri" -> 33
            s.contains("tarih") -> 40
            s.contains("coğrafya") -> 41
            s.contains("felsefe") || s == "psikoloji" || s == "sosyoloji" || s == "mantık" -> 42
            s.contains("din") || s.contains("vatandaşlık") -> 43
            raw.startsWith("ydt") || s == "ingilizce" || s == "almanca" || s == "fransızca" || s == "arapça" || s == "rusça" || s == "kelime" || s == "okuma & çeviri" || s == "dil bilgisi" -> 50
            s.contains("eğitim") || s.contains("alan") -> 60
            else -> 99
        }
    }

    fun sortBooksByBranch(books: List<SavedBookEntry>): List<SavedBookEntry> {
        val tr = Locale.forLanguageTag("tr")
        return books.sortedWith(
            compareBy<SavedBookEntry>(
                { branchSortRank(it.subject) },
                { normalizeSubject(it.subject) },
                { it.displayFullTitle().lowercase(tr) }
            )
        )
    }

    fun isLgsNumericalSubject(subject: String): Boolean {
        val s = normalizeSubject(subject)
        return s == "lgs matematik" || s == "lgs problem" || s == "lgs geometri" || s == "lgs fen bilimleri"
    }

    fun isKpssAlanSubject(subject: String): Boolean {
        val s = normalizeSubject(subject)
        return s.contains("eğitim") || s.contains("alan")
    }

    fun filterSuggestionEntries(
        savedBooks: List<SavedBookEntry>,
        examStage: String,
        subject: String,
        query: String = ""
    ): List<SavedBookEntry> {
        val targetStage = normalizeStage(examStage)
        val targetSubj = normalizeSubject(subject)
        if (targetSubj.isEmpty()) return emptyList()

        val tr = Locale.forLanguageTag("tr")
        val q = query.trim().lowercase(tr)
        val matched = savedBooks.filter { entry ->
            !entry.isCompleted &&
                normalizeStage(entry.examStage) == targetStage &&
                normalizeSubject(entry.subject) == targetSubj
        }
            .filter { entry ->
                q.isEmpty() ||
                    entry.bookName.lowercase(tr).contains(q) ||
                    entry.publisher.lowercase(tr).contains(q) ||
                    entry.displayFullTitle().lowercase(tr).contains(q)
            }
            .sortedWith(
                compareByDescending<SavedBookEntry> {
                    if (q.isEmpty()) false
                    else it.displayFullTitle().lowercase(tr).startsWith(q) ||
                        it.bookName.lowercase(tr).startsWith(q)
                }.thenByDescending { it.lastUsedAt }
            )

        val seen = HashSet<String>()
        return matched.filter { entry ->
            seen.add(entry.displayFullTitle().lowercase(tr))
        }
    }

    /**
     * Strictly matches BOTH examStage (e.g. TYT vs AYT) and subject (e.g. Fizik).
     * Selecting TYT + Fizik will NEVER return books saved for AYT + Fizik or TYT + Kimya.
     * Displays Publisher before BookName with a space.
     */
    fun filterSuggestions(
        savedBooks: List<SavedBookEntry>,
        examStage: String,
        subject: String,
        query: String = ""
    ): List<String> {
        return filterSuggestionEntries(savedBooks, examStage, subject, query).map { it.displayFullTitle() }
    }

    fun backfillFromNotes(
        existing: List<SavedBookEntry>,
        notes: List<DailyNote>,
        examTarget: String
    ): List<SavedBookEntry> {
        var current = existing
        notes.forEach { note ->
            note.getSubjectBullets().forEach { b ->
                val book = b.sourceBook.trim()
                if (book.isNotEmpty() && b.subject.isNotBlank()) {
                    val stage = if (examTarget == "YKS") b.examStage else ""
                    current = upsertBook(current, book, stage, b.subject, note.timestamp)
                }
            }
        }
        return current
    }
}

data class ParentStudentSnapshot(
    val studentName: String = "",
    val studentUsername: String = "",
    val studentBrand: String = "",
    val studentModel: String = "",
    val studentDeviceCode: String = "",
    val examTarget: String = "YKS",
    val userTrack: String = "Sayısal",
    val ydtLanguage: String = "İngilizce",
    val syncedAtMillis: Long = 0L,
    val firstUsageTimestamp: Long = 0L,
    val customTytExamDate: Long = 0L,
    val customAytExamDate: Long = 0L,
    val customMsuExamDate: Long = 0L,
    val customLgsExamDate: Long = 0L,
    val customKpssExamDate: Long = 0L,
    val sessions: List<StudySession> = emptyList(),
    val customTimers: List<CustomTimer> = emptyList(),
    val dailyNotes: List<DailyNote> = emptyList()
) {
    fun compactDeviceInfo(): String {
        val hw = when {
            studentBrand.isNotBlank() && studentModel.isNotBlank() && !studentModel.equals(studentBrand, ignoreCase = true) ->
                "$studentBrand $studentModel"
            studentModel.isNotBlank() -> studentModel
            studentBrand.isNotBlank() -> studentBrand
            else -> "Android"
        }
        return if (studentDeviceCode.isNotBlank()) "$hw • #$studentDeviceCode" else hw
    }
}
