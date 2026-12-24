 package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CareerApiClient
import com.example.data.CareerProfileStore
import com.example.data.JobSyncWorker
import com.example.model.ApplicationRecord
import com.example.model.ApplicationStatus
import com.example.model.CareerInnerTab
import com.example.model.CareerProfile
import com.example.model.CareerSampleData
import com.example.model.CareerStep
import com.example.model.CareerTextFormatter
import com.example.model.JobMatch
import com.example.model.JobStrictMatcher
import com.example.model.ShiftDate
import com.example.model.TargetRegion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    val isProfileSaved: Boolean = false
) {
    val selectedJobForCv: JobMatch?
        get() = matches.firstOrNull { it.id == selectedJobIdForCv } ?: matches.firstOrNull()
}

class CareerViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CareerUiState())
    val uiState: StateFlow<CareerUiState> = _uiState.asStateFlow()

    private var profileStore: CareerProfileStore? = null
    private var storeInitialized = false

    companion object {
        // الحد الأدنى لنسبة التطابق: أي وظيفة أقل من 90% لن تظهر
        private const val MIN_MATCH_SCORE = 90
    }

    fun attachStore(store: CareerProfileStore, serverUrl: String) {
        if (storeInitialized) return
        storeInitialized = true
        profileStore = store

        // جدولة التحديث التلقائي في الخلفية كل 15 دقيقة (حتى لو التطبيق مغلق)
        JobSyncWorker.schedule(store.appContext)

        val saved = store.load()
        val savedApps = store.loadApplications()
        val savedAppliedIds = savedApps.mapNotNull { it.jobId.takeIf { id -> id.isNotBlank() } }.toSet()
        val cachedFeed = store.loadCachedJobs()
        val cachedPersonalized = if (cachedFeed.jobs.isNotEmpty()) {
            personalizeLiveJobs(cachedFeed.jobs, saved.profile)
        } else {
            emptyList()
        }

        _uiState.update { state ->
            state.copy(
                profile = saved.profile,
                isProfileSaved = saved.isCompleted,
                step = if (saved.isCompleted) CareerStep.COMMAND_CENTER else state.step,
                innerTab = if (saved.isCompleted) CareerInnerTab.MATCHES else state.innerTab,
                applications = savedApps,
                appliedJobIds = savedAppliedIds,
                matches = cachedPersonalized,
                isLiveGitHubFeed = cachedPersonalized.isNotEmpty(),
                lastUpdatedAt = cachedFeed.updatedAt.ifBlank { null },
                selectedJobIdForCv = cachedPersonalized.firstOrNull()?.id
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
        val savedApps = profileStore?.loadApplications().orEmpty()
        val savedAppliedIds = savedApps.mapNotNull { it.jobId.takeIf { id -> id.isNotBlank() } }.toSet()
        _uiState.update {
            CareerUiState(
                step = CareerStep.WIZARD,
                isProfileSaved = false,
                applications = savedApps,
                appliedJobIds = savedAppliedIds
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
                        val mergedApps = if (fetchedHistory.isNotEmpty()) fetchedHistory else _uiState.value.applications
                        val appliedIds = mergedApps
                            .mapNotNull { it.jobId.takeIf { id -> id.isNotBlank() } }
                            .toSet()
                        profileStore?.saveApplications(mergedApps)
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
                                applications = mergedApps,
                                appliedJobIds = it.appliedJobIds + appliedIds,
                                selectedJobIdForCv = personalized.firstOrNull()?.id
                            )
                        }
                        return@launch
                    }
                }
            }

            fetchFromGitHubAndUpdateState(profile = profile, navigateToCommandCenter = navigateToCommandCenter)
        }
    }

    fun refreshFromServer(serverUrl: String) {
        val state = _uiState.value
        val cleanedUrl = serverUrl.trim()

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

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
                    profileStore?.saveApplications(updatedHistory)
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
            profileStore?.saveCachedJobs(feed.jobs, feed.updatedAt)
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
        var updatedApps: List<ApplicationRecord>? = null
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
            val nextApps = listOf(newRecord) + state.applications
            updatedApps = nextApps
            state.copy(
                appliedJobIds = state.appliedJobIds + job.id,
                applications = nextApps
            )
        }
        updatedApps?.let { profileStore?.saveApplications(it) }
    }

    private fun personalizeLiveJobs(jobs: List<JobMatch>, profile: CareerProfile): List<JobMatch> {
        val candidateName = profile.fullName.ifBlank { "OilShift Candidate" }
        val expYears = profile.yearsExperience.ifBlank { "5" }
        val skillsText = profile.selectedSkills.ifEmpty { setOf("H2S", "Safety", "Field Operations") }
            .joinToString(", ")

        // فلتر نسبة التطابق: أي وظيفة أقل من 90% لن تظهر
        val scoreFiltered = jobs
            .filter { it.matchScore >= MIN_MATCH_SCORE }
            .sortedByDescending { it.matchScore }

        val strictMatches = JobStrictMatcher.filterAndRank(
            jobs = scoreFiltered,
            profile = profile,
            requireStrictRoleWhenBlank = true
        )

        val selectedJobs = if (strictMatches.isNotEmpty()) {
            strictMatches
        } else {
            val broadElectrical = listOf(
                "electric", "electr", "e&i", "instrument", "power",
                "scr", "vfd", "plc", "automation", "electronic"
            )
            scoreFiltered.filter { job ->
                val text = "${job.title} ${job.tags.joinToString(" ")} ${job.summary}".lowercase()
                broadElectrical.any { text.contains(it) }
            }
        }

        return selectedJobs.map { job ->
            val rawBullets = job.tailoredBullets.ifEmpty {
                listOf(
                    "$expYears+ years of hands-on experience supporting ${job.title} operations ($skillsText).",
                    "Strong adherence to Permit-to-Work (PTW), LOTO, and zero-incident HSE standards.",
                    "Proven troubleshooting discipline and thorough shift handover documentation (${job.rotation})."
                )
            }
            val bullets = CareerTextFormatter.sanitizeTailoredBullets(rawBullets, job.company)
            val cover = CareerTextFormatter.sanitizeCoverLetter(job.coverLetter, job.company, candidateName)
                .ifBlank {
                    CareerTextFormatter.buildDefaultCoverLetter(
                        company = job.company,
                        roleTitle = job.title,
                        location = job.location,
                        rotation = job.rotation,
                        expYears = expYears,
                        skillsText = skillsText,
                        candidateName = candidateName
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
            .filter { it.matchScore >= MIN_MATCH_SCORE }
        val strictlyFiltered = JobStrictMatcher.filterAndRank(
            jobs = rawSampleMatches,
            profile = profile,
            requireStrictRoleWhenBlank = true
        )
        val currentApps = _uiState.value.applications.ifEmpty { profileStore?.loadApplications().orEmpty() }
        val preAppliedIds = currentApps.mapNotNull { it.jobId.takeIf { id -> id.isNotBlank() } }.toSet()
        _uiState.update {
            it.copy(
                step = CareerStep.COMMAND_CENTER,
                innerTab = CareerInnerTab.MATCHES,
                isLoading = false,
                isOfflinePreview = true,
                isLiveGitHubFeed = false,
                lastSyncedWithServer = false,
                lastUpdatedAt = null,
                errorMessage = errorNote,
                matches = strictlyFiltered.ifEmpty { rawSampleMatches },
                applications = currentApps,
                appliedJobIds = preAppliedIds,
                selectedJobIdForCv = (strictlyFiltered.ifEmpty { rawSampleMatches }).firstOrNull()?.id
            )
        }
    }
}
