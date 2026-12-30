package com.example.util

import org.json.JSONObject

/**
 * Tracks timestamped deletion tombstones so deletions made on one device
 * propagate cleanly across manual JSON backups and automatic LAN sync
 * without resurrecting removed records on older peers.
 */
object SyncTombstoneHelper {
    private const val MAX_AGE_MS = 180L * 24L * 60L * 60L * 1000L // 180 days
    private const val MAX_ENTRIES = 1500

    private fun normalize(value: String): String =
        value.trim().lowercase().replace(Regex("\\s+"), " ")

    fun bookKey(bookName: String, subject: String, examStage: String): String =
        "book|${normalize(examStage)}|${normalize(subject)}|${normalize(bookName)}"

    fun sessionKey(startTimeMs: Long, endTimeMs: Long, title: String): String =
        "session|$startTimeMs|$endTimeMs|${normalize(title)}"

    fun timerKey(name: String, stage: String, isPomodoro: Boolean, durationSeconds: Long): String =
        "timer|$isPomodoro|$durationSeconds|${normalize(stage)}|${normalize(name)}"

    fun noteKey(dateStr: String): String =
        "note|${dateStr.trim()}"

    fun bulletKey(dateStr: String, bulletId: Long, subject: String, createdAt: Long): String =
        "bullet|${dateStr.trim()}|$bulletId|${normalize(subject)}|$createdAt"

    fun todoKey(dateStr: String, text: String, createdAt: Long): String =
        "todo|${dateStr.trim()}|$createdAt|${normalize(text)}"

    fun planKey(weekStartDateStr: String, dayOfWeek: Int, startMinute: Int, title: String): String =
        "plan|${weekStartDateStr.trim()}|$dayOfWeek|$startMinute|${normalize(title)}"

    fun decode(rawJson: String): MutableMap<String, Long> {
        val result = LinkedHashMap<String, Long>()
        if (rawJson.isBlank()) return result
        return try {
            val obj = JSONObject(rawJson)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val ts = obj.optLong(key, 0L)
                if (key.isNotBlank() && ts > 0L) {
                    result[key] = ts
                }
            }
            prune(result)
        } catch (_: Exception) {
            result
        }
    }

    fun encode(map: Map<String, Long>, nowMs: Long = System.currentTimeMillis()): String {
        val pruned = prune(map, nowMs)
        if (pruned.isEmpty()) return ""
        val obj = JSONObject()
        pruned.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    fun prune(map: Map<String, Long>, nowMs: Long = System.currentTimeMillis()): MutableMap<String, Long> {
        val minAllowed = if (nowMs > MAX_AGE_MS) nowMs - MAX_AGE_MS else 0L
        val entries = map.entries
            .filter { it.key.isNotBlank() && it.value > 0L && it.value >= minAllowed }
            .sortedByDescending { it.value }
            .take(MAX_ENTRIES)
        val out = LinkedHashMap<String, Long>(entries.size)
        for (entry in entries) {
            out[entry.key] = entry.value
        }
        return out
    }

    fun merge(
        localJson: String,
        remoteJson: String,
        nowMs: Long = System.currentTimeMillis()
    ): MutableMap<String, Long> {
        val merged = decode(localJson)
        val remote = decode(remoteJson)
        for ((key, ts) in remote) {
            val prev = merged[key]
            if (prev == null || ts > prev) {
                merged[key] = ts
            }
        }
        return prune(merged, nowMs)
    }

    fun record(
        existingJson: String,
        key: String,
        deletedAtMs: Long = System.currentTimeMillis()
    ): String {
        val map = decode(existingJson)
        val prev = map[key]
        if (prev == null || deletedAtMs >= prev) {
            map[key] = deletedAtMs
        }
        return encode(map, deletedAtMs)
    }

    fun recordAll(
        existingJson: String,
        keys: Collection<String>,
        deletedAtMs: Long = System.currentTimeMillis()
    ): String {
        if (keys.isEmpty()) return existingJson
        val map = decode(existingJson)
        for (key in keys) {
            val prev = map[key]
            if (prev == null || deletedAtMs >= prev) {
                map[key] = deletedAtMs
            }
        }
        return encode(map, deletedAtMs)
    }

    fun clearKey(
        existingJson: String,
        key: String,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        val map = decode(existingJson)
        if (!map.containsKey(key)) return existingJson
        map.remove(key)
        return encode(map, nowMs)
    }

    fun isDeleted(
        tombstones: Map<String, Long>,
        key: String,
        entityUpdatedAtMs: Long
    ): Boolean {
        val deletedAt = tombstones[key] ?: return false
        return deletedAt >= entityUpdatedAtMs
    }
}
