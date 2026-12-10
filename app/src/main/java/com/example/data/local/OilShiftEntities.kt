package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object HolidayType {
    const val NATIONAL = "NATIONAL"
    const val RELIGIOUS = "RELIGIOUS"
    const val CUSTOM = "CUSTOM"
}

@Entity(
    tableName = "holidays",
    indices = [Index(value = ["keyId"], unique = true)]
)
data class HolidayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val keyId: String,
    val dateIso: String,
    val type: String, // NATIONAL, RELIGIOUS, CUSTOM
    val nameAr: String,
    val nameFr: String,
    val nameEn: String,
    val isMajorConflict: Boolean = false
)

@Entity(tableName = "day_notes")
data class DayNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val title: String,
    val details: String = "",
    val timeHour: Int = 9,
    val timeMinute: Int = 0,
    val alert10Days: Boolean = true,
    val alert2Days: Boolean = true,
    val alertDayOf: Boolean = true,
    val lastDismissedIso: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "work_alarms")
data class WorkAlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int,
    val minute: Int,
    val label: String,
    val isEnabled: Boolean = true,
    val workShiftOnly: Boolean = true,
    val repeatDaysMask: Int = 127, // bit0=Mon .. bit6=Sun
    val toneType: Int = 0 // 0=Rig Bell, 1=Radar Pulse, 2=Warm Chime
)
