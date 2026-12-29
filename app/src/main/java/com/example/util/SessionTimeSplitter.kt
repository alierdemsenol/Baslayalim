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

import com.example.data.model.StudySession
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Splits study sessions cleanly at calendar midnight (00:00:00.000) so time
 * before midnight is attributed to the previous day and time after midnight is
 * attributed to the next day. Handles clock adjustments and multi-day spans.
 */
object SessionTimeSplitter {

    fun formatDateKey(epochMs: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        fmt.timeZone = timeZone
        return fmt.format(Date(epochMs))
    }

    fun startOfNextDayMillis(epochMs: Long, timeZone: TimeZone = TimeZone.getDefault()): Long {
        val cal = Calendar.getInstance(timeZone)
        cal.timeInMillis = epochMs
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.add(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis
    }

    /**
     * Returns one or more [StudySession] slices whose summed `durationSeconds`
     * equals [baseSession].durationSeconds exactly.
     */
    fun splitSessionAcrossMidnights(
        baseSession: StudySession,
        startEpochMs: Long,
        endEpochMs: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<StudySession> {
        val totalSec = baseSession.durationSeconds
        if (totalSec <= 0L) return emptyList()

        val effectiveEnd = if (endEpochMs > 0L) endEpochMs else System.currentTimeMillis()
        val durationMs = totalSec * 1000L
        val effectiveStart = when {
            startEpochMs in 1 until effectiveEnd && (effectiveEnd - startEpochMs) >= (durationMs - 2_000L) -> startEpochMs
            else -> (effectiveEnd - durationMs).coerceAtLeast(1L)
        }

        val startDayKey = formatDateKey(effectiveStart, timeZone)
        val endDayKey = formatDateKey(effectiveEnd - 1L, timeZone)
        if (startDayKey == endDayKey) {
            return listOf(
                baseSession.copy(
                    dateFormatted = startDayKey,
                    timestamp = if (baseSession.timestamp > 0L) baseSession.timestamp else effectiveEnd
                )
            )
        }

        data class DayWindow(val dateKey: String, val startMs: Long, val endMs: Long) {
            val spanMs: Long get() = (endMs - startMs).coerceAtLeast(0L)
        }

        val windows = mutableListOf<DayWindow>()
        var cursor = effectiveStart
        var guard = 0
        while (cursor < effectiveEnd && guard < 366) {
            val nextMidnight = startOfNextDayMillis(cursor, timeZone)
            val sliceEnd = minOf(nextMidnight, effectiveEnd)
            val dayKey = formatDateKey(cursor, timeZone)
            if (sliceEnd > cursor) {
                windows.add(DayWindow(dayKey, cursor, sliceEnd))
            }
            if (sliceEnd <= cursor) break
            cursor = sliceEnd
            guard++
        }

        if (windows.isEmpty()) {
            return listOf(baseSession.copy(dateFormatted = endDayKey, timestamp = effectiveEnd))
        }
        if (windows.size == 1) {
            return listOf(baseSession.copy(dateFormatted = windows.first().dateKey, timestamp = effectiveEnd))
        }

        val totalSpanMs = windows.sumOf { it.spanMs }.coerceAtLeast(1L)
        var remainingSec = totalSec
        val lastIdx = windows.lastIndex

        return windows.mapIndexedNotNull { idx, w ->
            val sliceSec = if (idx == lastIdx) {
                remainingSec.coerceAtLeast(0L)
            } else {
                val proportional = Math.round(totalSec.toDouble() * (w.spanMs.toDouble() / totalSpanMs.toDouble()))
                    .coerceIn(0L, remainingSec)
                remainingSec -= proportional
                proportional
            }
            if (sliceSec <= 0L) return@mapIndexedNotNull null
            val sliceBlocks = if (idx == lastIdx) baseSession.blocksCompleted else 0
            // Timestamp strictly inside the slice's calendar day for clean sorting and agenda linkage
            val sliceTs = (w.endMs - 1L).coerceAtLeast(w.startMs)
            baseSession.copy(
                id = 0,
                durationSeconds = sliceSec,
                blocksCompleted = sliceBlocks,
                dateFormatted = w.dateKey,
                timestamp = sliceTs
            )
        }.ifEmpty {
            listOf(baseSession.copy(dateFormatted = endDayKey, timestamp = effectiveEnd))
        }
    }
}
