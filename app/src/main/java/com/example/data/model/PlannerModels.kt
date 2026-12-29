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

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class TodoTask(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val dateKey: String, // yyyy-MM-dd
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val reminderHour: Int? = null,
    val reminderMinute: Int? = null
) {
    val hasReminder: Boolean
        get() = reminderHour != null && reminderMinute != null &&
            reminderHour in 0..23 && reminderMinute in 0..59

    fun formattedReminderTime(): String? {
        if (!hasReminder) return null
        return String.format(Locale.US, "%02d:%02d", reminderHour, reminderMinute)
    }
}

object TodoTaskHelper {

    fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun encodeList(items: List<TodoTask>): String {
        val arr = JSONArray()
        items.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("dateKey", t.dateKey)
                    put("isDone", t.isDone)
                    put("createdAt", t.createdAt)
                    put("updatedAt", t.updatedAt)
                    if (t.hasReminder) {
                        put("reminderHour", t.reminderHour)
                        put("reminderMinute", t.reminderMinute)
                    }
                }
            )
        }
        return arr.toString()
    }

    fun decodeList(raw: String): List<TodoTask> {
        if (raw.isBlank() || raw == "[]") return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val title = o.optString("title", "").trim()
                    val dateKey = o.optString("dateKey", "").trim().ifBlank { todayDateKey() }
                    if (title.isNotEmpty()) {
                        val created = o.optLong("createdAt", 0L)
                        val hasHour = o.has("reminderHour") && !o.isNull("reminderHour")
                        val hasMinute = o.has("reminderMinute") && !o.isNull("reminderMinute")
                        val rHour = if (hasHour) o.optInt("reminderHour", -1).takeIf { it in 0..23 } else null
                        val rMin = if (hasMinute) o.optInt("reminderMinute", -1).takeIf { it in 0..59 } else null
                        add(
                            TodoTask(
                                id = o.optString("id", "").ifBlank { "${dateKey}_${created}_$i" },
                                title = title,
                                dateKey = dateKey,
                                isDone = o.optBoolean("isDone", false),
                                createdAt = created,
                                updatedAt = o.optLong("updatedAt", created),
                                reminderHour = if (rHour != null && rMin != null) rHour else null,
                                reminderMinute = if (rHour != null && rMin != null) rMin else null
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addTask(
        existing: List<TodoTask>,
        title: String,
        dateKey: String,
        reminderHour: Int? = null,
        reminderMinute: Int? = null
    ): List<TodoTask> {
        val clean = title.trim()
        if (clean.isEmpty()) return existing
        val now = System.currentTimeMillis()
        val validHour = reminderHour?.takeIf { it in 0..23 }
        val validMin = reminderMinute?.takeIf { it in 0..59 }
        val task = TodoTask(
            id = UUID.randomUUID().toString(),
            title = clean,
            dateKey = dateKey.ifBlank { todayDateKey() },
            isDone = false,
            createdAt = now,
            updatedAt = now,
            reminderHour = if (validHour != null && validMin != null) validHour else null,
            reminderMinute = if (validHour != null && validMin != null) validMin else null
        )
        return listOf(task) + existing
    }

    fun toggleTask(existing: List<TodoTask>, taskId: String): List<TodoTask> {
        val now = System.currentTimeMillis()
        return existing.map { t ->
            if (t.id == taskId) t.copy(isDone = !t.isDone, updatedAt = now) else t
        }
    }

    fun updateTask(
        existing: List<TodoTask>,
        taskId: String,
        newTitle: String,
        newDateKey: String,
        reminderHour: Int? = null,
        reminderMinute: Int? = null
    ): List<TodoTask> {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return existing
        val now = System.currentTimeMillis()
        val validHour = reminderHour?.takeIf { it in 0..23 }
        val validMin = reminderMinute?.takeIf { it in 0..59 }
        return existing.map { t ->
            if (t.id == taskId) {
                t.copy(
                    title = clean,
                    dateKey = newDateKey.ifBlank { t.dateKey },
                    updatedAt = now,
                    reminderHour = if (validHour != null && validMin != null) validHour else null,
                    reminderMinute = if (validHour != null && validMin != null) validMin else null
                )
            } else t
        }
    }

    fun deleteTask(existing: List<TodoTask>, taskId: String): List<TodoTask> {
        return existing.filterNot { it.id == taskId }
    }

    fun mergeLists(local: List<TodoTask>, incoming: List<TodoTask>): List<TodoTask> {
        val map = linkedMapOf<String, TodoTask>()
        local.forEach { map[it.id] = it }
        incoming.forEach { inc ->
            val prev = map[inc.id]
            if (prev == null || inc.updatedAt >= prev.updatedAt) {
                map[inc.id] = inc
            }
        }
        return map.values.sortedWith(compareBy<TodoTask>({ it.isDone }, { it.dateKey }, { -it.createdAt }))
    }

    fun tasksForDate(all: List<TodoTask>, dateKey: String): List<TodoTask> {
        return all.filter { it.dateKey == dateKey }
            .sortedWith(compareBy<TodoTask>({ it.isDone }, { it.createdAt }))
    }
}

data class WeeklyPlanItem(
    val id: String = UUID.randomUUID().toString(),
    val dateKey: String, // yyyy-MM-dd
    val examStage: String = "", // TYT, AYT, YDT, SÖZEL, SAYISAL, GY-GK, ALAN, KARISIK, or ""
    val entryType: String = TYPE_SUBJECT, // SUBJECT, BRANCH_MOCK, FULL_MOCK
    val subject: String = "",
    val topic: String = "",
    val startTime: String = "", // optional HH:mm
    val endTime: String = "",   // optional HH:mm
    val targetQuestions: Int = 0,
    val targetMinutes: Int = 0,
    val priority: String = PRIORITY_NORMAL, // LOW, NORMAL, HIGH
    val note: String = "",
    val isCompleted: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val TYPE_SUBJECT = "SUBJECT"
        const val TYPE_BRANCH_MOCK = "BRANCH_MOCK"
        const val TYPE_FULL_MOCK = "FULL_MOCK"
        const val PRIORITY_LOW = "LOW"
        const val PRIORITY_NORMAL = "NORMAL"
        const val PRIORITY_HIGH = "HIGH"
    }
}

object WeeklyPlanHelper {

    private fun priorityRank(p: String): Int = when (p) {
        WeeklyPlanItem.PRIORITY_HIGH -> 0
        WeeklyPlanItem.PRIORITY_NORMAL -> 1
        else -> 2
    }

    private val itemComparator: Comparator<WeeklyPlanItem> = compareBy(
        { it.dateKey },
        { it.isCompleted },
        { if (it.startTime.isBlank()) 1 else 0 },
        { it.startTime },
        { it.endTime },
        { priorityRank(it.priority) }
    )

    fun encodeList(items: List<WeeklyPlanItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("dateKey", item.dateKey)
                    put("examStage", item.examStage)
                    put("entryType", item.entryType)
                    put("subject", item.subject)
                    put("topic", item.topic)
                    put("startTime", item.startTime)
                    put("endTime", item.endTime)
                    put("targetQuestions", item.targetQuestions)
                    put("targetMinutes", item.targetMinutes)
                    put("priority", item.priority)
                    put("note", item.note)
                    put("isCompleted", item.isCompleted)
                    put("updatedAt", item.updatedAt)
                }
            )
        }
        return arr.toString()
    }

    fun decodeList(raw: String): List<WeeklyPlanItem> {
        if (raw.isBlank() || raw == "[]") return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val dateKey = o.optString("dateKey", "").trim()
                    if (dateKey.isNotEmpty()) {
                        val entryType = o.optString("entryType", WeeklyPlanItem.TYPE_SUBJECT)
                            .takeIf {
                                it == WeeklyPlanItem.TYPE_SUBJECT ||
                                    it == WeeklyPlanItem.TYPE_BRANCH_MOCK ||
                                    it == WeeklyPlanItem.TYPE_FULL_MOCK
                            } ?: WeeklyPlanItem.TYPE_SUBJECT
                        val priority = o.optString("priority", WeeklyPlanItem.PRIORITY_NORMAL)
                            .takeIf {
                                it == WeeklyPlanItem.PRIORITY_LOW ||
                                    it == WeeklyPlanItem.PRIORITY_NORMAL ||
                                    it == WeeklyPlanItem.PRIORITY_HIGH
                            } ?: WeeklyPlanItem.PRIORITY_NORMAL
                        add(
                            WeeklyPlanItem(
                                id = o.optString("id", "").ifBlank { "${dateKey}_${i}_${o.optLong("updatedAt", 0L)}" },
                                dateKey = dateKey,
                                examStage = o.optString("examStage", "").trim(),
                                entryType = entryType,
                                subject = o.optString("subject", "").trim(),
                                topic = o.optString("topic", "").trim(),
                                startTime = o.optString("startTime", "").trim(),
                                endTime = o.optString("endTime", "").trim(),
                                targetQuestions = o.optInt("targetQuestions", 0).coerceAtLeast(0),
                                targetMinutes = o.optInt("targetMinutes", 0).coerceAtLeast(0),
                                priority = priority,
                                note = o.optString("note", "").trim(),
                                isCompleted = o.optBoolean("isCompleted", false),
                                updatedAt = o.optLong("updatedAt", 0L)
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun upsertItem(existing: List<WeeklyPlanItem>, item: WeeklyPlanItem): List<WeeklyPlanItem> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        val updated = existing.filterNot { it.id == stamped.id } + stamped
        return updated.sortedWith(itemComparator)
    }

    fun toggleCompleted(existing: List<WeeklyPlanItem>, itemId: String): List<WeeklyPlanItem> {
        val now = System.currentTimeMillis()
        return existing.map {
            if (it.id == itemId) it.copy(isCompleted = !it.isCompleted, updatedAt = now) else it
        }
    }

    fun deleteItem(existing: List<WeeklyPlanItem>, itemId: String): List<WeeklyPlanItem> {
        return existing.filterNot { it.id == itemId }
    }

    fun mergeLists(local: List<WeeklyPlanItem>, incoming: List<WeeklyPlanItem>): List<WeeklyPlanItem> {
        val map = linkedMapOf<String, WeeklyPlanItem>()
        local.forEach { map[it.id] = it }
        incoming.forEach { inc ->
            val prev = map[inc.id]
            if (prev == null || inc.updatedAt >= prev.updatedAt) {
                map[inc.id] = inc
            }
        }
        return map.values.sortedWith(itemComparator)
    }

    fun itemsForDate(all: List<WeeklyPlanItem>, dateKey: String): List<WeeklyPlanItem> {
        return all.filter { it.dateKey == dateKey }
            .sortedWith(itemComparator)
    }

    fun currentWeekDates(anchorDateKey: String? = null): List<String> {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        if (!anchorDateKey.isNullOrBlank()) {
            try {
                fmt.parse(anchorDateKey)?.let { cal.time = it }
            } catch (_: Exception) {
            }
        }
        cal.firstDayOfWeek = Calendar.MONDAY
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val offsetFromMonday = when (dow) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> -1
            Calendar.WEDNESDAY -> -2
            Calendar.THURSDAY -> -3
            Calendar.FRIDAY -> -4
            Calendar.SATURDAY -> -5
            Calendar.SUNDAY -> -6
            else -> 0
        }
        cal.add(Calendar.DAY_OF_MONTH, offsetFromMonday)
        return List(7) { idx ->
            val key = fmt.format(cal.time)
            cal.add(Calendar.DAY_OF_MONTH, 1)
            key
        }
    }

    fun encodeTutorialSet(keys: Set<String>): String {
        val arr = JSONArray()
        keys.map { it.trim() }.filter { it.isNotEmpty() }.sorted().forEach { arr.put(it) }
        return arr.toString()
    }

    fun decodeTutorialSet(raw: String): Set<String> {
        if (raw.isBlank() || raw == "[]") return emptySet()
        return try {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i, "").trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        } catch (_: Exception) {
            emptySet()
        }
    }
}
