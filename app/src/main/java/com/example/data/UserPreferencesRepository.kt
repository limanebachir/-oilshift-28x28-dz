package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.CalendarType
import com.example.model.ShiftDate
import com.example.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.oilShiftDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "oilshift_preferences"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val IS_ONBOARDED = booleanPreferencesKey("is_onboarded")
        val FIRST_NAME = stringPreferencesKey("first_name")
        val LAST_NAME = stringPreferencesKey("last_name")
        val WORK_START_ISO = stringPreferencesKey("work_start_iso")
        val WORK_END_ISO = stringPreferencesKey("work_end_iso")
        val WORK_DAYS = intPreferencesKey("work_days")
        val LEAVE_DAYS = intPreferencesKey("leave_days")
        val LANGUAGE = stringPreferencesKey("language")
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val CALENDAR_TYPE = stringPreferencesKey("calendar_type")
        val CAREER_SERVER_URL = stringPreferencesKey("career_server_url")
    }

    private val sharedPrefs by lazy {
        context.getSharedPreferences("oilshift_prefs", Context.MODE_PRIVATE)
    }

    val userProfileFlow: Flow<UserProfile> = context.oilShiftDataStore.data.map { prefs ->
        val defaultStart = ShiftDate.today()
        val defaultEnd = defaultStart.plusDays(28)
        val calCode = prefs[Keys.CALENDAR_TYPE]
            ?: sharedPrefs.getString("calendar_type", CalendarType.GREGORIAN.code)
        val careerUrl = prefs[Keys.CAREER_SERVER_URL]
            ?: sharedPrefs.getString("career_server_url", "")
            ?: ""
        UserProfile(
            isOnboarded = prefs[Keys.IS_ONBOARDED] ?: false,
            firstName = prefs[Keys.FIRST_NAME] ?: "",
            lastName = prefs[Keys.LAST_NAME] ?: "",
            workStartDateIso = prefs[Keys.WORK_START_ISO] ?: defaultStart.toIsoString(),
            workEndDateIso = prefs[Keys.WORK_END_ISO] ?: defaultEnd.toIsoString(),
            workDays = prefs[Keys.WORK_DAYS] ?: 28,
            leaveDays = prefs[Keys.LEAVE_DAYS] ?: 28,
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            isDarkTheme = prefs[Keys.IS_DARK_THEME] ?: true,
            calendarType = CalendarType.fromCode(calCode),
            careerServerUrl = careerUrl
        )
    }

    suspend fun saveProfile(
        firstName: String,
        lastName: String,
        workStartIso: String,
        workEndIso: String,
        workDays: Int,
        leaveDays: Int,
        language: AppLanguage,
        markOnboarded: Boolean = true
    ) {
        context.oilShiftDataStore.edit { prefs ->
            prefs[Keys.IS_ONBOARDED] = markOnboarded
            prefs[Keys.FIRST_NAME] = firstName.trim()
            prefs[Keys.LAST_NAME] = lastName.trim()
            prefs[Keys.WORK_START_ISO] = workStartIso
            prefs[Keys.WORK_END_ISO] = workEndIso
            prefs[Keys.WORK_DAYS] = workDays.coerceIn(1, 180)
            prefs[Keys.LEAVE_DAYS] = leaveDays.coerceIn(1, 180)
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.oilShiftDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.oilShiftDataStore.edit { prefs ->
            prefs[Keys.IS_DARK_THEME] = isDark
        }
    }

    suspend fun setCalendarType(calendarType: CalendarType) {
        sharedPrefs.edit().putString("calendar_type", calendarType.code).apply()
        context.oilShiftDataStore.edit { prefs ->
            prefs[Keys.CALENDAR_TYPE] = calendarType.code
        }
    }

    suspend fun setCareerServerUrl(url: String) {
        val cleaned = url.trim()
        sharedPrefs.edit().putString("career_server_url", cleaned).apply()
        context.oilShiftDataStore.edit { prefs ->
            prefs[Keys.CAREER_SERVER_URL] = cleaned
        }
    }
}
