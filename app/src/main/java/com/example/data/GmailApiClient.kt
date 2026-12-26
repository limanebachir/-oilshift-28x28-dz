package com.example.data

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URI
import java.util.UUID

class GmailUnauthorizedException(message: String) : Exception(message)

/**
 * Pure-Android HTTP client for Gmail API:
 *  - Builds RFC 2822 MIME multipart/mixed messages with Base64-encoded plain text body + PDF CV attachment
 *  - Sends directly via POST https://gmail.googleapis.com/gmail/v1/users/me/messages/send
 *  - Reads authorized user's email address via GET https://gmail.googleapis.com/gmail/v1/users/me/profile
 */
object GmailApiClient {

    const val GMAIL_SEND_URL = "https://gmail.googleapis.com/gmail/v1/users/me/messages/send"
    const val GMAIL_PROFILE_URL = "https://gmail.googleapis.com/gmail/v1/users/me/profile"

    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 25_000

    suspend fun fetchUserEmail(accessToken: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URI(GMAIL_PROFILE_URL).toURL().openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Accept", "application/json")
            }
            try {
                val status = conn.responseCode
                val body = readResponseBody(conn, status)
                if (status == HttpURLConnection.HTTP_UNAUTHORIZED) {
                    throw GmailUnauthorizedException("Gmail session expired (HTTP 401)")
                }
                if (status !in 200..299) {
                    throw IllegalStateException("Gmail profile error ($status): ${body.take(180)}")
                }
                JSONObject(body).optString("emailAddress", "").trim()
            } finally {
                conn.disconnect()
            }
        }
    }

    suspend fun sendApplicationEmail(
        accessToken: String,
        to: String,
        from: String,
        subject: String,
        bodyText: String,
        attachmentFileName: String,
        attachmentBytes: ByteArray
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanTo = sanitizeHeaderValue(to)
            require(cleanTo.isNotBlank()) { "Recipient email is required" }

            val mimeMessage = buildMimeMultipartMessage(
                to = cleanTo,
                from = from,
                subject = subject,
                bodyText = bodyText,
                attachmentFileName = attachmentFileName,
                attachmentBytes = attachmentBytes,
                base64Encoder = { bytes ->
                    Base64.encodeToString(bytes, Base64.NO_WRAP)
                }
            )
            val rawBase64Url = Base64.encodeToString(
                mimeMessage.toByteArray(Charsets.UTF_8),
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )
            val payload = JSONObject().apply {
                put("raw", rawBase64Url)
            }.toString()

            val conn = (URI(GMAIL_SEND_URL).toURL().openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }
            try {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(payload)
                    writer.flush()
                }
                val status = conn.responseCode
                val responseBody = readResponseBody(conn, status)
                if (status == HttpURLConnection.HTTP_UNAUTHORIZED) {
                    throw GmailUnauthorizedException("Gmail authorization expired (HTTP 401)")
                }
                if (status !in 200..299) {
                    val detail = runCatching {
                        JSONObject(responseBody).optJSONObject("error")?.optString("message")
                    }.getOrNull().takeUnless { it.isNullOrBlank() } ?: responseBody.take(200)
                    throw IllegalStateException("Gmail send failed ($status): $detail")
                }
                JSONObject(responseBody).optString("id", "sent")
            } finally {
                conn.disconnect()
            }
        }
    }

    /**
     * Pure-Kotlin RFC 2822 / RFC 2045 multipart/mixed MIME builder (testable on pure JVM).
     */
    internal fun buildMimeMultipartMessage(
        to: String,
        from: String = "",
        subject: String,
        bodyText: String,
        attachmentFileName: String,
        attachmentBytes: ByteArray,
        boundary: String = "OilShift_${UUID.randomUUID().toString().replace("-", "")}",
        base64Encoder: (ByteArray) -> String
    ): String {
        val safeTo = sanitizeHeaderValue(to)
        val safeFrom = sanitizeHeaderValue(from)
        val safeSubject = sanitizeHeaderValue(subject)
        val safeFileName = sanitizeFilename(attachmentFileName)
        val encodedSubject = "=?UTF-8?B?${base64Encoder(safeSubject.toByteArray(Charsets.UTF_8))}?="

        val bodyBase64 = wrapMimeBase64(base64Encoder(bodyText.toByteArray(Charsets.UTF_8)))
        val pdfBase64 = wrapMimeBase64(base64Encoder(attachmentBytes))

        return buildString {
            append("To: ").append(safeTo).append("\r\n")
            if (safeFrom.isNotBlank()) {
                append("From: ").append(safeFrom).append("\r\n")
            }
            append("Subject: ").append(encodedSubject).append("\r\n")
            append("MIME-Version: 1.0\r\n")
            append("Content-Type: multipart/mixed; boundary=\"").append(boundary).append("\"\r\n")
            append("\r\n")

            // Part 1: Plain-text cover letter
            append("--").append(boundary).append("\r\n")
            append("Content-Type: text/plain; charset=\"UTF-8\"\r\n")
            append("Content-Transfer-Encoding: base64\r\n")
            append("\r\n")
            append(bodyBase64).append("\r\n")

            // Part 2: PDF CV attachment
            append("--").append(boundary).append("\r\n")
            append("Content-Type: application/pdf; name=\"").append(safeFileName).append("\"\r\n")
            append("Content-Transfer-Encoding: base64\r\n")
            append("Content-Disposition: attachment; filename=\"").append(safeFileName).append("\"\r\n")
            append("\r\n")
            append(pdfBase64).append("\r\n")

            append("--").append(boundary).append("--\r\n")
        }
    }

    internal fun sanitizeHeaderValue(raw: String): String {
        return raw.replace("\r", " ").replace("\n", " ").trim()
    }

    internal fun sanitizeFilename(raw: String): String {
        val cleaned = raw
            .replace("\r", "")
            .replace("\n", "")
            .replace("\"", "")
            .replace("\\", "_")
            .replace("/", "_")
            .trim()
        val base = cleaned.ifBlank { "CV_Resume.pdf" }
        return if (base.endsWith(".pdf", ignoreCase = true)) base else "$base.pdf"
    }

    private fun wrapMimeBase64(singleLine: String, lineLength: Int = 76): String {
        if (singleLine.isEmpty()) return ""
        return buildString {
            var index = 0
            while (index < singleLine.length) {
                val end = (index + lineLength).coerceAtMost(singleLine.length)
                append(singleLine, index, end)
                if (end < singleLine.length) append("\r\n")
                index = end
            }
        }
    }

    private fun readResponseBody(conn: HttpURLConnection, status: Int): String {
        val stream = if (status in 200..299) conn.inputStream else conn.errorStream
        return stream?.let { input ->
            BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { it.readText() }
        }.orEmpty()
    }
}
