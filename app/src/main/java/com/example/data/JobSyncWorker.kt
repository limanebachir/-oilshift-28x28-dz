package com.example.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.model.ApplicationStatus
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

/**
 * Background worker that periodically:
 * 1) Fetches fresh Oil & Gas jobs from GitHub and caches them locally.
 * 2) Checks Gmail API for new recruiter replies on tracked applications (when signed in)
 *    and triggers a local notification.
 */
class JobSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val store = CareerProfileStore(applicationContext)
        var jobsSuccess = false

        runCatching {
            val result = CareerApiClient.fetchGitHubJobs()
            if (result.isSuccess) {
                val feed = result.getOrThrow()
                store.saveCachedJobs(feed.jobs, feed.updatedAt)
                jobsSuccess = true
            }
        }

        // Check Gmail replies if an OAuth access token is saved
        runCatching {
            checkGmailReplies(store)
        }

        return if (jobsSuccess) Result.success() else Result.retry()
    }

    private fun checkGmailReplies(store: CareerProfileStore) {
        val prefs = applicationContext.getSharedPreferences(GMAIL_PREFS, Context.MODE_PRIVATE)
        val accessToken = prefs.getString(KEY_GMAIL_ACCESS_TOKEN, null)?.trim().orEmpty()
        if (accessToken.isBlank()) return

        val applications = store.loadApplications()
        if (applications.isEmpty()) return

        var changed = false
        val updatedApps = applications.map { record ->
            if (record.threadId.isBlank() || record.hasUnreadReply) {
                return@map record
            }
            val replySnippet = fetchLatestThreadReplySnippet(record.threadId, record.messageId, accessToken)
            if (!replySnippet.isNullOrBlank()) {
                changed = true
                showReplyNotification(
                    notificationId = record.id.hashCode(),
                    company = record.company.ifBlank { "Recruiter" },
                    roleTitle = record.roleTitle,
                    snippet = replySnippet
                )
                record.copy(
                    status = if (record.status == ApplicationStatus.SENT) ApplicationStatus.IN_REVIEW else record.status,
                    replyPreview = replySnippet,
                    hasUnreadReply = true
                )
            } else {
                record
            }
        }

        if (changed) {
            store.saveApplications(updatedApps)
        }
    }

    private fun fetchLatestThreadReplySnippet(
        threadId: String,
        originalMessageId: String,
        accessToken: String
    ): String? {
        val url = URL("https://gmail.googleapis.com/gmail/v1/users/me/threads/$threadId?format=minimal")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            val json = JSONObject(body)
            val messages = json.optJSONArray("messages") ?: return null
            if (messages.length() <= 1) return null

            val latest = messages.optJSONObject(messages.length() - 1) ?: return null
            val latestId = latest.optString("id", "")
            if (latestId.isBlank() || latestId == originalMessageId) return null

            latest.optString("snippet", "").trim().takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    private fun showReplyNotification(
        notificationId: Int,
        company: String,
        roleTitle: String,
        snippet: String
    ) {
        ensureNotificationChannel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val notification = NotificationCompat.Builder(applicationContext, REPLY_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_email)
            .setContentTitle("رد جديد من $company")
            .setContentText(snippet)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$roleTitle\n$snippet"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(notificationId, notification)
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(REPLY_CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    REPLY_CHANNEL_ID,
                    "ردود التوظيف (Gmail)",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "إشعارات عند وصول رد جديد من شركات التوظيف على طلباتك."
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "oilshift_job_sync_periodic"
        const val REPLY_CHANNEL_ID = "oilshift_job_replies"
        const val GMAIL_PREFS = "oilshift_gmail_prefs"
        const val KEY_GMAIL_ACCESS_TOKEN = "gmail_access_token"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<JobSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
