package com.example

import com.example.data.GmailApiClient
import com.example.data.GmailAuthManager
import com.example.data.GmailAuthStatus
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class GmailMimeAndAuthTest {

    @Test
    fun oauthScopesAndSendEndpointMatchGmailApiSpec() {
        assertEquals(
            "https://www.googleapis.com/auth/gmail.readonly",
            GmailAuthManager.GMAIL_READONLY_SCOPE
        )
        assertEquals(
            "https://www.googleapis.com/auth/gmail.send",
            GmailAuthManager.GMAIL_SEND_SCOPE
        )
        assertTrue(GmailAuthManager.REQUIRED_GMAIL_SCOPES.contains(GmailAuthManager.GMAIL_READONLY_SCOPE))
        assertTrue(GmailAuthManager.REQUIRED_GMAIL_SCOPES.contains(GmailAuthManager.GMAIL_SEND_SCOPE))
        assertEquals(
            "https://gmail.googleapis.com/gmail/v1/users/me/messages/send",
            GmailApiClient.GMAIL_SEND_URL
        )
    }

    @Test
    fun authStatusFlagsReflectGrantedScopes() {
        val readOnly = GmailAuthStatus(
            isAuthorized = true,
            accountEmail = "user@gmail.com",
            grantedScopes = setOf(GmailAuthManager.GMAIL_READONLY_SCOPE)
        )
        assertTrue(readOnly.hasReadScope)
        assertFalse(readOnly.hasSendScope)

        val full = readOnly.copy(
            grantedScopes = setOf(
                GmailAuthManager.GMAIL_READONLY_SCOPE,
                GmailAuthManager.GMAIL_SEND_SCOPE
            )
        )
        assertTrue(full.hasReadScope)
        assertTrue(full.hasSendScope)
    }

    @Test
    fun buildMimeMultipartMessageEncodesHeadersBodyAndPdfAttachment() {
        val sampleBody = "Dear Hiring Team,\r\nPlease find my CV attached for the Offshore Engineer role."
        val samplePdfBytes = "%PDF-1.4\n%fake-pdf-payload-for-mime-test-1234567890".toByteArray(Charsets.UTF_8)
        val subject = "Application – Chief Electrician (28/28)"
        val boundary = "TestBoundary123"

        val mime = GmailApiClient.buildMimeMultipartMessage(
            to = "hr@company.com",
            from = "candidate@gmail.com",
            subject = subject,
            bodyText = sampleBody,
            attachmentFileName = "My_CV",
            attachmentBytes = samplePdfBytes,
            boundary = boundary,
            base64Encoder = { bytes -> Base64.getEncoder().encodeToString(bytes) }
        )

        val expectedEncodedSubject = "=?UTF-8?B?${Base64.getEncoder().encodeToString(subject.toByteArray(Charsets.UTF_8))}?="

        assertTrue(mime.contains("To: hr@company.com\r\n"))
        assertTrue(mime.contains("From: candidate@gmail.com\r\n"))
        assertTrue(mime.contains("Subject: $expectedEncodedSubject\r\n"))
        assertTrue(mime.contains("MIME-Version: 1.0\r\n"))
        assertTrue(mime.contains("Content-Type: multipart/mixed; boundary=\"$boundary\"\r\n"))
        assertTrue(mime.contains("Content-Type: text/plain; charset=\"UTF-8\"\r\n"))
        assertTrue(mime.contains("Content-Type: application/pdf; name=\"My_CV.pdf\"\r\n"))
        assertTrue(mime.contains("Content-Disposition: attachment; filename=\"My_CV.pdf\"\r\n"))
        assertTrue(mime.endsWith("--$boundary--\r\n"))

        val parts = mime.split("--$boundary")
        assertTrue("Expected header + 2 parts + closing marker", parts.size >= 4)

        val bodyBase64Lines = parts[1]
            .substringAfter("\r\n\r\n")
            .replace("\r\n", "")
        val decodedBody = String(Base64.getDecoder().decode(bodyBase64Lines), Charsets.UTF_8)
        assertEquals(sampleBody, decodedBody)

        val pdfBase64Lines = parts[2]
            .substringAfter("\r\n\r\n")
            .replace("\r\n", "")
        val decodedPdf = Base64.getDecoder().decode(pdfBase64Lines)
        assertArrayEquals(samplePdfBytes, decodedPdf)
    }

    @Test
    fun sanitizeHeaderValueStripsCrLf() {
        val injected = "hr@company.com\r\nBcc: evil@attacker.com\n"
        val cleaned = GmailApiClient.sanitizeHeaderValue(injected)
        assertFalse(cleaned.contains("\r"))
        assertFalse(cleaned.contains("\n"))
        assertEquals("hr@company.com  Bcc: evil@attacker.com", cleaned)
    }

    @Test
    fun sanitizeFilenameEnforcesPdfExtensionAndStripsUnsafeChars() {
        assertEquals("dir_name_cv.pdf", GmailApiClient.sanitizeFilename("dir/name\\cv\""))
        assertEquals("CV_Resume.pdf", GmailApiClient.sanitizeFilename("   "))
        assertEquals("Already.PDF", GmailApiClient.sanitizeFilename("Already.PDF"))
    }
}
