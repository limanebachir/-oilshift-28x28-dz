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
        prefs.edit()
            .putString(KEY_APPLICATIONS, encodeApplicationsJson(applications))
            .apply()
    }

    fun saveCachedJobs(jobs: List<JobMatch>, updatedAt: String) {
        prefs.edit()
            .putString(KEY_CACHED_JOBS, encodeJobsJson(jobs))
            .putString(KEY_CACHED_JOBS_UPDATED_AT, updatedAt)
            .apply()
    }

    fun loadCachedJobs(): CachedJobsFeed {
        val rawJson = prefs.getString(KEY_CACHED_JOBS, null)
        val updatedAt = prefs.getString(KEY_CACHED_JOBS_UPDATED_AT, "") ?: ""
        val jobs = if (!rawJson.isNullOrBlank()) decodeJobsJson(rawJson) else emptyList()
        return CachedJobsFeed(jobs = jobs, updatedAt = updatedAt)
    }

    fun clear() {
        prefs.edit()
            .remove(KEY_PROFILE)
            .remove(KEY_COMPLETED)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "oilshift_career_prefs"
        private const val KEY_PROFILE = "oilshift_ai_profile_v1"
        private const val KEY_COMPLETED = "oilshift_ai_profile_completed_v1"
        private const val KEY_APPLICATIONS = "oilshift_ai_applications_v1"
        private const val KEY_CACHED_JOBS = "oilshift_ai_cached_jobs_v1"
        private const val KEY_CACHED_JOBS_UPDATED_AT = "oilshift_ai_cached_jobs_updated_at_v1"

        internal fun encodeProfileJson(profile: CareerProfile): String {
            return JSONObject().apply {
                put("full_name", profile.fullName)
                put("email", profile.email)
                put("specialty", profile.specialty)
                put("years_experience", profile.yearsExperience)
                put("selected_skills", JSONArray(profile.selectedSkills.toList()))
                put("target_region", profile.targetRegion.name)
                put("cv_filename", profile.cvFileName)
                put("cv_raw_text", profile.cvRawText)
                put("notes", profile.notesAndPreferences)
            }.toString()
        }

        internal fun decodeProfileJson(raw: String): CareerProfile? {
            return runCatching {
                val obj = JSONObject(raw)
                val skillsArray = obj.optJSONArray("selected_skills")
                val skills = buildSet {
                    if (skillsArray != null) {
                        for (i in 0 until skillsArray.length()) {
                            val item = skillsArray.optString(i).trim()
                            if (item.isNotEmpty()) add(item)
                        }
                    }
                }
                val regionName = obj.optString("target_region", TargetRegion.ALL.name)
                val region = TargetRegion.entries.firstOrNull {
                    it.name.equals(regionName, ignoreCase = true) ||
                        it.apiValue.equals(regionName, ignoreCase = true)
                } ?: TargetRegion.ALL

                CareerProfile(
                    fullName = obj.optString("full_name", ""),
                    email = obj.optString("email", ""),
                    specialty = obj.optString("specialty", ""),
                    yearsExperience = obj.optString("years_experience", ""),
                    selectedSkills = skills.ifEmpty { CareerProfile().selectedSkills },
                    targetRegion = region,
                    cvFileName = obj.optString("cv_filename", ""),
                    cvRawText = obj.optString("cv_raw_text", ""),
                    notesAndPreferences = obj.optString("notes", "")
                )
            }.getOrNull()
        }

        internal fun encodeApplicationsJson(applications: List<ApplicationRecord>): String {
            val array = JSONArray()
            applications.forEach { app ->
                array.put(
                    JSONObject().apply {
                        put("id", app.id)
                        put("job_id", app.jobId)
                        put("role_title", app.roleTitle)
                        put("company", app.company)
                        put("location", app.location)
                        put("sent_date", app.sentDate)
                        put("status", app.status.name)
                        put("reply_preview", app.replyPreview)
                        put("ai_suggestion", app.aiSuggestion)
                    }
                )
            }
            return array.toString()
        }

        internal fun decodeApplicationsJson(raw: String): List<ApplicationRecord> {
            return runCatching {
                val array = JSONArray(raw)
                val todayIso = ShiftDate.today().toIsoString()
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        add(
                            ApplicationRecord(
                                id = obj.optString("id
