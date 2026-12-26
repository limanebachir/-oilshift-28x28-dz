package com.example.data

import android.content.Context
import com.example.model.ApplicationRecord
import com.example.model.ApplicationStatus
import com.example.model.CareerProfile
import com.example.model.JobMatch
import com.example.model.TargetRegion
import org.json.JSONArray
import org.json.JSONObject

data class SavedCareerProfile(
    val profile: CareerProfile,
    val isCompleted: Boolean
)

/**
 * Durable local storage for the RigCareer AI profile so workers enter their details once.
 * Uses SharedPreferences for instant synchronous hydration with zero Welcome-screen flicker.
 */
class CareerProfileStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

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

    fun loadAppliedJobIds(): Set<String> {
        val raw = prefs.getString(KEY_APPLIED_JOB_IDS, null).orEmpty()
        return decodeAppliedJobIdsJson(raw)
    }

    fun saveAppliedJobIds(ids: Set<String>) {
        prefs.edit()
            .putString(KEY_APPLIED_JOB_IDS, encodeAppliedJobIdsJson(ids))
            .apply()
    }

    fun loadApplications(): List<ApplicationRecord> {
        val raw = prefs.getString(KEY_APPLICATIONS, null).orEmpty()
        return decodeApplicationsJson(raw)
    }

    fun saveApplications(records: List<ApplicationRecord>) {
        prefs.edit()
            .putString(KEY_APPLICATIONS, encodeApplicationsJson(records))
            .apply()
    }

    fun saveCachedJobs(jobs: List<JobMatch>, updatedAt: String) {
        prefs.edit()
            .putString(KEY_CACHED_JOBS_FEED, encodeLiveJobsFeedJson(jobs, updatedAt))
            .apply()
    }

    fun loadCachedJobs(): LiveJobsFeed? {
        val raw = prefs.getString(KEY_CACHED_JOBS_FEED, null).orEmpty()
        if (raw.isBlank()) return null
        return runCatching { CareerApiClient.parseLiveJobsFeedJson(raw) }.getOrNull()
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
        private const val KEY_APPLIED_JOB_IDS = "oilshift_ai_applied_job_ids_v1"
        private const val KEY_APPLICATIONS = "oilshift_ai_applications_v1"
        private const val KEY_CACHED_JOBS_FEED = "oilshift_ai_cached_jobs_feed_v1"

        internal fun encodeProfileJson(profile: CareerProfile): String {
            return JSONObject().apply {
                put("full_name", profile.fullName)
                put("email", profile.email)
                put("linkedin_url", profile.linkedInUrl)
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
                    linkedInUrl = obj.optString("linkedin_url", "")
                        .ifBlank { obj.optString("linkedInUrl", "") }
                        .trim(),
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

        internal fun encodeAppliedJobIdsJson(ids: Set<String>): String {
            return JSONArray(ids.filter { it.isNotBlank() }.toList()).toString()
        }

        internal fun decodeAppliedJobIdsJson(raw: String): Set<String> {
            if (raw.isBlank()) return emptySet()
            return runCatching {
                val arr = JSONArray(raw)
                buildSet {
                    for (i in 0 until arr.length()) {
                        val id = arr.optString(i).trim()
                        if (id.isNotEmpty()) add(id)
                    }
                }
            }.getOrDefault(emptySet())
        }

        internal fun encodeApplicationsJson(records: List<ApplicationRecord>): String {
            val arr = JSONArray()
            records.forEach { rec ->
                arr.put(
                    JSONObject().apply {
                        put("id", rec.id)
                        put("job_id", rec.jobId)
                        put("role_title", rec.roleTitle)
                        put("company", rec.company)
                        put("location", rec.location)
                        put("sent_date", rec.sentDate)
                        put("status", rec.status.apiValue)
                        put("reply_preview", rec.replyPreview)
                        put("ai_suggestion", rec.aiSuggestion)
                        put("apply_email", rec.applyEmail)
                        put("message_id", rec.messageId)
                        put("thread_id", rec.threadId)
                        put("has_unread_reply", rec.hasUnreadReply)
                    }
                )
            }
            return arr.toString()
        }

        internal fun decodeApplicationsJson(raw: String): List<ApplicationRecord> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(
                            ApplicationRecord(
                                id = obj.optString("id").ifBlank { "app_$i" },
                                jobId = obj.optString("job_id", ""),
                                roleTitle = obj.optString("role_title", ""),
                                company = obj.optString("company", ""),
                                location = obj.optString("location", ""),
                                sentDate = obj.optString("sent_date", ""),
                                status = ApplicationStatus.fromRaw(obj.optString("status")),
                                replyPreview = obj.optString("reply_preview", ""),
                                aiSuggestion = obj.optString("ai_suggestion", ""),
                                applyEmail = obj.optString("apply_email", "").trim(),
                                messageId = obj.optString("message_id", "").trim(),
                                threadId = obj.optString("thread_id", "").trim(),
                                hasUnreadReply = obj.optBoolean("has_unread_reply", false)
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }

        internal fun encodeLiveJobsFeedJson(jobs: List<JobMatch>, updatedAt: String): String {
            val jobsArray = JSONArray()
            jobs.forEach { job ->
                jobsArray.put(
                    JSONObject().apply {
                        put("id", job.id)
                        put("title", job.title)
                        put("company", job.company)
                        put("location", job.location)
                        put("rotation", job.rotation)
                        put("source", job.source)
                        put("match_score", job.matchScore)
                        put("salary_range", job.salaryRange)
                        put("tags", JSONArray(job.tags))
                        put("summary", job.summary)
                        put("tailored_bullets", JSONArray(job.tailoredBullets))
                        put("cover_letter", job.coverLetter)
                        put("apply_url", job.applyUrl)
                        put("published_at", job.publishedAt)
                        put("region", job.region)
                        put("recruiter_email", job.recruiterEmail)
                        put("apply_email", job.applyEmail)
                        put("apply_channel", job.applyChannel)
                    }
                )
            }
            return JSONObject().apply {
                put("updated_at", updatedAt)
                put("jobs", jobsArray)
            }.toString()
        }
    }
}
