package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CareerApiClient
import com.example.data.CareerProfileStore
import com.example.data.CvAttachmentStore
import com.example.data.GmailApiClient
import com.example.data.GmailAuthManager
import com.example.data.GmailAuthStatus
import com.example.data.GmailUnauthorizedException
import com.example.data.SavedCvPdf
import com.example.model.ApplicationRecord
import com.example.model.ApplicationStatus
import com.example.model.CareerInnerTab
import com.example.model.CareerProfile
import com.example.model.CareerSampleData
import com.example.model.CareerStep
import com.example.model.CareerTextFormatter
import com.example.model.JobMatch
import com.example.model.LiveJobFeedProcessor
import com.example.model.ShiftDate
import com.example.model.TargetRegion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CareerUiState(
    val step: CareerStep = CareerStep.WELCOME,
    val innerTab: CareerInnerTab = CareerInnerTab.MATCHES,
    val profile: CareerProfile = CareerProfile(),
    val isLoading: Boolean = false,
    val isOfflinePreview: Boolean = false,
    val isLiveGitHubFeed: Boolean = false,
    val lastUpdatedAt: String? = null,
    val taskId: String? = null,
    val errorMessage: String? = null,
    val matches: List<JobMatch> = emptyList(),
    val applications: List<ApplicationRecord> = emptyList(),
    val selectedJobIdForCv: String? = null,
    val appliedJobIds: Set<String> = emptySet(),
    val lastSyncedWithServer: Boolean = false,
    val isProfileSaved: Boolean = false,
    val gmailAuthStatus: GmailAuthStatus = GmailAuthStatus(),
    val savedCvPdf: SavedCvPdf? = null,
    val isSendingGmail: Boolean = false,
    val jobEmailOverrides: Map<String, String> = emptyMap()
) {
    val selectedJobForCv: JobMatch?
        get() = matches.firstOrNull { it.id == selectedJobIdForCv } ?: matches.firstOrNull()
}

class CareerViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CareerUiState())
    val uiState: StateFlow<CareerUiState> = _uiState.asStateFlow()

    private var profileStore: CareerProfileStore? = null
    private var storeInitialized = false

    fun attachStore(store: CareerProfileStore, serverUrl: String) {
        if (storeInitialized) return
        storeInitialized = true
        profileStore = store

        val saved = store.load()
        val savedAppliedIds = store.loadAppliedJobIds()
        val savedApplications = store.loadApplications()
        _uiState.update { state ->
            state.copy(
                profile = saved.profile,
                isProfileSaved = saved.isCompleted,
                step = if (saved.isCompleted) CareerStep.COMMAND_CENTER else state.step,
                innerTab = if (saved.isCompleted) CareerInnerTab.MATCHES else state.innerTab,
                appliedJobIds = state.appliedJobIds + savedAppliedIds,
                applications = if (savedApplications.isNotEmpty()) savedApplications else state.applications
            )
        }
        if (saved.isCompleted) {
            launchSearchInternal(
                serverUrl = serverUrl,
                profile = saved.profile,
                navigateToCommandCenter = false
            )
        }
    }

    private fun updateProfileAndPersist(transform: (CareerProfile) -> CareerProfile) {
        var updatedProfile: CareerProfile? = null
        _uiState.update { state ->
            val next = transform(state.profile)
            updatedProfile = next
            state.copy(profile = next)
        }
        updatedProfile?.let { profileStore?.saveDraft(it) }
    }

    fun resetProfile() {
        profileStore?.clear()
        _uiState.update { current ->
            CareerUiState(
                step = CareerStep.WIZARD,
                isProfileSaved = false,
                appliedJobIds = current.appliedJobIds,
                applications = current.applications
            )
        }
    }

    fun prefillNameIfBlank(workerFullName: String) {
        val current = _uiState.value.profile
        if (!_uiState.value.isProfileSaved && current.fullName.isBlank() && workerFullName.isNotBlank()) {
            updateProfileAndPersist { it.copy(fullName = workerFullName) }
        }
    }

    fun goToStep(step: CareerStep) {
        _uiState.update { it.copy(step = step, errorMessage = null) }
    }

    fun selectInnerTab(tab: CareerInnerTab) {
        _uiState.update { it.copy(innerTab = tab) }
    }

    fun updateFullName(value: String) {
        updateProfileAndPersist { it.copy(fullName = value) }
    }

    fun updateEmail(value: String) {
        updateProfileAndPersist { it.copy(email = value) }
    }

    fun updateLinkedInUrl(value: String) {
        updateProfileAndPersist { it.copy(linkedInUrl = value) }
    }

    fun updateSpecialty(value: String) {
        updateProfileAndPersist { it.copy(specialty = value) }
    }

    fun updateYearsExperience(value: String) {
        val digits = value.filter { it.isDigit() }.take(2)
        updateProfileAndPersist { it.copy(yearsExperience = digits) }
    }

    fun toggleSkill(skill: String) {
        updateProfileAndPersist { profile ->
            val updated = profile.selectedSkills.toMutableSet()
            if (!updated.add(skill)) {
                updated.remove(skill)
            }
            profile.copy(selectedSkills = updated)
        }
    }

    fun addCustomSkill(raw: String) {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return
        updateProfileAndPersist { profile ->
            profile.copy(selectedSkills = profile.selectedSkills + cleaned)
        }
    }

    fun setTargetRegion(region: TargetRegion) {
        updateProfileAndPersist { it.copy(targetRegion = region) }
    }

    fun updateCvImport(fileName: String, extractedText: String) {
        updateProfileAndPersist { profile ->
            profile.copy(
                cvFileName = fileName,
                cvRawText = if (extractedText.isNotBlank()) extractedText else profile.cvRawText
            )
        }
    }

    fun updateCvRawText(value: String) {
        updateProfileAndPersist { it.copy(cvRawText = value) }
    }

    fun updateNotes(value: String) {
        updateProfileAndPersist { it.copy(notesAndPreferences = value) }
    }

    fun openTailoredCvForJob(jobId: String) {
        _uiState.update {
            it.copy(
                selectedJobIdForCv = jobId,
                innerTab = CareerInnerTab.CVS
            )
        }
    }

    fun selectJobForCv(jobId: String) {
        _uiState.update { it.copy(selectedJobIdForCv = jobId) }
    }

    fun launchSearch(serverUrl: String) {
        val profile = _uiState.value.profile
        // Save profile permanently right away so users never have to re-enter it even if offline.
        profileStore?.markCompleted(profile)
        _uiState.update { it.copy(isProfileSaved = true) }
        launchSearchInternal(
            serverUrl = serverUrl,
            profile = profile,
            navigateToCommandCenter = true
        )
    }

    private fun launchSearchInternal(
        serverUrl: String,
        profile: CareerProfile,
        navigateToCommandCenter: Boolean
    ) {
        val cleanedUrl = serverUrl.trim()

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            // 1. If user explicitly configured a custom backend URL, try it first.
            if (cleanedUrl.isNotEmpty() && CareerApiClient.normalizeAndValidateBaseUrl(cleanedUrl).isSuccess) {
                val startResult = CareerApiClient.startSearch(cleanedUrl, profile)
                if (startResult.isSuccess) {
                    val taskId = startResult.getOrThrow()
                    val matchesResult = CareerApiClient.fetchMatches(cleanedUrl, taskId)
                    val historyResult = if (profile.email.isNotBlank()) {
                        CareerApiClient.fetchHistory(cleanedUrl, profile.email)
                    } else {
                        Result.success(emptyList())
                    }

                    val fetchedMatches = matchesResult.getOrNull().orEmpty()
                    if (fetchedMatches.isNotEmpty()) {
                        val personalized = personalizeLiveJobs(fetchedMatches, profile)
                        val fetchedHistory = historyResult.getOrNull().orEmpty()
                        val appliedIds = fetchedHistory
                            .mapNotNull { it.jobId.takeIf { id -> id.isNotBlank() } }
                            .toSet()
                        _uiState.update {
                            it.copy(
                                step = CareerStep.COMMAND_CENTER,
                                innerTab = CareerInnerTab.MATCHES,
                                isLoading = false,
                                isOfflinePreview = false,
                                isLiveGitHubFeed = false,
                                lastSyncedWithServer = true,
                                lastUpdatedAt = null,
                                taskId = taskId,
                                errorMessage = null,
                                matches = personalized,
                                applications = if (fetchedHistory.isNotEmpty()) fetchedHistory else it.applications,
                                appliedJobIds = it.appliedJobIds + appliedIds,
                                selectedJobIdForCv = personalized.firstOrNull()?.id
                            )
                        }
                        return@launch
                    }
                }
            }

            // 2. Default primary source: Live GitHub Actions jobs.json feed.
            fetchFromGitHubAndUpdateState(profile = profile, navigateToCommandCenter = navigateToCommandCenter)
        }
    }

    fun refreshFromServer(serverUrl: String) {
        val state = _uiState.value
        val cleanedUrl = serverUrl.trim()

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            // If user is actively synced with a custom backend task, refresh that first.
            if (cleanedUrl.isNotEmpty() && !state.taskId.isNullOrBlank() && !state.isLiveGitHubFeed) {
                val matchesResult = CareerApiClient.fetchMatches(cleanedUrl, state.taskId)
                val historyResult = if (state.profile.email.isNotBlank()) {
                    CareerApiClient.fetchHistory(cleanedUrl, state.profile.email)
                } else {
                    Result.success(state.applications)
                }
                val fetched = matchesResult.getOrNull().orEmpty()
                if (fetched.isNotEmpty()) {
                    val personalized = personalizeLiveJobs(fetched, state.profile)
                    val updatedHistory = historyResult.getOrNull()?.takeIf { it.isNotEmpty() } ?: state.applications
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            matches = personalized,
                            applications = updatedHistory,
                            isOfflinePreview = false,
                            lastSyncedWithServer = true,
                            errorMessage = null,
                            selectedJobIdForCv = it.selectedJobIdForCv
                                ?.takeIf { id -> personalized.any { j -> j.id == id } }
                                ?: personalized.firstOrNull()?.id
                        )
                    }
                    return@launch
                }
            }

            // Default refresh: fresh cache-busted fetch from GitHub raw URL.
            fetchFromGitHubAndUpdateState(profile = state.profile, navigateToCommandCenter = false)
        }
    }

    private suspend fun fetchFromGitHubAndUpdateState(
        profile: CareerProfile,
        navigateToCommandCenter: Boolean
    ) {
        val result = CareerApiClient.fetchGitHubJobs()
        if (result.isSuccess) {
            val feed = result.getOrThrow()
            val personalized = personalizeLiveJobs(feed.jobs, profile)
            _uiState.update {
                it.copy(
                    step = if (navigateToCommandCenter) CareerStep.COMMAND_CENTER else it.step,
                    innerTab = if (navigateToCommandCenter) CareerInnerTab.MATCHES else it.innerTab,
                    isLoading = false,
                    isOfflinePreview = false,
                    isLiveGitHubFeed = true,
                    lastSyncedWithServer = true,
                    lastUpdatedAt = feed.updatedAt.ifBlank { null },
                    errorMessage = null,
                    matches = personalized,
                    selectedJobIdForCv = it.selectedJobIdForCv
                        ?.takeIf { id -> personalized.any { j -> j.id == id } }
                        ?: personalized.firstOrNull()?.id
                )
            }
        } else {
            val errorText = result.exceptionOrNull()?.message ?: "Network unavailable"
            val current = _uiState.value
            if (current.lastSyncedWithServer && !current.isOfflinePreview && current.matches.isNotEmpty()) {
                // Keep previously loaded live jobs on transient refresh failures.
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = errorText
                    )
                }
            } else {
                loadOfflinePreview(profile = profile, errorNote = errorText)
            }
        }
    }

    fun applyToJob(job: JobMatch, replyPlaceholder: String, suggestionPlaceholder: String) {
        var nextAppliedIds: Set<String>? = null
        var nextApplications: List<ApplicationRecord>? = null
        _uiState.update { state ->
            if (job.id in state.appliedJobIds) return@update state
            val newRecord = ApplicationRecord(
                id = "app_local_${System.currentTimeMillis()}",
                jobId = job.id,
                roleTitle = job.title,
                company = job.company,
                location = job.location,
                sentDate = ShiftDate.today().toIsoString(),
                status = ApplicationStatus.SENT,
                replyPreview = replyPlaceholder,
                aiSuggestion = suggestionPlaceholder
            )
            val updatedIds = state.appliedJobIds + job.id
            val updatedApps = listOf(newRecord) + state.applications
            nextAppliedIds = updatedIds
            nextApplications = updatedApps
            state.copy(
                appliedJobIds = updatedIds,
                applications = updatedApps
            )
        }
        nextAppliedIds?.let { profileStore?.saveAppliedJobIds(it) }
        nextApplications?.let { profileStore?.saveApplications(it) }
    }

    fun refreshGmailAuthState(authManager: GmailAuthManager) {
        _uiState.update { it.copy(gmailAuthStatus = authManager.loadStatus()) }
    }

    fun onGmailAuthorized(
        authManager: GmailAuthManager,
        accessToken: String,
        grantedScopes: List<String>
    ) {
        authManager.saveAuthorization(grantedScopes = grantedScopes, accessToken = accessToken)
        _uiState.update { it.copy(gmailAuthStatus = authManager.loadStatus()) }
        viewModelScope.launch {
            val emailResult = GmailApiClient.fetchUserEmail(accessToken)
            val fetchedEmail = emailResult.getOrNull().orEmpty()
            if (fetchedEmail.isNotBlank()) {
                authManager.saveAccountEmail(fetchedEmail)
                _uiState.update { state ->
                    state.copy(gmailAuthStatus = authManager.loadStatus())
                }
            }
        }
    }

    fun disconnectGmail(authManager: GmailAuthManager) {
        authManager.disconnect()
        _uiState.update { it.copy(gmailAuthStatus = GmailAuthStatus()) }
    }

    fun refreshSavedCv(context: Context) {
        val meta = CvAttachmentStore.loadMetadata(context)
        _uiState.update { it.copy(savedCvPdf = meta) }
    }

    fun saveCvPdfFromUri(
        context: Context,
        uri: Uri,
        onResult: (Result<SavedCvPdf>) -> Unit
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                CvAttachmentStore.savePdfFromUri(context, uri)
            }
            result.onSuccess { saved ->
                _uiState.update { it.copy(savedCvPdf = saved) }
            }
            onResult(result)
        }
    }

    fun clearSavedCv(context: Context) {
        CvAttachmentStore.clear(context)
        _uiState.update { it.copy(savedCvPdf = null) }
    }

    fun updateJobRecipientEmail(jobId: String, email: String) {
        _uiState.update { state ->
            state.copy(jobEmailOverrides = state.jobEmailOverrides + (jobId to email))
        }
    }

    fun sendApplicationViaGmail(
        context: Context,
        authManager: GmailAuthManager,
        accessToken: String,
        job: JobMatch,
        recipientEmail: String,
        subject: String,
        coverLetterBody: String,
        replyPlaceholder: String,
        suggestionPlaceholder: String,
        onComplete: (Result<String>) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSendingGmail = true) }
            val pdfMeta = CvAttachmentStore.loadMetadata(context)
            val pdfBytes = withContext(Dispatchers.IO) {
                CvAttachmentStore.readBytes(context)
            }
            if (pdfMeta == null || pdfBytes == null || pdfBytes.isEmpty()) {
                _uiState.update { it.copy(isSendingGmail = false, savedCvPdf = null) }
                onComplete(Result.failure(IllegalStateException("Missing saved CV PDF")))
                return@launch
            }

            val senderEmail = authManager.loadStatus().accountEmail.ifBlank {
                _uiState.value.profile.email.trim()
            }

            val sendResult = GmailApiClient.sendApplicationEmail(
                accessToken = accessToken,
                to = recipientEmail.trim(),
                from = senderEmail,
                subject = subject,
                bodyText = coverLetterBody,
                attachmentFileName = pdfMeta.fileName,
                attachmentBytes = pdfBytes
            )

            _uiState.update { it.copy(isSendingGmail = false) }
            if (sendResult.isSuccess) {
                applyToJob(
                    job = job,
                    replyPlaceholder = replyPlaceholder,
                    suggestionPlaceholder = suggestionPlaceholder
                )
            } else if (sendResult.exceptionOrNull() is GmailUnauthorizedException) {
                authManager.invalidateToken()
            }
            onComplete(sendResult)
        }
    }

    private fun personalizeLiveJobs(jobs: List<JobMatch>, profile: CareerProfile): List<JobMatch> {
        val candidateName = profile.fullName.ifBlank { "OilShift Candidate" }
        val expYears = profile.yearsExperience.ifBlank { "5" }
        val skillsText = profile.selectedSkills.ifEmpty { setOf("H2S", "Safety", "Field Operations") }
            .joinToString(", ")

        // Show live jobs with match_score >= 80, strictly enforcing Gulf/GCC keywords when the
        // selected region is Gulf / Middle East, sorted newest-first by published_at.
        return LiveJobFeedProcessor.filterAndSortLiveJobs(jobs, profile.targetRegion).map { job ->
            val rawBullets = job.tailoredBullets.ifEmpty {
                listOf(
                    "$expYears+ years of hands-on experience supporting ${job.title} operations ($skillsText).",
                    "Strong adherence to Permit-to-Work (PTW), LOTO, and zero-incident HSE standards.",
                    "Proven troubleshooting discipline and thorough shift handover documentation (${job.rotation})."
                )
            }
            val bullets = CareerTextFormatter.sanitizeTailoredBullets(rawBullets, job.company)
            val cover = CareerTextFormatter.sanitizeCoverLetter(
                coverLetter = job.coverLetter,
                company = job.company,
                candidateName = candidateName,
                email = profile.email,
                linkedInUrl = profile.linkedInUrl
            ).ifBlank {
                CareerTextFormatter.buildDefaultCoverLetter(
                    company = job.company,
                    roleTitle = job.title,
                    location = job.location,
                    rotation = job.rotation,
                    expYears = expYears,
                    skillsText = skillsText,
                    candidateName = candidateName,
                    email = profile.email,
                    linkedInUrl = profile.linkedInUrl
                )
            }

            job.copy(
                tailoredBullets = bullets,
                coverLetter = cover
            )
        }
    }

    private fun loadOfflinePreview(profile: CareerProfile, errorNote: String?) {
        val rawSampleMatches = CareerSampleData.buildMatches(profile)
        val sampleTracker = CareerSampleData.buildTracker(rawSampleMatches)
        val preAppliedIds = sampleTracker.mapNotNull { it.jobId.takeIf { id -> id.isNotBlank() } }.toSet()
        _uiState.update { state ->
            val existingAppJobIds = state.applications.map { app -> app.jobId }.toSet()
            val mergedApplications = state.applications + sampleTracker.filter { app ->
                app.jobId !in existingAppJobIds
            }
            state.copy(
                step = CareerStep.COMMAND_CENTER,
                innerTab = CareerInnerTab.MATCHES,
                isLoading = false,
                isOfflinePreview = true,
                isLiveGitHubFeed = false,
                lastSyncedWithServer = false,
                lastUpdatedAt = null,
                errorMessage = errorNote,
                matches = rawSampleMatches,
                applications = mergedApplications,
                appliedJobIds = state.appliedJobIds + preAppliedIds,
                selectedJobIdForCv = rawSampleMatches.firstOrNull()?.id
            )
        }
    }
}
