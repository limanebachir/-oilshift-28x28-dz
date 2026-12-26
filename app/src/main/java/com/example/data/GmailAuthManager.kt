package com.example.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class GmailAuthStatus(
    val isAuthorized: Boolean = false,
    val accountEmail: String = "",
    val grantedScopes: Set<String> = emptySet()
) {
    val hasReadScope: Boolean get() = GmailAuthManager.GMAIL_READONLY_SCOPE in grantedScopes
    val hasSendScope: Boolean get() = GmailAuthManager.GMAIL_SEND_SCOPE in grantedScopes
}

sealed class GmailAuthOutcome {
    data class Authorized(
        val accessToken: String,
        val grantedScopes: List<String>
    ) : GmailAuthOutcome()

    data class NeedsResolution(
        val pendingIntent: PendingIntent
    ) : GmailAuthOutcome()

    data class Failed(
        val message: String
    ) : GmailAuthOutcome()
}

/**
 * Manages Google OAuth 2.0 authorization for Gmail using Google Identity Services AuthorizationClient.
 * Requests both gmail.readonly and gmail.send scopes.
 * Short-lived access tokens are kept strictly in memory and never persisted to disk.
 */
class GmailAuthManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadStatus(): GmailAuthStatus {
        val authorized = prefs.getBoolean(KEY_AUTHORIZED, false)
        val email = prefs.getString(KEY_EMAIL, "").orEmpty()
        val rawScopes = prefs.getStringSet(KEY_SCOPES, emptySet()).orEmpty().toSet()
        return GmailAuthStatus(
            isAuthorized = authorized,
            accountEmail = email,
            grantedScopes = rawScopes
        )
    }

    fun getCachedAccessToken(): String? = cachedAccessToken

    fun saveAuthorization(grantedScopes: List<String>, accessToken: String, accountEmail: String? = null) {
        cachedAccessToken = accessToken.takeIf { it.isNotBlank() }
        val normalizedScopes = grantedScopes
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
            .ifEmpty { REQUIRED_GMAIL_SCOPES.toSet() }
        prefs.edit().apply {
            putBoolean(KEY_AUTHORIZED, true)
            putStringSet(KEY_SCOPES, normalizedScopes)
            if (!accountEmail.isNullOrBlank()) {
                putString(KEY_EMAIL, accountEmail.trim())
            }
            apply()
        }
    }

    fun saveAccountEmail(email: String) {
        val cleaned = email.trim()
        if (cleaned.isEmpty()) return
        prefs.edit().putString(KEY_EMAIL, cleaned).apply()
    }

    fun invalidateToken() {
        cachedAccessToken = null
    }

    fun disconnect() {
        cachedAccessToken = null
        prefs.edit().clear().apply()
    }

    fun buildAuthorizationRequest(): AuthorizationRequest {
        return AuthorizationRequest.builder()
            .setRequestedScopes(
                listOf(
                    Scope(GMAIL_READONLY_SCOPE),
                    Scope(GMAIL_SEND_SCOPE)
                )
            )
            .build()
    }

    suspend fun requestAuthorization(): GmailAuthOutcome = suspendCancellableCoroutine { cont ->
        val client = Identity.getAuthorizationClient(appContext)
        client.authorize(buildAuthorizationRequest())
            .addOnSuccessListener { result ->
                if (!cont.isActive) return@addOnSuccessListener
                cont.resume(handleAuthorizationResult(result))
            }
            .addOnFailureListener { exc ->
                if (!cont.isActive) return@addOnFailureListener
                cont.resume(GmailAuthOutcome.Failed(exc.message ?: "Google authorization failed"))
            }
    }

    fun parseAuthorizationResultFromIntent(data: Intent?): GmailAuthOutcome {
        if (data == null) {
            return GmailAuthOutcome.Failed("Authorization cancelled")
        }
        return runCatching {
            val result = Identity.getAuthorizationClient(appContext).getAuthorizationResultFromIntent(data)
            handleAuthorizationResult(result)
        }.getOrElse { exc ->
            GmailAuthOutcome.Failed(exc.message ?: "Failed to read Google authorization result")
        }
    }

    private fun handleAuthorizationResult(result: AuthorizationResult): GmailAuthOutcome {
        val pending = result.pendingIntent
        if (result.hasResolution() && pending != null) {
            return GmailAuthOutcome.NeedsResolution(pending)
        }
        val token = result.accessToken
        if (token.isNullOrBlank()) {
            return GmailAuthOutcome.Failed("No access token returned by Google")
        }
        val scopes = result.grantedScopes.orEmpty()
        saveAuthorization(grantedScopes = scopes, accessToken = token)
        return GmailAuthOutcome.Authorized(accessToken = token, grantedScopes = scopes)
    }

    companion object {
        const val GMAIL_READONLY_SCOPE = "https://www.googleapis.com/auth/gmail.readonly"
        const val GMAIL_SEND_SCOPE = "https://www.googleapis.com/auth/gmail.send"
        val REQUIRED_GMAIL_SCOPES = listOf(GMAIL_READONLY_SCOPE, GMAIL_SEND_SCOPE)

        private const val PREFS_NAME = "oilshift_gmail_auth_prefs"
        private const val KEY_AUTHORIZED = "gmail_is_authorized_v1"
        private const val KEY_EMAIL = "gmail_account_email_v1"
        private const val KEY_SCOPES = "gmail_granted_scopes_v1"

        @Volatile
        private var cachedAccessToken: String? = null
    }
}
