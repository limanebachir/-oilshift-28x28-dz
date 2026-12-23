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
    val isOfflinePreview: Boolean = true,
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

        if (cleanedUrl.isEmpty()) {
            loadOfflinePreview(profile, errorNote = null)
            return
        }

        val validation = CareerApiClient.normalizeAndValidateBaseUrl(cleanedUrl)
        if (validation.isFailure) {
            loadOfflinePreview(
                profile = profile,
                errorNote = validation.exceptionOrNull()?.message ?: "Invalid Server URL"
            )
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, errorMessage = null)
            }

            val startResult = CareerApiClient.startSearch(cleanedUrl, profile)
            if (startResult.isFailure) {
                loadOfflinePreview(
                    profile = profile,
                    errorNote = startResult.exceptionOrNull()?.message ?: "Server unreachable"
                )
                return@launch
            }

            val taskId = startResult.getOrThrow()
            val matchesResult = CareerApiClient.fetchMatches(cleanedUrl, taskId)
            val historyResult = if (profile.email.isNotBlank()) {
                CareerApiClient.fetchHistory(cleanedUrl, profile.email)
            } else {
                Result.success(emptyList())
            }

            val fetchedMatches = matchesResult.getOrNull().orEmpty()
            val fetchedHistory = historyResult.getOrNull().orEmpty()

            if (matchesResult.isFailure) {
                loadOfflinePreview(
                    profile = profile,
                    errorNote = matchesResult.exceptionOrNull()?.message ?: "Failed to load matches"
                )
            } else {
                val safeMatches = fetchedMatches.ifEmpty { CareerSampleData.buildMatches(profile) }
                val safeHistory = fetchedHistory.ifEmpty { CareerSampleData.buildTracker(safeMatches) }
                val appliedIds = safeHistory.mapNotNull { it.jobId.takeIf { id -> id.isNotBlank() } }.toSet()
                _uiState.update {
                    it.copy(
                        step = CareerStep.COMMAND_CENTER,
                        innerTab = CareerInnerTab.MATCHES,
                        isLoading = false,
                        isOfflinePreview = fetchedMatches.isEmpty(),
                        lastSyncedWithServer = fetchedMatches.isNotEmpty(),
                        taskId = taskId,
                        errorMessage = null,
                        matches = safeMatches,
                        applications = safeHistory,
                        appliedJobIds = appliedIds,
                        selectedJobIdForCv = safeMatches.firstOrNull()?.id
                    )
                }
            }
        }
    }

    fun refreshFromServer(serverUrl: String) {
        val state = _uiState.value
        val cleanedUrl = serverUrl.trim()
        if (cleanedUrl.isEmpty() || state.taskId.isNullOrBlank()) {
            launchSearch(serverUrl)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val matchesResult = CareerApiClient.fetchMatches(cleanedUrl, state.taskId)
            val historyResult = if (state.profile.email.isNotBlank()) {
                CareerApiClient.fetchHistory(cleanedUrl, state.profile.email)
            } else {
                Result.success(state.applications)
            }

            val updatedMatches = matchesResult.getOrNull()?.takeIf { it.isNotEmpty() } ?: state.matches
            val updatedHistory = historyResult.getOrNull()?.takeIf { it.isNotEmpty() } ?: state.applications
            val error = matchesResult.exceptionOrNull()?.message ?: historyResult.exceptionOrNull()?.message

            _uiState.update {
                it.copy(
                    isLoading = false,
                    matches = updatedMatches,
                    applications = updatedHistory,
                    isOfflinePreview = error != null && !it.lastSyncedWithServer,
                    lastSyncedWithServer = matchesResult.isSuccess,
                    errorMessage = error,
                    selectedJobIdForCv = it.selectedJobIdForCv ?: updatedMatches.firstOrNull()?.id
                )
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
                lastSyncedWithServer = false,
                errorMessage = errorNote,
                matches = sampleMatches,
                applications = sampleTracker,
                appliedJobIds = preAppliedIds,
                selectedJobIdForCv = sampleMatches.firstOrNull()?.id
            )
        }
    }
}
