package com.example.data

import android.content.Context
import com.example.model.ApplicationRecord
import com.example.model.ApplicationStatus
import com.example.model.CareerProfile
import com.example.model.JobMatch
import com.example.model.ShiftDate
import com.example.model.TargetRegion
import org.json.JSONArray
import org.json.JSONObject

data class SavedCareerProfile(
    val profile: CareerProfile,
    val isCompleted: Boolean
)

data class CachedJobsFeed(
    val jobs: List<JobMatch>,
    val updatedAt: String
)

/**
 * Durable local storage for the RigCareer AI profile, Tracker applications,
 * and background-synced cached jobs.
 */
class CareerProfileStore(context: Context) {

    val appContext: Context = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): SavedCareerProfile {
        val completed = prefs.getBoolean(KEY_COMPLETED, false)
        val rawJson = prefs.getString(KEY_PROFILE, null)
        val profile = if (!rawJson.isNullOrBlank()) {
            decodeProfileJson(rawJson) ?: CareerProfile()
        } else {
            CareerProfile()
        }
        return SavedCareerProfile(profile = profile, isCompleted = completed)
    }

    fun saveDraft(profile: CareerProfile) {
        prefs.edit()
            .putString(KEY_PROFILE, encodeProfileJson(profile))
            .apply()
    }

    fun markCompleted(profile: CareerProfile) {
        prefs.edit()
            .putString(KEY_PROFILE, encodeProfileJson(profile))
            .putBoolean(KEY_COMPLETED, true)
            .apply()
    }

    fun loadApplications(): List<ApplicationRecord> {
        val rawJson = prefs.getString(KEY_APPLICATIONS, null) ?: return emptyList()
        return decodeApplicationsJson(rawJson)
    }

    fun saveApplications(applications: List<ApplicationRecord>) {
        prefs
