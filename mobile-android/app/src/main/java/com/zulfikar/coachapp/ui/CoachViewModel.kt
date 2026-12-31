package com.zulfikar.coachapp.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zulfikar.coachapp.data.health.HealthConnectAvailability
import com.zulfikar.coachapp.data.health.HealthConnectManager
import com.zulfikar.coachapp.data.local.SessionPreferences
import com.zulfikar.coachapp.data.notification.CheckinReminderScheduler
import com.zulfikar.coachapp.data.remote.ActionScheduleDto
import com.zulfikar.coachapp.data.remote.ActiveGoalDto
import com.zulfikar.coachapp.data.remote.AthleteProfileDto
import com.zulfikar.coachapp.data.remote.AthleteProfileUpdateRequest
import com.zulfikar.coachapp.data.remote.ActivityListItemDto
import com.zulfikar.coachapp.data.remote.ActivityUpdateRequest
import com.zulfikar.coachapp.data.remote.CheckinRequest
import com.zulfikar.coachapp.data.remote.CheckinResponse
import com.zulfikar.coachapp.data.remote.CoachEvaluateResponse
import com.zulfikar.coachapp.data.remote.CoachMessageDto
import com.zulfikar.coachapp.data.remote.DashboardResponse
import com.zulfikar.coachapp.data.remote.GearCreateRequest
import com.zulfikar.coachapp.data.remote.GearDto
import com.zulfikar.coachapp.data.remote.GearUpdateRequest
import com.zulfikar.coachapp.data.remote.GoalUpsertRequest
import com.zulfikar.coachapp.data.remote.HealthSyncRequest
import com.zulfikar.coachapp.data.remote.HealthSyncResponse
import com.zulfikar.coachapp.data.remote.ImportActivityResponse
import com.zulfikar.coachapp.data.remote.RacePlanResponse
import com.zulfikar.coachapp.data.remote.ScheduleAdjustmentDto
import com.zulfikar.coachapp.data.remote.ScheduleUpsertRequest
import com.zulfikar.coachapp.data.remote.ScheduledSessionDto
import com.zulfikar.coachapp.data.remote.WeeklyRecapResponse
import com.zulfikar.coachapp.widget.LasthopesWidgetProvider
import com.zulfikar.coachapp.data.repository.CoachRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class MainUiState(
    val isInitializing: Boolean = true,
    val isAuthenticated: Boolean = false,
    val baseUrl: String = SessionPreferences.DEFAULT_BASE_URL,
    val userName: String = "Zulfikar",
    val isLoggingIn: Boolean = false,
    val loginError: String? = null,

    val isLoadingDashboard: Boolean = false,
    val dashboard: DashboardResponse? = null,
    val dashboardError: String? = null,

    val isEvaluatingCoach: Boolean = false,
    val coachEvaluation: CoachEvaluateResponse? = null,
    val coachError: String? = null,

    val isSubmittingCheckin: Boolean = false,
    val checkinSuccess: CheckinResponse? = null,
    val checkinError: String? = null,

    val isImportingActivity: Boolean = false,
    val importResult: ImportActivityResponse? = null,
    val importError: String? = null,

    val isApplyingCoach: Boolean = false,
    val coachApplyMessage: String? = null,

    val isLoadingActivities: Boolean = false,
    val activities: List<ActivityListItemDto> = emptyList(),
    val activitiesError: String? = null,

    val isSyncingHealth: Boolean = false,
    val healthSyncSuccess: HealthSyncResponse? = null,
    val healthSyncError: String? = null,

    val isLoadingGears: Boolean = false,
    val gears: List<GearDto> = emptyList(),
    val gearError: String? = null,
    val reminderEnabled: Boolean = false,
    val isGeneratingPlan: Boolean = false,

    val isLoadingMessages: Boolean = false,
    val isSendingChat: Boolean = false,
    val coachMessages: List<CoachMessageDto> = emptyList(),
    val chatError: String? = null,
    val latestActionSchedule: Map<Int, ActionScheduleDto> = emptyMap(),

    val isLoadingGoals: Boolean = false,
    val goals: List<ActiveGoalDto> = emptyList(),
    val goalError: String? = null,
    val isUploadingGpx: Boolean = false,

    val isSubmittingDebrief: Boolean = false,
    val isLoadingRacePlan: Boolean = false,
    val racePlan: RacePlanResponse? = null,
    val isLoadingMonthly: Boolean = false,
    val monthlySchedules: List<ScheduledSessionDto> = emptyList(),
    val weeklyRecap: WeeklyRecapResponse? = null,

    val athleteProfile: AthleteProfileDto? = null,
    val isLoadingProfile: Boolean = false,
    val isSavingProfile: Boolean = false,
    val profileError: String? = null,
    val needsOnboarding: Boolean = false
)

class CoachViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = SessionPreferences(application.applicationContext)
    private val repository = CoachRepository(application.applicationContext, prefs)
    val healthConnectManager = HealthConnectManager(application.applicationContext)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val session = prefs.getSession()
            val hasToken = !session.token.isNullOrBlank()
            _uiState.update {
                it.copy(
                    isInitializing = false,
                    isAuthenticated = hasToken,
                    baseUrl = session.baseUrl,
                    reminderEnabled = session.reminderEnabled
                )
            }
            if (hasToken) {
                loadDashboard()
                loadActivities()
                loadGears()
                loadCoachMessages()
                loadGoals()
                loadProfile()
            }
        }
    }

    fun login(baseUrl: String, email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(loginError = "Email dan password wajib diisi.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoggingIn = true, loginError = null) }
            val result = repository.login(baseUrl, email, password)
            result.onSuccess { response ->
                _uiState.update {
                    it.copy(
                        isLoggingIn = false,
                        isAuthenticated = true,
                        baseUrl = SessionPreferences.normalizeBaseUrl(baseUrl),
                        userName = response.user.name,
                        loginError = null
                    )
                }
                loadDashboard()
                loadActivities()
                loadGears()
                loadCoachMessages()
                loadGoals()
                loadProfile()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoggingIn = false,
                        loginError = err.message ?: "Login gagal."
                    )
                }
            }
        }
    }

    fun register(baseUrl: String, name: String, email: String, password: String, confirm: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoggingIn = true, loginError = null) }
            repository.register(baseUrl, name, email, password, confirm)
                .onSuccess { response ->
                    _uiState.update {
                        it.copy(
                            isLoggingIn = false,
                            isAuthenticated = true,
                            needsOnboarding = true,
                            baseUrl = SessionPreferences.normalizeBaseUrl(baseUrl),
                            userName = response.user.name,
                            loginError = null
                        )
                    }
                    loadProfile()
                    loadDashboard()
                    loadActivities()
                    loadGears()
                    loadCoachMessages()
                    loadGoals()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoggingIn = false,
                            loginError = err.message ?: "Pendaftaran gagal."
                        )
                    }
                }
        }
    }

    fun loadProfile() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingProfile = true, profileError = null) }
            repository.fetchProfile()
                .onSuccess { res ->
                    _uiState.update {
                        it.copy(
                            isLoadingProfile = false,
                            athleteProfile = res.profile,
                            profileError = null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingProfile = false,
                            profileError = err.message ?: "Gagal memuat profil atlet."
                        )
                    }
                }
        }
    }

    fun saveProfile(
        request: AthleteProfileUpdateRequest,
        finishOnboarding: Boolean = false,
        onDone: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingProfile = true, profileError = null) }
            repository.updateProfile(request)
                .onSuccess { res ->
                    _uiState.update {
                        it.copy(
                            isSavingProfile = false,
                            athleteProfile = res.profile,
                            userName = request.name ?: it.userName,
                            needsOnboarding = if (finishOnboarding) false else it.needsOnboarding,
                            profileError = null
                        )
                    }
                    onDone?.invoke(res.message ?: "Profil atlet berhasil disimpan.")
                }
                .onFailure { err ->
                    val msg = err.message ?: "Gagal menyimpan profil atlet."
                    _uiState.update {
                        it.copy(isSavingProfile = false, profileError = msg)
                    }
                    onDone?.invoke(msg)
                }
        }
    }

    fun skipOnboarding() {
        _uiState.update { it.copy(needsOnboarding = false) }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _uiState.update {
                MainUiState(
                    isInitializing = false,
                    isAuthenticated = false,
                    baseUrl = it.baseUrl
                )
            }
        }
    }

    fun loadDashboard() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDashboard = true, dashboardError = null) }
            repository.fetchDashboard()
                .onSuccess { data ->
                    _uiState.update {
                        it.copy(
                            isLoadingDashboard = false,
                            dashboard = data,
                            dashboardError = null
                        )
                    }
                    // Keep home screen widget in sync
                    val readinessText = data.readiness?.let {
    val label = when (it.zone.lowercase()) {
        "green" -> "SIAP"
        "yellow" -> "WASPADA"
        "red" -> "ISTIRAHAT"
        else -> "SIAP"
    }
    "Readiness ${it.score}/100 ($label)"
} ?: "Readiness --/100"
                    val missionText = data.todaySchedule?.let { "Misi: ${it.title}" } ?: "Misi: Belum dijadwalkan"
                    val goalText = data.activeGoal?.let { g ->
                        val hStr = g.daysRemaining?.let { if (it >= 0) " \u00B7 H-$it" else "" } ?: ""
                        "Goal: ${g.title}$hStr"
                    } ?: "Goal: -"
                    LasthopesWidgetProvider.updateSnapshot(
                        getApplication<Application>().applicationContext,
                        readinessText, missionText, goalText
                    )
                }
                .onFailure { err ->
                    val isUnauthorized = (err.cause as? HttpException)?.code() == 401
                    if (isUnauthorized) {
                        logout()
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoadingDashboard = false,
                                dashboardError = err.message ?: "Gagal memuat dashboard."
                            )
                        }
                    }
                }
        }
    }

    fun evaluateCoach(contextNote: String?) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isEvaluatingCoach = true,
                    coachError = null
                )
            }
            repository.evaluateCoach(contextNote)
                .onSuccess { response ->
                    _uiState.update {
                        it.copy(
                            isEvaluatingCoach = false,
                            coachEvaluation = response,
                            coachError = null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isEvaluatingCoach = false,
                            coachError = err.message ?: "Gagal mengevaluasi dengan Gemini Coach."
                        )
                    }
                }
        }
    }

    fun dismissCoachEvaluation() {
        _uiState.update { it.copy(coachEvaluation = null, coachError = null) }
    }

    fun applyCoachAdjustments(adjustments: List<ScheduleAdjustmentDto>) {
        val validAdjustments = adjustments.filter { it.sessionId != null }
        if (validAdjustments.isEmpty()) {
            _uiState.update {
                it.copy(coachError = "Tidak ada session_id valid untuk diterapkan.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(isApplyingCoach = true, coachError = null, coachApplyMessage = null)
            }
            repository.applyCoachAdjustments(validAdjustments)
                .onSuccess { response ->
                    _uiState.update {
                        it.copy(
                            isApplyingCoach = false,
                            coachEvaluation = null,
                            coachApplyMessage = "${response.updatedCount} jadwal berhasil diperbarui."
                        )
                    }
                    loadDashboard()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isApplyingCoach = false,
                            coachError = err.message ?: "Gagal menerapkan penyesuaian jadwal."
                        )
                    }
                }
        }
    }

    fun clearCoachApplyMessage() {
        _uiState.update { it.copy(coachApplyMessage = null) }
    }

    fun loadActivities() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingActivities = true, activitiesError = null) }
            repository.fetchActivities()
                .onSuccess { response ->
                    _uiState.update {
                        it.copy(
                            isLoadingActivities = false,
                            activities = response.activities,
                            activitiesError = null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingActivities = false,
                            activitiesError = err.message ?: "Gagal memuat riwayat aktivitas."
                        )
                    }
                }
        }
    }

    fun syncHealthConnect() {
        viewModelScope.launch {
            when (val availability = healthConnectManager.checkAvailability()) {
                is HealthConnectAvailability.Unavailable -> {
                    _uiState.update {
                        it.copy(healthSyncError = availability.message, healthSyncSuccess = null)
                    }
                    return@launch
                }
                HealthConnectAvailability.Available -> Unit
            }

            val hasAny = try {
                healthConnectManager.hasAnyPermission()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSyncingHealth = false,
                        healthSyncError = "Gagal memeriksa izin Health Connect: ${e.message ?: e.javaClass.simpleName}",
                        healthSyncSuccess = null
                    )
                }
                return@launch
            }

            if (!hasAny) {
                _uiState.update {
                    it.copy(
                        isSyncingHealth = false,
                        healthSyncError = "Izin baca Health Connect belum diberikan. Silakan setujui minimal satu izin.",
                        healthSyncSuccess = null
                    )
                }
                return@launch
            }

            _uiState.update {
                it.copy(isSyncingHealth = true, healthSyncError = null, healthSyncSuccess = null)
            }

            try {
                val summary = healthConnectManager.readTodaySummary()
                if (summary.steps == null && summary.sleepHours == null && summary.restingHr == null) {
                    val detail = if (summary.errors.isNotEmpty()) {
                        "Gagal baca Health Connect: ${summary.errors.joinToString("; ")}"
                    } else {
                        null
                    }
                    _uiState.update {
                        it.copy(
                            isSyncingHealth = false,
                            healthSyncError = detail
                        )
                    }
                    return@launch
                }

                repository.syncHealth(
                    HealthSyncRequest(
                        syncDate = summary.syncDate,
                        steps = summary.steps,
                        sleepHours = summary.sleepHours,
                        restingHr = summary.restingHr,
                        notes = "Sinkronisasi otomatis Health Connect."
                    )
                ).onSuccess { response ->
                    _uiState.update {
                        it.copy(
                            isSyncingHealth = false,
                            healthSyncSuccess = response,
                            healthSyncError = null
                        )
                    }
                    loadDashboard()
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isSyncingHealth = false,
                            healthSyncError = err.message ?: "Gagal mengirim data ke server."
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSyncingHealth = false,
                        healthSyncError = "Gagal membaca data Health Connect: ${e.message}"
                    )
                }
            }
        }
    }

    fun setHealthSyncError(message: String) {
        _uiState.update { it.copy(healthSyncError = message, healthSyncSuccess = null) }
    }

    fun loadGears() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingGears = true, gearError = null) }
            repository.fetchGears()
                .onSuccess { response ->
                    _uiState.update {
                        it.copy(isLoadingGears = false, gears = response.gears, gearError = null)
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isLoadingGears = false, gearError = err.message ?: "Gagal memuat data sepatu.")
                    }
                }
        }
    }

    fun createGear(name: String, brand: String?, category: String, maxDistanceKm: Double, notes: String?) {
        if (name.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingGears = true, gearError = null) }
            repository.createGear(
                GearCreateRequest(
                    name = name.trim(),
                    brand = brand?.takeIf { it.isNotBlank() },
                    category = category,
                    maxDistanceKm = maxDistanceKm,
                    status = "active",
                    notes = notes?.takeIf { it.isNotBlank() }
                )
            ).onSuccess {
                loadGears()
                loadDashboard()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isLoadingGears = false, gearError = err.message ?: "Gagal menambah sepatu.")
                }
            }
        }
    }

    fun toggleGearStatus(gear: GearDto) {
        val nextStatus = if (gear.status == "active") "retired" else "active"
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingGears = true, gearError = null) }
            repository.updateGear(gear.id, GearUpdateRequest(status = nextStatus))
                .onSuccess {
                    loadGears()
                    loadDashboard()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isLoadingGears = false, gearError = err.message ?: "Gagal mengubah status sepatu.")
                    }
                }
        }
    }

    fun toggleMorningReminder(enabled: Boolean) {
        viewModelScope.launch {
            prefs.saveReminderEnabled(enabled)
            val appContext = getApplication<Application>().applicationContext
            if (enabled) {
                CheckinReminderScheduler.scheduleDaily(appContext, hour = 6, minute = 30)
            } else {
                CheckinReminderScheduler.cancel(appContext)
            }
            _uiState.update { it.copy(reminderEnabled = enabled) }
        }
    }

    fun generateWeeklyPlan(contextNote: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isGeneratingPlan = true, coachError = null, coachApplyMessage = null) }
            repository.generateWeeklyPlan(contextNote)
                .onSuccess { response ->
                    _uiState.update {
                        it.copy(
                            isGeneratingPlan = false,
                            coachApplyMessage = "${response.sessionsCount} jadwal 7 hari berhasil dibuat oleh Gemini AI."
                        )
                    }
                    loadDashboard()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isGeneratingPlan = false,
                            coachError = err.message ?: "Gagal membuat jadwal mingguan."
                        )
                    }
                }
        }
    }

    fun createSchedule(request: ScheduleUpsertRequest) {
        viewModelScope.launch {
            repository.createSchedule(request)
                .onSuccess {
                    _uiState.update { it.copy(coachApplyMessage = "Jadwal berhasil disimpan.") }
                    loadDashboard()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(dashboardError = err.message ?: "Gagal menyimpan jadwal.") }
                }
        }
    }

    fun updateSchedule(id: Int, request: ScheduleUpsertRequest) {
        viewModelScope.launch {
            repository.updateSchedule(id, request)
                .onSuccess {
                    _uiState.update { it.copy(coachApplyMessage = "Jadwal berhasil diperbarui.") }
                    loadDashboard()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(dashboardError = err.message ?: "Gagal memperbarui jadwal.") }
                }
        }
    }

    fun updateScheduleStatus(id: Int, status: String) {
        viewModelScope.launch {
            repository.updateScheduleStatus(id, status)
                .onSuccess {
                    val label = when (status) {
                        "completed" -> "ditandai selesai"
                        "skipped" -> "dilewati"
                        else -> "diubah ke terjadwal"
                    }
                    _uiState.update { it.copy(coachApplyMessage = "Jadwal $label.") }
                    loadDashboard()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(dashboardError = err.message ?: "Gagal memperbarui status jadwal.") }
                }
        }
    }

    fun deleteSchedule(id: Int) {
        viewModelScope.launch {
            repository.deleteSchedule(id)
                .onSuccess {
                    _uiState.update { it.copy(coachApplyMessage = "Jadwal dihapus.") }
                    loadDashboard()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(dashboardError = err.message ?: "Gagal menghapus jadwal.") }
                }
        }
    }

    fun updateActivity(id: Int, request: ActivityUpdateRequest) {
        viewModelScope.launch {
            repository.updateActivity(id, request)
                .onSuccess {
                    loadActivities()
                    loadDashboard()
                    loadGears()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(activitiesError = err.message ?: "Gagal memperbarui aktivitas.") }
                }
        }
    }

    fun loadCoachMessages() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMessages = true, chatError = null) }
            repository.fetchCoachMessages()
                .onSuccess { response ->
                    _uiState.update {
                        it.copy(isLoadingMessages = false, coachMessages = response.messages, chatError = null)
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isLoadingMessages = false, chatError = err.message ?: "Gagal memuat chat.")
                    }
                }
        }
    }

    fun sendCoachChat(message: String, mode: String = "chat") {
        val text = message.trim()
        if (text.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSendingChat = true, chatError = null) }
            repository.sendCoachMessage(text, mode)
                .onSuccess { response ->
                    _uiState.update { state ->
                        val nextActions = if (response.actionSchedule != null) {
                            state.latestActionSchedule + (response.coachMessage.id to response.actionSchedule)
                        } else {
                            state.latestActionSchedule
                        }
                        state.copy(
                            isSendingChat = false,
                            coachMessages = state.coachMessages + listOf(response.userMessage, response.coachMessage),
                            latestActionSchedule = nextActions,
                            chatError = null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isSendingChat = false, chatError = err.message ?: "Gagal mengirim pesan.")
                    }
                }
        }
    }

    fun resetCoachChat() {
        viewModelScope.launch {
            repository.resetCoachChat()
                .onSuccess {
                    _uiState.update { it.copy(coachMessages = emptyList(), latestActionSchedule = emptyMap(), chatError = null) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(chatError = err.message ?: "Gagal mereset chat.") }
                }
        }
    }

    fun applyCoachSchedule(action: ActionScheduleDto, onDone: (String) -> Unit = {}) {
        val dateStr = action.date?.takeIf { it.isNotBlank() } ?: return
        val titleStr = action.title?.takeIf { it.isNotBlank() } ?: return
        viewModelScope.launch {
            repository.createSchedule(
                ScheduleUpsertRequest(
                    scheduledDate = dateStr,
                    title = titleStr,
                    sportType = action.category ?: "run",
                    targetDistanceKm = action.targetDistanceKm,
                    targetDurationMin = action.targetDurationMin,
                    targetHrMax = action.targetHrMax,
                    notes = action.notes,
                    rationale = action.rationale
                )
            ).onSuccess {
                loadDashboard()
                onDone("Jadwal \"$titleStr\" diterapkan ke Plan ($dateStr).")
            }.onFailure { err ->
                _uiState.update { it.copy(chatError = err.message ?: "Gagal menerapkan jadwal ke Plan.") }
            }
        }
    }

    fun loadGoals() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingGoals = true, goalError = null) }
            repository.fetchGoals()
                .onSuccess { response ->
                    _uiState.update { it.copy(isLoadingGoals = false, goals = response.goals, goalError = null) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoadingGoals = false, goalError = err.message ?: "Gagal memuat goals.") }
                }
        }
    }

    fun createGoal(request: GoalUpsertRequest) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingGoals = true, goalError = null) }
            repository.createGoal(request)
                .onSuccess {
                    loadGoals()
                    loadDashboard()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoadingGoals = false, goalError = err.message ?: "Gagal membuat goal.") }
                }
        }
    }

    fun updateGoal(id: Int, request: GoalUpsertRequest) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingGoals = true, goalError = null) }
            repository.updateGoal(id, request)
                .onSuccess {
                    loadGoals()
                    loadDashboard()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoadingGoals = false, goalError = err.message ?: "Gagal memperbarui goal.") }
                }
        }
    }

    fun deleteGoal(id: Int) {
        viewModelScope.launch {
            repository.deleteGoal(id)
                .onSuccess {
                    loadGoals()
                    loadDashboard()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(goalError = err.message ?: "Gagal menghapus goal.") }
                }
        }
    }

    fun activateGoal(id: Int) {
        viewModelScope.launch {
            repository.activateGoal(id)
                .onSuccess {
                    loadGoals()
                    loadDashboard()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(goalError = err.message ?: "Gagal mengaktifkan goal.") }
                }
        }
    }

    fun downloadGoalGpx(
        goalId: Int,
        displayName: String?,
        onError: (String) -> Unit = {},
        onResult: (com.zulfikar.coachapp.data.gpx.GpxRouteData?) -> Unit
    ) {
        viewModelScope.launch {
            repository.downloadGoalGpx(goalId, displayName)
                .onSuccess { route -> onResult(route) }
                .onFailure { err ->
                    onError("Auto-download GPX gagal: ${err.message ?: "error tidak diketahui"}")
                    onResult(null)
                }
        }
    }

    fun uploadGoalGpx(goalId: Int, fileUri: Uri, onDone: (String) -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingGpx = true, goalError = null) }
            repository.uploadGoalGpx(goalId, fileUri)
                .onSuccess { response ->
                    _uiState.update { it.copy(isUploadingGpx = false) }
                    loadGoals()
                    loadDashboard()
                    val sum = response.gpxSummary
                    val msg = if (sum != null) {
                        "GPX terbaca: %.1f km · +%d m · max %.1f%%".format(sum.distanceKm, sum.elevationGainM, sum.maxGradientPct ?: 0.0)
                    } else {
                        response.message ?: "GPX berhasil diunggah."
                    }
                    onDone(msg)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isUploadingGpx = false, goalError = err.message ?: "Gagal upload GPX goal.")
                    }
                }
        }
    }

    fun uploadScheduleGpx(scheduleId: Int, fileUri: Uri, onDone: (String) -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingGpx = true, dashboardError = null) }
            repository.uploadScheduleGpx(scheduleId, fileUri)
                .onSuccess { response ->
                    _uiState.update { it.copy(isUploadingGpx = false) }
                    loadDashboard()
                    val sum = response.gpxSummary
                    val msg = if (sum != null) {
                        "GPX jadwal terbaca: %.1f km · +%d m".format(sum.distanceKm, sum.elevationGainM)
                    } else {
                        response.message ?: "GPX jadwal berhasil diunggah."
                    }
                    onDone(msg)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isUploadingGpx = false, dashboardError = err.message ?: "Gagal upload GPX jadwal.")
                    }
                }
        }
    }

    fun createGoalWithOptionalGpx(request: GoalUpsertRequest, gpxUri: Uri?, onDone: (String) -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingGoals = true, goalError = null) }
            repository.createGoal(request)
                .onSuccess { created ->
                    if (gpxUri != null) {
                        uploadGoalGpx(created.id, gpxUri, onDone)
                    } else {
                        loadGoals()
                        loadDashboard()
                        onDone("Goal \"${created.title}\" disimpan.")
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoadingGoals = false, goalError = err.message ?: "Gagal membuat goal.") }
                }
        }
    }

    fun submitCheckin(
        checkinDate: String,
        domsScore: Int,
        stairsPain: Int,
        sleepHours: Double?,
        energyScore: Int?,
        restingHr: Int?,
        notes: String?,
        painAreas: List<String>? = null,
        painNotes: String? = null
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmittingCheckin = true,
                    checkinSuccess = null,
                    checkinError = null
                )
            }
            val req = CheckinRequest(
                checkinDate = checkinDate.trim(),
                domsScore = domsScore,
                stairsPain = stairsPain,
                sleepHours = sleepHours,
                energyScore = energyScore,
                restingHr = restingHr,
                painAreas = painAreas?.takeIf { it.isNotEmpty() },
                painNotes = painNotes?.takeIf { it.isNotBlank() },
                notes = notes?.takeIf { it.isNotBlank() }
            )
            repository.submitCheckin(req)
                .onSuccess { response ->
                    _uiState.update {
                        it.copy(
                            isSubmittingCheckin = false,
                            checkinSuccess = response,
                            checkinError = null
                        )
                    }
                    loadDashboard()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isSubmittingCheckin = false,
                            checkinError = err.message ?: "Gagal menyimpan check-in."
                        )
                    }
                }
        }
    }

    fun clearCheckinFeedback() {
        _uiState.update { it.copy(checkinSuccess = null, checkinError = null) }
    }

    fun importActivity(
        fileUri: Uri,
        sportType: String,
        gearId: Int?,
        title: String?,
        notes: String?
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isImportingActivity = true,
                    importResult = null,
                    importError = null
                )
            }
            repository.importActivity(fileUri, sportType, gearId, title, notes)
                .onSuccess { response ->
                    _uiState.update {
                        it.copy(
                            isImportingActivity = false,
                            importResult = response,
                            importError = null
                        )
                    }
                    loadDashboard()
                    loadActivities()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isImportingActivity = false,
                            importError = err.message ?: "Gagal mengimpor aktivitas."
                        )
                    }
                }
        }
    }

    fun resolveFileName(uri: Uri): String = repository.resolveFileName(uri) ?: "file_aktivitas"

    fun clearImportFeedback() {
        _uiState.update { it.copy(importResult = null, importError = null) }
    }

    fun submitDebrief(activityId: Int, rpe: Int?, notes: String, onDone: (String) -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingDebrief = true, activitiesError = null) }
            repository.submitDebrief(activityId, rpe, notes)
                .onSuccess { response ->
                    _uiState.update { it.copy(isSubmittingDebrief = false) }
                    loadActivities()
                    onDone(response.debriefAiSummary)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isSubmittingDebrief = false, activitiesError = err.message ?: "Gagal mengirim debrief.")
                    }
                }
        }
    }

    fun fetchRacePlan(goalId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRacePlan = true, goalError = null, racePlan = null) }
            repository.fetchRacePlan(goalId)
                .onSuccess { plan ->
                    _uiState.update { it.copy(isLoadingRacePlan = false, racePlan = plan) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoadingRacePlan = false, goalError = err.message ?: "Gagal memuat race plan.") }
                }
        }
    }

    fun dismissRacePlan() {
        _uiState.update { it.copy(racePlan = null, isLoadingRacePlan = false) }
    }

    fun fetchMonthlySchedules(yearMonth: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMonthly = true) }
            repository.fetchMonthlySchedules(yearMonth)
                .onSuccess { resp ->
                    _uiState.update { it.copy(isLoadingMonthly = false, monthlySchedules = resp.sessions) }
                }
                .onFailure {
                    _uiState.update { it.copy(isLoadingMonthly = false) }
                }
        }
    }

    fun fetchWeeklyRecap(onLoaded: (WeeklyRecapResponse) -> Unit = {}) {
        viewModelScope.launch {
            repository.fetchWeeklyRecap()
                .onSuccess { recap ->
                    _uiState.update { it.copy(weeklyRecap = recap) }
                    onLoaded(recap)
                }
        }
    }
}

