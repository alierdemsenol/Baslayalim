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
import com.example.data.model.CustomTimer
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomTimerDao {

    @Query("SELECT * FROM custom_timers ORDER BY targetTimestamp ASC")
    fun getAllCustomTimers(): Flow<List<CustomTimer>>

    @Query("SELECT * FROM custom_timers ORDER BY targetTimestamp ASC")
    suspend fun getAllTimersOnce(): List<CustomTimer>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTimer(timer: CustomTimer): Long

    @Delete
    suspend fun deleteTimer(timer: CustomTimer)

    @Query("DELETE FROM custom_timers")
    suspend fun clearAllTimers()
}
