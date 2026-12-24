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
                selectedJobIdFor
