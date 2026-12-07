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

package com.example.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.StudySession
import kotlinx.coroutines.flow.Flow

@Dao
interface StudySessionDao {

    @Query("SELECT * FROM study_sessions ORDER BY timestamp DESC")
    fun getAllSessions(): Flow<List<StudySession>>

    @Query("SELECT * FROM study_sessions ORDER BY timestamp DESC")
    suspend fun getAllSessionsOnce(): List<StudySession>

    @Query("SELECT * FROM study_sessions WHERE dateFormatted = :dateStr ORDER BY timestamp DESC")
    fun getSessionsForDate(dateStr: String): Flow<List<StudySession>>

    @Query("SELECT SUM(durationSeconds) FROM study_sessions WHERE dateFormatted = :dateStr")
    fun getTotalStudySecondsForDate(dateStr: String): Flow<Long?>

    @Query("SELECT SUM(durationSeconds) FROM study_sessions WHERE dateFormatted = :dateStr")
    suspend fun getTotalStudySecondsForDateOnce(dateStr: String): Long?

    @Query("SELECT SUM(blocksCompleted) FROM study_sessions WHERE dateFormatted = :dateStr AND sessionType = 'POMODORO'")
    fun getTotalPomodoroBlocksForDate(dateStr: String): Flow<Int?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: StudySession): Long

    @Query("UPDATE study_sessions SET dateFormatted = :newDateStr WHERE timestamp = :ts AND dateFormatted = :oldDateStr")
    suspend fun moveSessionDate(ts: Long, oldDateStr: String, newDateStr: String)

    @Query("UPDATE study_sessions SET dateFormatted = :newDateStr WHERE dateFormatted = :oldDateStr")
    suspend fun moveAllSessionsToDate(oldDateStr: String, newDateStr: String)

    @Query("UPDATE study_sessions SET subject = :subject, examStage = :examStage WHERE timestamp = :ts")
    suspend fun updateSessionMeta(ts: Long, subject: String, examStage: String)

    @Delete
    suspend fun deleteSession(session: StudySession)

    @Query("DELETE FROM study_sessions")
    suspend fun clearAllSessions()
}
