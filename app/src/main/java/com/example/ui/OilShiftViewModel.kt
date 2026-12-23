package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alarm.AlarmScheduler
import com.example.alarm.AlarmTonePlayer
import com.example.alarm.OilShiftNotifications
import com.example.data.OilShiftRepository
import com.example.data.UserPreferencesRepository
import com.example.data.local.DayNoteEntity
import com.example.data.local.HolidayEntity
import com.example.data.local.OilShiftDatabase
import com.example.data.local.WorkAlarmEntity
import com.example.i18n.OilShiftStrings
import com.example.model.AppLanguage
import com.example.model.CalendarType
import com.example.model.HijriCalendarHelper
import com.example.model.HijriDate
import com.example.model.ShiftDate
import com.example.model.ShiftEngine
import com.example.model.UserProfile
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

enum class NavTab {
    CALENDAR,
    HOLIDAYS,
    ALARMS,
    CAREER,
    SETTINGS
}

data class ActiveAppointmentAlert(
    val note: DayNoteEntity,
    val stageDays: Int, // 10, 2, or 0
    val targetDate: ShiftDate
)

data class RingingPayload(
    val id: String,
    val title: String,
    val subtitle: String,
    val toneType: Int,
    val noteId: Long? = null
)

data class OilShiftUiState(
    val isLoaded: Boolean = false,
    val profile: UserProfile = UserProfile(),
    val today: ShiftDate = ShiftDate.today(),
    val displayedYear: Int = ShiftDate.today().year,
    val displayedMonth: Int = ShiftDate.today().month,
    val displayedHijriYear: Int = HijriCalendarHelper.toHijri(ShiftDate.today()).year,
    val displayedHijriMonth: Int = HijriCalendarHelper.toHijri(ShiftDate.today()).month,
    val holidays: List<HolidayEntity> = emptyList(),
    val holidaysByDate: Map<String, List<HolidayEntity>> = emptyMap(),
    val notes: List<DayNoteEntity> = emptyList(),
    val notesByDate: Map<String, List<DayNoteEntity>> = emptyMap(),
    val alarms: List<WorkAlarmEntity> = emptyList(),
    val activeAlerts: List<ActiveAppointmentAlert> = emptyList(),
    val selectedDate: ShiftDate? = null,
    val currentTab: NavTab = NavTab.CALENDAR,
    val ringingPayload: RingingPayload? = null,
    val testingAlarmId: Long? = null
)

private data class TransientUiState(
    val isLoaded: Boolean = false,
    val displayedYear: Int = ShiftDate.today().year,
    val displayedMonth: Int = ShiftDate.today().month,
    val displayedHijriYear: Int = HijriCalendarHelper.toHijri(ShiftDate.today()).year,
    val displayedHijriMonth: Int = HijriCalendarHelper.toHijri(ShiftDate.today()).month,
    val selectedDate: ShiftDate? = null,
    val currentTab: NavTab = NavTab.CALENDAR,
    val ringingPayload: RingingPayload? = null,
    val testingAlarmId: Long? = null
)

class OilShiftViewModel(application: Application) : AndroidViewModel(application) {

    private val database = OilShiftDatabase.getInstance(application)
    private val repository = OilShiftRepository(
        holidayDao = database.holidayDao(),
        dayNoteDao = database.dayNoteDao(),
        workAlarmDao = database.workAlarmDao(),
        prefsRepo = UserPreferencesRepository(application)
    )

    private val transientState = MutableStateFlow(TransientUiState())
    private val triggeredMinuteKeys = mutableSetOf<String>()
    private val triggeredDayNoteIds = mutableSetOf<Long>()

    val uiState: StateFlow<OilShiftUiState> = combine(
        repository.userProfile,
        repository.holidays,
        repository.notes,
        repository.alarms,
        transientState
    ) { profile, holidays, notes, alarms, transient ->
        val today = ShiftDate.today()
        val todayIso = today.toIsoString()

        val activeAlerts = notes.mapNotNull { note ->
            val target = ShiftDate.parseIso(note.dateIso) ?: return@mapNotNull null
            if (note.lastDismissedIso == todayIso) return@mapNotNull null
            val daysUntil = today.daysUntil(target)
            when {
                daysUntil == 0L && note.alertDayOf -> ActiveAppointmentAlert(note, 0, target)
                daysUntil == 2L && note.alert2Days -> ActiveAppointmentAlert(note, 2, target)
                daysUntil == 10L && note.alert10Days -> ActiveAppointmentAlert(note, 10, target)
                else -> null
            }
        }.sortedBy { it.stageDays }

        OilShiftUiState(
            isLoaded = true,
            profile = profile,
            today = today,
            displayedYear = transient.displayedYear,
            displayedMonth = transient.displayedMonth,
            displayedHijriYear = transient.displayedHijriYear,
            displayedHijriMonth = transient.displayedHijriMonth,
            holidays = holidays,
            holidaysByDate = holidays.groupBy { it.dateIso },
            notes = notes,
            notesByDate = notes.groupBy { it.dateIso },
            alarms = alarms,
            activeAlerts = activeAlerts,
            selectedDate = transient.selectedDate,
            currentTab = transient.currentTab,
            ringingPayload = transient.ringingPayload,
            testingAlarmId = transient.testingAlarmId
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = OilShiftUiState(isLoaded = false)
    )

    init {
        OilShiftNotifications.ensureChannels(application)
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        startLiveAlertMonitor()
    }

    private fun startLiveAlertMonitor() {
        viewModelScope.launch {
            while (isActive) {
                delay(4000L)
                val state = uiState.value
                if (!state.isLoaded || !state.profile.isOnboarded) continue

                val app = getApplication<Application>()
                val strings = OilShiftStrings.forLanguage(state.profile.language)
                val today = ShiftDate.today()
                val cal = Calendar.getInstance()
                val nowHour = cal.get(Calendar.HOUR_OF_DAY)
                val nowMin = cal.get(Calendar.MINUTE)
                val dayBit = 1 shl (today.dayOfWeekIso() - 1)
                val todayStatus = ShiftEngine.getShiftStatus(state.profile, today)

                // 1. Check exact-day appointment alerts (rings automatically once per day)
                val dueTodayAlert = state.activeAlerts.firstOrNull {
                    it.stageDays == 0 && it.note.id !in triggeredDayNoteIds
                }
                if (dueTodayAlert != null && state.ringingPayload == null) {
                    triggeredDayNoteIds.add(dueTodayAlert.note.id)
                    val payload = RingingPayload(
                        id = "note_${dueTodayAlert.note.id}",
                        title = dueTodayAlert.note.title,
                        subtitle = "${strings.alertStageToday} • ${dueTodayAlert.targetDate.toDisplayString()}",
                        toneType = 2,
                        noteId = dueTodayAlert.note.id
                    )
                    triggerRinging(payload)
                    OilShiftNotifications.showNotification(
                        context = app,
                        notificationId = (5000 + dueTodayAlert.note.id).toInt(),
                        channelId = OilShiftNotifications.CHANNEL_ALERTS,
                        title = dueTodayAlert.note.title,
                        body = payload.subtitle
                    )
                }

                // 2. Check active work wake-up alarms for the current minute
                for (alarm in state.alarms) {
                    if (!alarm.isEnabled) continue
                    if (alarm.hour != nowHour || alarm.minute != nowMin) continue
                    val mask = if (alarm.repeatDaysMask == 0) 127 else alarm.repeatDaysMask
                    if ((mask and dayBit) == 0) continue
                    if (alarm.workShiftOnly && !todayStatus.isWork) continue

                    val minuteKey = "${today.toIsoString()}_${alarm.id}_${nowHour}_$nowMin"
                    if (minuteKey in triggeredMinuteKeys) continue
                    triggeredMinuteKeys.add(minuteKey)

                    val timeStr = String.format("%02d:%02d", alarm.hour, alarm.minute)
                    val payload = RingingPayload(
                        id = minuteKey,
                        title = alarm.label.ifBlank { strings.alarmsHeaderTitle },
                        subtitle = "$timeStr • ${if (todayStatus.isWork) strings.statusInWork else strings.statusInLeave}",
                        toneType = alarm.toneType
                    )
                    triggerRinging(payload)
                    OilShiftNotifications.showNotification(
                        context = app,
                        notificationId = (10000 + alarm.id).toInt(),
                        channelId = OilShiftNotifications.CHANNEL_ALARMS,
                        title = payload.title,
                        body = payload.subtitle
                    )
                }
            }
        }
    }

    private fun triggerRinging(payload: RingingPayload) {
        transientState.value = transientState.value.copy(ringingPayload = payload)
        AlarmTonePlayer.playTone(
            context = getApplication(),
            toneType = payload.toneType,
            loop = true
        )
    }

    fun dismissRinging() {
        val current = transientState.value.ringingPayload
        AlarmTonePlayer.stop(getApplication())
        transientState.value = transientState.value.copy(ringingPayload = null)
        current?.noteId?.let { noteId ->
            dismissAppointmentAlert(noteId)
        }
    }

    fun snoozeRinging() {
        val current = transientState.value.ringingPayload ?: return
        AlarmTonePlayer.stop(getApplication())
        transientState.value = transientState.value.copy(ringingPayload = null)
        viewModelScope.launch {
            delay(5 * 60 * 1000L)
            triggerRinging(current)
        }
    }

    fun selectTab(tab: NavTab) {
        transientState.value = transientState.value.copy(currentTab = tab)
    }

    fun previousMonth() {
        val cur = transientState.value
        if (uiState.value.profile.calendarType == CalendarType.HIJRI) {
            val (hy, hm) = if (cur.displayedHijriMonth == 1) cur.displayedHijriYear - 1 to 12 else cur.displayedHijriYear to cur.displayedHijriMonth - 1
            val greg = HijriCalendarHelper.toGregorian(HijriDate(hy, hm, 1))
            transientState.value = cur.copy(
                displayedHijriYear = hy,
                displayedHijriMonth = hm,
                displayedYear = greg.year,
                displayedMonth = greg.month
            )
        } else {
            val (y, m) = if (cur.displayedMonth == 1) cur.displayedYear - 1 to 12 else cur.displayedYear to cur.displayedMonth - 1
            val h = HijriCalendarHelper.toHijri(ShiftDate(y, m, 1))
            transientState.value = cur.copy(
                displayedYear = y,
                displayedMonth = m,
                displayedHijriYear = h.year,
                displayedHijriMonth = h.month
            )
        }
    }

    fun nextMonth() {
        val cur = transientState.value
        if (uiState.value.profile.calendarType == CalendarType.HIJRI) {
            val (hy, hm) = if (cur.displayedHijriMonth == 12) cur.displayedHijriYear + 1 to 1 else cur.displayedHijriYear to cur.displayedHijriMonth + 1
            val greg = HijriCalendarHelper.toGregorian(HijriDate(hy, hm, 1))
            transientState.value = cur.copy(
                displayedHijriYear = hy,
                displayedHijriMonth = hm,
                displayedYear = greg.year,
                displayedMonth = greg.month
            )
        } else {
            val (y, m) = if (cur.displayedMonth == 12) cur.displayedYear + 1 to 1 else cur.displayedYear to cur.displayedMonth + 1
            val h = HijriCalendarHelper.toHijri(ShiftDate(y, m, 1))
            transientState.value = cur.copy(
                displayedYear = y,
                displayedMonth = m,
                displayedHijriYear = h.year,
                displayedHijriMonth = h.month
            )
        }
    }

    fun jumpToMonthYear(year: Int, month: Int) {
        if (uiState.value.profile.calendarType == CalendarType.HIJRI) {
            val hy = year.coerceIn(1350, 1550)
            val hm = month.coerceIn(1, 12)
            val greg = HijriCalendarHelper.toGregorian(HijriDate(hy, hm, 1))
            transientState.value = transientState.value.copy(
                displayedHijriYear = hy,
                displayedHijriMonth = hm,
                displayedYear = greg.year,
                displayedMonth = greg.month
            )
        } else {
            val gy = year.coerceIn(1970, 2150)
            val gm = month.coerceIn(1, 12)
            val h = HijriCalendarHelper.toHijri(ShiftDate(gy, gm, 1))
            transientState.value = transientState.value.copy(
                displayedYear = gy,
                displayedMonth = gm,
                displayedHijriYear = h.year,
                displayedHijriMonth = h.month
            )
        }
    }

    fun jumpToDate(date: ShiftDate) {
        val h = HijriCalendarHelper.toHijri(date)
        transientState.value = transientState.value.copy(
            displayedYear = date.year,
            displayedMonth = date.month,
            displayedHijriYear = h.year,
            displayedHijriMonth = h.month
        )
    }

    fun jumpToToday() {
        jumpToDate(ShiftDate.today())
    }

    fun openDayDetail(date: ShiftDate) {
        transientState.value = transientState.value.copy(selectedDate = date)
    }

    fun closeDayDetail() {
        transientState.value = transientState.value.copy(selectedDate = null)
    }

    fun saveProfile(
        firstName: String,
        lastName: String,
        startDate: ShiftDate,
        endDate: ShiftDate,
        workDays: Int,
        leaveDays: Int,
        language: AppLanguage
    ) {
        val safeWorkDays = workDays.coerceIn(1, 180)
        val safeLeaveDays = leaveDays.coerceIn(1, 180)
        val syncedEnd = if (endDate > startDate) endDate else ShiftEngine.calculateEndDate(startDate, safeWorkDays)
        viewModelScope.launch {
            repository.saveProfile(
                firstName = firstName,
                lastName = lastName,
                workStartIso = startDate.toIsoString(),
                workEndIso = syncedEnd.toIsoString(),
                workDays = safeWorkDays,
                leaveDays = safeLeaveDays,
                language = language
            )
            // Reschedule enabled alarms for updated shift pattern
            val updatedProfile = uiState.value.profile.copy(
                workStartDateIso = startDate.toIsoString(),
                workEndDateIso = syncedEnd.toIsoString(),
                workDays = safeWorkDays,
                leaveDays = safeLeaveDays
            )
            uiState.value.alarms.forEach { alarm ->
                AlarmScheduler.scheduleNextWorkAlarm(getApplication(), alarm, updatedProfile)
            }
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { repository.setLanguage(language) }
    }

    fun setDarkTheme(isDark: Boolean) {
        viewModelScope.launch { repository.setDarkTheme(isDark) }
    }

    fun setCalendarType(calendarType: CalendarType) {
        val cur = transientState.value
        if (calendarType == CalendarType.HIJRI) {
            val h = HijriCalendarHelper.toHijri(ShiftDate(cur.displayedYear, cur.displayedMonth, 15))
            transientState.value = cur.copy(displayedHijriYear = h.year, displayedHijriMonth = h.month)
        } else {
            val g = HijriCalendarHelper.toGregorian(HijriDate(cur.displayedHijriYear, cur.displayedHijriMonth, 15))
            transientState.value = cur.copy(displayedYear = g.year, displayedMonth = g.month)
        }
        viewModelScope.launch { repository.setCalendarType(calendarType) }
    }

    fun setCareerServerUrl(url: String) {
        viewModelScope.launch { repository.setCareerServerUrl(url) }
    }

    fun saveNote(note: DayNoteEntity) {
        viewModelScope.launch {
            repository.saveNote(note)
            // If appointment is due today, clear dismissed state so alerts can fire cleanly
            val today = ShiftDate.today()
            val target = ShiftDate.parseIso(note.dateIso)
            if (target != null) {
                val daysUntil = today.daysUntil(target)
                val strings = OilShiftStrings.forLanguage(uiState.value.profile.language)
                if ((daysUntil == 10L && note.alert10Days) ||
                    (daysUntil == 2L && note.alert2Days) ||
                    (daysUntil == 0L && note.alertDayOf)
                ) {
                    AlarmTonePlayer.playTone(getApplication(), toneType = 2, loop = false, durationSeconds = 1.4f)
                    OilShiftNotifications.showNotification(
                        context = getApplication(),
                        notificationId = (6000 + note.id).toInt(),
                        channelId = OilShiftNotifications.CHANNEL_ALERTS,
                        title = note.title,
                        body = strings.formatCountdown(daysUntil)
                    )
                }
            }
        }
    }

    fun deleteNote(note: DayNoteEntity) {
        viewModelScope.launch { repository.deleteNote(note) }
    }

    fun dismissAppointmentAlert(noteId: Long) {
        viewModelScope.launch {
            repository.markNoteDismissed(noteId, ShiftDate.today().toIsoString())
        }
    }

    fun testAppointmentBell(alert: ActiveAppointmentAlert) {
        val strings = OilShiftStrings.forLanguage(uiState.value.profile.language)
        val stageText = when (alert.stageDays) {
            10 -> strings.alertStage10Days
            2 -> strings.alertStage2Days
            else -> strings.alertStageToday
        }
        triggerRinging(
            RingingPayload(
                id = "test_note_${alert.note.id}",
                title = alert.note.title,
                subtitle = "$stageText • ${alert.targetDate.toDisplayString()}",
                toneType = 2,
                noteId = null
            )
        )
    }

    fun saveHoliday(holiday: HolidayEntity) {
        viewModelScope.launch { repository.saveHoliday(holiday) }
    }

    fun deleteHoliday(holiday: HolidayEntity) {
        viewModelScope.launch { repository.deleteHoliday(holiday) }
    }

    fun shiftHolidayByDays(holiday: HolidayEntity, deltaDays: Int) {
        val current = ShiftDate.parseIso(holiday.dateIso) ?: return
        val shifted = current.plusDays(deltaDays)
        saveHoliday(holiday.copy(dateIso = shifted.toIsoString()))
    }

    fun restoreDefaultHolidays() {
        viewModelScope.launch { repository.resetDefaultHolidays() }
    }

    fun saveAlarm(alarm: WorkAlarmEntity) {
        viewModelScope.launch {
            val savedId = repository.saveAlarm(alarm)
            val saved = if (alarm.id == 0L) alarm.copy(id = savedId) else alarm
            AlarmScheduler.scheduleNextWorkAlarm(getApplication(), saved, uiState.value.profile)
        }
    }

    fun toggleAlarm(alarm: WorkAlarmEntity, enabled: Boolean) {
        saveAlarm(alarm.copy(isEnabled = enabled))
    }

    fun deleteAlarm(alarm: WorkAlarmEntity) {
        viewModelScope.launch {
            AlarmScheduler.cancelAlarm(getApplication(), alarm.id)
            repository.deleteAlarm(alarm)
        }
    }

    fun toggleTestAlarmSound(alarmId: Long, toneType: Int) {
        val currentlyTesting = transientState.value.testingAlarmId
        if (currentlyTesting == alarmId) {
            AlarmTonePlayer.stop(getApplication())
            transientState.value = transientState.value.copy(testingAlarmId = null)
        } else {
            transientState.value = transientState.value.copy(testingAlarmId = alarmId)
            AlarmTonePlayer.playTone(
                context = getApplication(),
                toneType = toneType,
                loop = false,
                durationSeconds = 3.2f
            )
            viewModelScope.launch {
                delay(3300L)
                if (transientState.value.testingAlarmId == alarmId) {
                    transientState.value = transientState.value.copy(testingAlarmId = null)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        AlarmTonePlayer.stop(getApplication())
    }
}
