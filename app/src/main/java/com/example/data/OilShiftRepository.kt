package com.example.data

import com.example.data.local.DayNoteDao
import com.example.data.local.DayNoteEntity
import com.example.data.local.HolidayDao
import com.example.data.local.HolidayEntity
import com.example.data.local.HolidaySeedData
import com.example.data.local.WorkAlarmDao
import com.example.data.local.WorkAlarmEntity
import com.example.model.AppLanguage
import com.example.model.UserProfile
import kotlinx.coroutines.flow.Flow

class OilShiftRepository(
    private val holidayDao: HolidayDao,
    private val dayNoteDao: DayNoteDao,
    private val workAlarmDao: WorkAlarmDao,
    private val prefsRepo: UserPreferencesRepository
) {
    val userProfile: Flow<UserProfile> = prefsRepo.userProfileFlow
    val holidays: Flow<List<HolidayEntity>> = holidayDao.observeAll()
    val notes: Flow<List<DayNoteEntity>> = dayNoteDao.observeAll()
    val alarms: Flow<List<WorkAlarmEntity>> = workAlarmDao.observeAll()

    suspend fun ensureSeeded() {
        if (holidayDao.count() == 0) {
            holidayDao.insertAllIgnore(HolidaySeedData.defaultHolidays())
        }
        if (workAlarmDao.count() == 0) {
            HolidaySeedData.defaultWorkAlarms().forEach { alarm ->
                workAlarmDao.upsert(alarm)
            }
        }
    }

    suspend fun resetDefaultHolidays() {
        holidayDao.insertAllIgnore(HolidaySeedData.defaultHolidays())
    }

    suspend fun saveProfile(
        firstName: String,
        lastName: String,
        workStartIso: String,
        workEndIso: String,
        workDays: Int,
        leaveDays: Int,
        language: AppLanguage
    ) = prefsRepo.saveProfile(
        firstName = firstName,
        lastName = lastName,
        workStartIso = workStartIso,
        workEndIso = workEndIso,
        workDays = workDays,
        leaveDays = leaveDays,
        language = language,
        markOnboarded = true
    )

    suspend fun setLanguage(language: AppLanguage) = prefsRepo.setLanguage(language)

    suspend fun setDarkTheme(isDark: Boolean) = prefsRepo.setDarkTheme(isDark)

    suspend fun setCalendarType(calendarType: com.example.model.CalendarType) =
        prefsRepo.setCalendarType(calendarType)

    suspend fun setCareerServerUrl(url: String) =
        prefsRepo.setCareerServerUrl(url)

    suspend fun saveHoliday(holiday: HolidayEntity): Long = holidayDao.upsert(holiday)

    suspend fun deleteHoliday(holiday: HolidayEntity) = holidayDao.delete(holiday)

    suspend fun saveNote(note: DayNoteEntity): Long = dayNoteDao.upsert(note)

    suspend fun deleteNote(note: DayNoteEntity) = dayNoteDao.delete(note)

    suspend fun markNoteDismissed(noteId: Long, dismissedIso: String) =
        dayNoteDao.markDismissed(noteId, dismissedIso)

    suspend fun saveAlarm(alarm: WorkAlarmEntity): Long = workAlarmDao.upsert(alarm)

    suspend fun deleteAlarm(alarm: WorkAlarmEntity) = workAlarmDao.delete(alarm)
}
