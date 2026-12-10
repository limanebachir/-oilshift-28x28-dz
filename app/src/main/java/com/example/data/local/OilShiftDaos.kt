package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HolidayDao {
    @Query("SELECT * FROM holidays ORDER BY dateIso ASC")
    fun observeAll(): Flow<List<HolidayEntity>>

    @Query("SELECT COUNT(*) FROM holidays")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(holidays: List<HolidayEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(holiday: HolidayEntity): Long

    @Update
    suspend fun update(holiday: HolidayEntity)

    @Delete
    suspend fun delete(holiday: HolidayEntity)
}

@Dao
interface DayNoteDao {
    @Query("SELECT * FROM day_notes ORDER BY dateIso ASC, timeHour ASC, timeMinute ASC")
    fun observeAll(): Flow<List<DayNoteEntity>>

    @Query("SELECT * FROM day_notes WHERE dateIso = :dateIso ORDER BY timeHour ASC, timeMinute ASC")
    fun observeByDate(dateIso: String): Flow<List<DayNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: DayNoteEntity): Long

    @Delete
    suspend fun delete(note: DayNoteEntity)

    @Query("UPDATE day_notes SET lastDismissedIso = :dismissedIso WHERE id = :id")
    suspend fun markDismissed(id: Long, dismissedIso: String)
}

@Dao
interface WorkAlarmDao {
    @Query("SELECT * FROM work_alarms ORDER BY hour ASC, minute ASC")
    fun observeAll(): Flow<List<WorkAlarmEntity>>

    @Query("SELECT COUNT(*) FROM work_alarms")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(alarm: WorkAlarmEntity): Long

    @Update
    suspend fun update(alarm: WorkAlarmEntity)

    @Delete
    suspend fun delete(alarm: WorkAlarmEntity)
}
