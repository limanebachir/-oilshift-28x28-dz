package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CareerApiClient
import com.example.model.ApplicationRecord
import com.example.model.ApplicationStatus
import com.example.model.CareerInnerTab
import com.example.model.CareerProfile
import com.example.model.CareerSampleData
import com.example.model.CareerStep
import com.example.model.JobMatch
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
    val lastSyncedWithServer: Boolean = false
) {
    val selectedJobForCv: JobMatch?
        get() = matches.firstOrNull { it.id == selectedJobIdForCv } ?: matches.firstOrNull()
}

class CareerViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CareerUiState())
    val uiState: StateFlow<CareerUiState> = _uiState.asStateFlow()

    fun prefillNameIfBlank(workerFullName: String) {
        val current = _uiState.value.profile
        if (current.fullName.isBlank() && workerFullName.isNotBlank()) {
            _uiState.update { it.copy(profile = it.profile.copy(fullName = workerFullName)) }
        }
    }

    fun goToStep(step: CareerStep) {
        _uiState.update { it.copy(step = step, errorMessage = null) }
    }

    fun selectInnerTab(tab: CareerInnerTab) {
        _uiState.update { it.copy(innerTab = tab) }
    }

    fun updateFullName(value: String) {
        _uiState.update { it.copy(profile = it.profile.copy(fullName = value)) }
    }

    fun updateEmail(value: String) {
        _uiState.update { it.copy(profile = it.profile.copy(email = value)) }
    }

    fun updateSpecialty(value: String) {
        _uiState.update { it.copy(profile = it.profile.copy(specialty = value)) }
    }

    fun updateYearsExperience(value: String) {
        val digits = value.filter { it.isDigit() }.take(2)
        _uiState.update { it.copy(profile = it.profile.copy(yearsExperience = digits)) }
    }

    fun toggleSkill(skill: String) {
        _uiState.update { state ->
            val updated = state.profile.selectedSkills.toMutableSet()
            if (!updated.add(skill)) {
                updated.remove(skill)
            }
            state.copy(profile = state.profile.copy(selectedSkills = updated))
        }
    }

    fun addCustomSkill(raw: String) {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                profile = state.profile.copy(
                    selectedSkills = state.profile.selectedSkills + cleaned
                )
            )
        }
    }

    fun setTargetRegion(region: TargetRegion) {
        _uiState.update { it.copy(profile = it.profile.copy(targetRegion = region)) }
    }

    fun updateCvImport(fileName: String, extractedText: String) {
        _uiState.update {
            it.copy(
                profile = it.profile.copy(
                    cvFileName = fileName,
                    cvRawText = if (extractedText.isNotBlank()) extractedText else it.profile.cvRawText
                )
            )
        }
    }

    fun updateCvRawText(value: String) {
        _uiState.update { it.copy(profile = it.profile.copy(cvRawText = value)) }
    }

    fun updateNotes(value: String) {
        _uiState.update { it.copy(profile = it.profile.copy(notesAndPreferences = value)) }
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
        val cleanedUrl = serverUrl.trim()
        val profile = _uiState.value.profile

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
            fetchFromGitHubAndUpdateState(profile = profile, navigateToCommandCenter = true)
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
            state.copy(
                appliedJobIds = state.appliedJobIds + job.id,
                applications = listOf(newRecord) + state.applications
            )
        }
    }

    private fun personalizeLiveJobs(jobs: List<JobMatch>, profile: CareerProfile): List<JobMatch> {
        val candidateName = profile.fullName.ifBlank { "OilShift Candidate" }
        val candidateSpecialty = profile.specialty.trim().lowercase()
        val expYears = profile.yearsExperience.ifBlank { "5" }
        val selectedSkillsLower = profile.selectedSkills.map { it.lowercase() }.toSet()
        val skillsText = profile.selectedSkills.ifEmpty { setOf("H2S", "Safety", "Field Operations") }
            .joinToString(", ")

        val enriched = jobs.map { job ->
            val titleLower = job.title.lowercase()
            val specialtyBoost = if (candidateSpecialty.isNotBlank() && (
                    titleLower.contains(candidateSpecialty) ||
                        candidateSpecialty.split(" ", "/", "-").any { token ->
                            token.length >= 3 && titleLower.contains(token)
                        }
                    )
            ) {
                7
            } else {
                0
            }
            val skillHits = job.tags.count { tag ->
                val t = tag.lowercase()
                selectedSkillsLower.any { sel -> t.contains(sel) || sel.contains(t) }
            }
            val finalScore = (job.matchScore + specialtyBoost + skillHits * 2).coerceIn(65, 99)

            val bullets = job.tailoredBullets.ifEmpty {
                listOf(
                    "$expYears+ years of hands-on experience supporting ${job.title} operations ($skillsText).",
                    "Strong adherence to Permit-to-Work (PTW), LOTO, and zero-incident HSE standards.",
                    "Proven troubleshooting discipline and thorough shift handover documentation (${job.rotation})."
                )
            }
            val cover = job.coverLetter.replace("OilShift Candidate", candidateName).ifBlank {
                "Dear Hiring Team at ${job.company},\n\nI am writing to apply for the ${job.title} role (${job.location} | ${job.rotation}). With $expYears+ years of Oil & Gas and industrial experience covering $skillsText, I would welcome the opportunity to contribute to your team.\n\nBest regards,\n$candidateName"
            }

            job.copy(
                matchScore = finalScore,
                tailoredBullets = bullets,
                coverLetter = cover
            )
        }.sortedByDescending { it.matchScore }

        return when (profile.targetRegion) {
            TargetRegion.ALL -> enriched
            TargetRegion.ALGERIA -> {
                val filtered = enriched.filter {
                    val loc = "${it.location} ${it.summary}".lowercase()
                    loc.contains("algeria") || loc.contains("algérie") || loc.contains("hassi") ||
                        loc.contains("sonatrach") || loc.contains("enafor") || loc.contains("entp")
                }
                filtered.ifEmpty { enriched }
            }
            TargetRegion.GULF -> {
                val filtered = enriched.filter {
                    val loc = "${it.location} ${it.summary}".lowercase()
                    listOf("uae", "abu dhabi", "dubai", "saudi", "ksa", "qatar", "doha", "oman", "kuwait", "bahrain", "gulf", "middle east")
                        .any { kw -> loc.contains(kw) }
                }
                filtered.ifEmpty { enriched }
            }
            TargetRegion.WORLDWIDE -> enriched
        }
    }

    private fun loadOfflinePreview(profile: CareerProfile, errorNote: String?) {
        val sampleMatches = CareerSampleData.buildMatches(profile)
        val sampleTracker = CareerSampleData.buildTracker(sampleMatches)
        val preAppliedIds = sampleTracker.mapNotNull { it.jobId.takeIf { id -> id.isNotBlank() } }.toSet()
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
                matches = sampleMatches,
                applications = sampleTracker,
                appliedJobIds = preAppliedIds,
                selectedJobIdForCv = sampleMatches.firstOrNull()?.id
            )
        }
    }
}
