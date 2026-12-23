package com.example.data

import com.example.model.ApplicationRecord
import com.example.model.ApplicationStatus
import com.example.model.CareerProfile
import com.example.model.JobMatch
import com.example.model.ShiftDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder

/**
 * Lightweight REST client for the configurable ATAboukhadra/job_finder backend.
 * Uses built-in HttpURLConnection + org.json to keep APK lean with zero extra dependencies.
 */
object CareerApiClient {

    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 18_000

    fun normalizeAndValidateBaseUrl(rawUrl: String): Result<String> {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Server URL is empty"))
        }
        return runCatching {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase()
            if (scheme != "http" && scheme != "https") {
                throw IllegalArgumentException("URL must start with http:// or https://")
            }
            if (uri.host.isNullOrBlank()) {
                throw IllegalArgumentException("Invalid server host")
            }
            trimmed
        }
    }

    suspend fun startSearch(baseUrl: String, profile: CareerProfile): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val normalized = normalizeAndValidateBaseUrl(baseUrl).getOrThrow()
                val endpoint = "$normalized/api/start-search"
                val payload = JSONObject().apply {
                    put("full_name", profile.fullName)
                    put("email", profile.email)
                    put("specialty", profile.specialty)
                    put("job_title", profile.specialty)
                    put("years_experience", profile.yearsExperience.toIntOrNull() ?: 0)
                    put("skills", JSONArray(profile.selectedSkills.toList()))
                    put("region", profile.targetRegion.apiValue)
                    put("cv_text", profile.cvRawText)
                    put("cv_filename", profile.cvFileName)
                    put("notes", profile.notesAndPreferences)
                }

                val responseText = executeRequest(
                    url = endpoint,
                    method = "POST",
                    jsonBody = payload.toString()
                )
                val obj = JSONObject(responseText)
                val taskId = obj.optString("task_id")
                    .ifBlank { obj.optString("taskId") }
                    .ifBlank { obj.optString("id") }
                    .ifBlank { throw IllegalStateException("Missing task_id in server response") }
                taskId
            }
        }

    suspend fun fetchMatches(baseUrl: String, taskId: String): Result<List<JobMatch>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val normalized = normalizeAndValidateBaseUrl(baseUrl).getOrThrow()
                val encodedTask = URLEncoder.encode(taskId, "UTF-8")
                val responseText = executeRequest(
                    url = "$normalized/api/matches?task_id=$encodedTask",
                    method = "GET"
                )
                parseMatchesJson(responseText)
            }
        }

    suspend fun fetchHistory(baseUrl: String, email: String): Result<List<ApplicationRecord>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val normalized = normalizeAndValidateBaseUrl(baseUrl).getOrThrow()
                val encodedEmail = URLEncoder.encode(email.trim(), "UTF-8")
                val responseText = executeRequest(
                    url = "$normalized/api/history?email=$encodedEmail",
                    method = "GET"
                )
                parseHistoryJson(responseText)
            }
        }

    private fun executeRequest(url: String, method: String, jsonBody: String? = null): String {
        val connection = (URI(url).toURL().openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            if (jsonBody != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
        }

        try {
            if (jsonBody != null) {
                OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(jsonBody)
                    writer.flush()
                }
            }

            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.let { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { it.readText() }
            }.orEmpty()

            if (status !in 200..299) {
                val preview = body.take(180).ifBlank { "HTTP $status" }
                throw IllegalStateException("Server error ($status): $preview")
            }
            return body
        } finally {
            connection.disconnect()
        }
    }

    internal fun parseMatchesJson(raw: String): List<JobMatch> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()

        val array: JSONArray = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val root = JSONObject(trimmed)
            root.optJSONArray("matches")
                ?: root.optJSONArray("results")
                ?: root.optJSONArray("jobs")
                ?: root.optJSONArray("data")
                ?: JSONArray()
        }

        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val bulletsArray = obj.optJSONArray("tailored_bullets")
                    ?: obj.optJSONArray("bullets")
                    ?: obj.optJSONArray("cv_bullets")
                val bullets = buildList {
                    if (bulletsArray != null) {
                        for (j in 0 until bulletsArray.length()) {
                            val b = bulletsArray.optString(j).trim()
                            if (b.isNotEmpty()) add(b)
                        }
                    }
                }
                val tagsArray = obj.optJSONArray("tags") ?: obj.optJSONArray("skills")
                val tags = buildList {
                    if (tagsArray != null) {
                        for (j in 0 until tagsArray.length()) {
                            val t = tagsArray.optString(j).trim()
                            if (t.isNotEmpty()) add(t)
                        }
                    }
                }
                val score = obj.optInt("match_score", obj.optInt("score", 88)).coerceIn(0, 100)
                add(
                    JobMatch(
                        id = obj.optString("id").ifBlank { "job_$i" },
                        title = obj.optString("title")
                            .ifBlank { obj.optString("role", "Drilling Specialist") },
                        company = obj.optString("company", "Oil & Gas Operator"),
                        location = obj.optString("location", "MENA / International"),
                        rotation = obj.optString("rotation", "28/28"),
                        source = obj.optString("source", "Job Finder"),
                        matchScore = score,
                        salaryRange = obj.optString("salary", obj.optString("salary_range", "Competitive")),
                        tags = tags,
                        summary = obj.optString("summary", obj.optString("description", "")),
                        tailoredBullets = bullets,
                        coverLetter = obj.optString("cover_letter", obj.optString("coverLetter", "")),
                        applyUrl = obj.optString("apply_url", obj.optString("url", ""))
                    )
                )
            }
        }
    }

    internal fun parseHistoryJson(raw: String): List<ApplicationRecord> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()

        val array: JSONArray = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val root = JSONObject(trimmed)
            root.optJSONArray("history")
                ?: root.optJSONArray("applications")
                ?: root.optJSONArray("data")
                ?: JSONArray()
        }

        val todayIso = ShiftDate.today().toIsoString()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                add(
                    ApplicationRecord(
                        id = obj.optString("id").ifBlank { "app_$i" },
                        jobId = obj.optString("job_id", obj.optString("jobId", "")),
                        roleTitle = obj.optString("role_title")
                            .ifBlank { obj.optString("title", "Drilling Role") },
                        company = obj.optString("company", "Oil & Gas Operator"),
                        location = obj.optString("location", ""),
                        sentDate = obj.optString("sent_date")
                            .ifBlank { obj.optString("date", todayIso) },
                        status = ApplicationStatus.fromRaw(obj.optString("status")),
                        replyPreview = obj.optString("reply_preview")
                            .ifBlank { obj.optString("reply", "") },
                        aiSuggestion = obj.optString("ai_suggestion")
                            .ifBlank { obj.optString("suggestion", "") }
                    )
                )
            }
        }
    }
}
