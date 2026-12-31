package com.zulfikar.coachapp.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.google.gson.Gson
import com.zulfikar.coachapp.data.local.SessionPreferences
import com.zulfikar.coachapp.data.remote.ActivitiesResponse
import com.zulfikar.coachapp.data.remote.ActiveGoalDto
import com.zulfikar.coachapp.data.remote.ActivityListItemDto
import com.zulfikar.coachapp.data.remote.ActivityUpdateRequest
import com.zulfikar.coachapp.data.remote.CheckinRequest
import com.zulfikar.coachapp.data.remote.CheckinResponse
import com.zulfikar.coachapp.data.remote.CoachApiService
import com.zulfikar.coachapp.data.remote.CoachApplyRequest
import com.zulfikar.coachapp.data.remote.CoachApplyResponse
import com.zulfikar.coachapp.data.remote.CoachChatRequest
import com.zulfikar.coachapp.data.remote.CoachChatResponse
import com.zulfikar.coachapp.data.remote.CoachEvaluateRequest
import com.zulfikar.coachapp.data.remote.CoachEvaluateResponse
import com.zulfikar.coachapp.data.remote.CoachMessagesResponse
import com.zulfikar.coachapp.data.remote.DashboardResponse
import com.zulfikar.coachapp.data.remote.DebriefRequest
import com.zulfikar.coachapp.data.remote.DebriefResponse
import com.zulfikar.coachapp.data.remote.GearCreateRequest
import com.zulfikar.coachapp.data.remote.GearDto
import com.zulfikar.coachapp.data.remote.GearUpdateRequest
import com.zulfikar.coachapp.data.remote.GearsResponse
import com.zulfikar.coachapp.data.remote.GoalGpxUploadResponse
import com.zulfikar.coachapp.data.remote.GoalUpsertRequest
import com.zulfikar.coachapp.data.remote.GoalsResponse
import com.zulfikar.coachapp.data.remote.ScheduleGpxUploadResponse
import com.zulfikar.coachapp.data.remote.GenerateWeeklyRequest
import com.zulfikar.coachapp.data.remote.GenerateWeeklyResponse
import com.zulfikar.coachapp.data.remote.HealthSyncRequest
import com.zulfikar.coachapp.data.remote.HealthSyncResponse
import com.zulfikar.coachapp.data.remote.ImportActivityResponse
import com.zulfikar.coachapp.data.remote.LoginRequest
import com.zulfikar.coachapp.data.remote.AthleteProfileResponse
import com.zulfikar.coachapp.data.remote.AthleteProfileUpdateRequest
import com.zulfikar.coachapp.data.remote.LoginResponse
import com.zulfikar.coachapp.data.remote.RegisterRequest
import com.zulfikar.coachapp.data.remote.MessageResponse
import com.zulfikar.coachapp.data.remote.RacePlanResponse
import com.zulfikar.coachapp.data.remote.RetrofitClient
import com.zulfikar.coachapp.data.remote.ScheduleAdjustmentDto
import com.zulfikar.coachapp.data.remote.SchedulesResponse
import com.zulfikar.coachapp.data.remote.WeeklyRecapResponse
import com.zulfikar.coachapp.data.remote.ScheduleStatusRequest
import com.zulfikar.coachapp.data.remote.ScheduleUpsertRequest
import com.zulfikar.coachapp.data.remote.ScheduledSessionDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.IOException

class CoachRepository(
    private val context: Context,
    private val prefs: SessionPreferences
) {
    private val gson = Gson()

    @Volatile
    private var cachedToken: String? = null

    private fun apiFor(baseUrl: String, token: String? = cachedToken): CoachApiService {
        cachedToken = token
        return RetrofitClient.create(baseUrl) { cachedToken }
    }

    suspend fun login(
        baseUrl: String,
        email: String,
        password: String
    ): Result<LoginResponse> = runApiCall {
        val normalizedUrl = SessionPreferences.normalizeBaseUrl(baseUrl)
        val response = apiFor(normalizedUrl, token = null).login(
            LoginRequest(
                email = email.trim(),
                password = password,
                deviceName = "infinix-note-50-pro"
            )
        )
        cachedToken = response.token
        prefs.saveSession(token = response.token, baseUrl = normalizedUrl)
        response
    }

    suspend fun register(
        baseUrl: String,
        name: String,
        email: String,
        password: String,
        passwordConfirmation: String
    ): Result<LoginResponse> = runApiCall {
        val normalizedUrl = SessionPreferences.normalizeBaseUrl(baseUrl)
        val response = apiFor(normalizedUrl, token = null).register(
            RegisterRequest(
                name = name.trim(),
                email = email.trim(),
                password = password,
                passwordConfirmation = passwordConfirmation,
                deviceName = "infinix-note-50-pro"
            )
        )
        cachedToken = response.token
        prefs.saveSession(token = response.token, baseUrl = normalizedUrl)
        response
    }

    suspend fun fetchProfile(): Result<AthleteProfileResponse> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).getProfile()
    }

    suspend fun updateProfile(
        request: AthleteProfileUpdateRequest
    ): Result<AthleteProfileResponse> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).updateProfile(request)
    }

    suspend fun logout(): Result<Unit> = runApiCall {
        val session = prefs.getSession()
        try {
            if (!session.token.isNullOrBlank()) {
                apiFor(session.baseUrl, session.token).logout()
            }
        } catch (_: Exception) {
            // Clear local session even if server is unreachable
        } finally {
            cachedToken = null
            prefs.clearToken()
        }
    }

    suspend fun fetchDashboard(): Result<DashboardResponse> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).getDashboard()
    }

    suspend fun submitCheckin(request: CheckinRequest): Result<CheckinResponse> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).submitCheckin(request)
    }

    suspend fun evaluateCoach(contextNote: String?): Result<CoachEvaluateResponse> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).evaluateCoach(
            CoachEvaluateRequest(contextNote = contextNote?.takeIf { it.isNotBlank() })
        )
    }

    suspend fun applyCoachAdjustments(
        adjustments: List<ScheduleAdjustmentDto>
    ): Result<CoachApplyResponse> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).applyCoachAdjustments(
            CoachApplyRequest(scheduleAdjustments = adjustments)
        )
    }

    suspend fun fetchActivities(): Result<ActivitiesResponse> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).getActivities()
    }

    suspend fun syncHealth(request: HealthSyncRequest): Result<HealthSyncResponse> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).syncHealth(request)
    }

    suspend fun fetchGears(): Result<GearsResponse> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).getGears()
    }

    suspend fun createGear(request: GearCreateRequest): Result<GearDto> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).createGear(request)
    }

    suspend fun updateGear(id: Int, request: GearUpdateRequest): Result<GearDto> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).updateGear(id, request)
    }

    suspend fun generateWeeklyPlan(contextNote: String? = null): Result<GenerateWeeklyResponse> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).generateWeeklyPlan(
            GenerateWeeklyRequest(contextNote = contextNote?.takeIf { it.isNotBlank() })
        )
    }

    suspend fun createSchedule(request: ScheduleUpsertRequest): Result<ScheduledSessionDto> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).createSchedule(request)
    }

    suspend fun updateSchedule(id: Int, request: ScheduleUpsertRequest): Result<ScheduledSessionDto> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).updateSchedule(id, request)
    }

    suspend fun updateScheduleStatus(id: Int, status: String): Result<ScheduledSessionDto> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).updateScheduleStatus(id, ScheduleStatusRequest(status))
    }

    suspend fun deleteSchedule(id: Int): Result<MessageResponse> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).deleteSchedule(id)
    }

    suspend fun updateActivity(id: Int, request: ActivityUpdateRequest): Result<ActivityListItemDto> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).updateActivity(id, request)
    }

    suspend fun fetchCoachMessages(): Result<CoachMessagesResponse> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).getCoachMessages()
    }

    suspend fun sendCoachMessage(message: String, mode: String = "chat"): Result<CoachChatResponse> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).sendCoachMessage(CoachChatRequest(message, mode))
    }

    suspend fun resetCoachChat(): Result<MessageResponse> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).resetCoachChat()
    }

    suspend fun fetchGoals(): Result<GoalsResponse> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).getGoals()
    }

    suspend fun createGoal(request: GoalUpsertRequest): Result<ActiveGoalDto> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).createGoal(request)
    }

    suspend fun updateGoal(id: Int, request: GoalUpsertRequest): Result<ActiveGoalDto> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).updateGoal(id, request)
    }

    suspend fun deleteGoal(id: Int): Result<MessageResponse> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).deleteGoal(id)
    }

    suspend fun activateGoal(id: Int): Result<ActiveGoalDto> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).activateGoal(id)
    }

    suspend fun uploadGoalGpx(goalId: Int, fileUri: Uri): Result<GoalGpxUploadResponse> = runApiCall {
        val session = prefs.getSession()
        val filePart = withContext(Dispatchers.IO) { buildFilePart(fileUri) }
        apiFor(session.baseUrl, session.token).uploadGoalGpx(goalId, filePart)
    }
    suspend fun downloadGoalGpx(goalId: Int, displayName: String?): Result<com.zulfikar.coachapp.data.gpx.GpxRouteData?> = runApiCall {
        val session = prefs.getSession()
        val body = apiFor(session.baseUrl, session.token).downloadGoalGpx(goalId)
        withContext(Dispatchers.IO) {
            val dir = java.io.File(context.filesDir, "gpx_cache").apply { if (!exists()) mkdirs() }
            val tempFile = java.io.File(dir, "goal_download_tmp.gpx")
            body.byteStream().use { input ->
                tempFile.outputStream().use { output -> input.copyTo(output) }
            }
            val savedUri = com.zulfikar.coachapp.data.gpx.GpxCacheManager.saveGoalGpx(
                context,
                Uri.fromFile(tempFile),
                displayName
            )
            tempFile.delete()
            if (savedUri == null) {
                throw IOException("Gagal menyimpan file GPX ke cache lokal.")
            }
            com.zulfikar.coachapp.data.gpx.GpxCacheManager.loadGoalGpx(context)
                ?: throw IOException("File GPX terunduh (${tempFile.length()} bytes) tapi gagal di-parse.")
        }
    }

    suspend fun uploadScheduleGpx(scheduleId: Int, fileUri: Uri): Result<ScheduleGpxUploadResponse> = runApiCall {
        val session = prefs.getSession()
        val filePart = withContext(Dispatchers.IO) { buildFilePart(fileUri) }
        apiFor(session.baseUrl, session.token).uploadScheduleGpx(scheduleId, filePart)
    }

    suspend fun submitDebrief(activityId: Int, rpe: Int?, notes: String): Result<DebriefResponse> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).submitDebrief(activityId, DebriefRequest(rpe, notes))
    }

    suspend fun fetchRacePlan(goalId: Int): Result<RacePlanResponse> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).getRacePlan(goalId)
    }

    suspend fun fetchMonthlySchedules(yearMonth: String): Result<SchedulesResponse> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).getMonthlySchedules(yearMonth)
    }

    suspend fun fetchWeeklyRecap(): Result<WeeklyRecapResponse> = runApiCall {
        val session = prefs.getSession()
        apiFor(session.baseUrl, session.token).getWeeklyRecap()
    }

    suspend fun importActivity(
        fileUri: Uri,
        sportType: String,
        gearId: Int?,
        title: String?,
        notes: String?
    ): Result<ImportActivityResponse> = runApiCall {
        val session = prefs.getSession()
        val filePart = withContext(Dispatchers.IO) {
            buildFilePart(fileUri)
        }
        val textPlain = "text/plain".toMediaTypeOrNull()

        apiFor(session.baseUrl, session.token).importActivity(
            file = filePart,
            sportType = sportType.toRequestBody(textPlain),
            gearId = gearId?.toString()?.toRequestBody(textPlain),
            title = title?.takeIf { it.isNotBlank() }?.toRequestBody(textPlain),
            notes = notes?.takeIf { it.isNotBlank() }?.toRequestBody(textPlain)
        )
    }

    private fun buildFilePart(uri: Uri): MultipartBody.Part {
        val contentResolver = context.contentResolver
        val fileName = resolveFileName(uri) ?: "activity.gpx"
        val mimeType = contentResolver.getType(uri) ?: "application/octet-stream"
        val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IOException("Tidak dapat membaca file yang dipilih.")

        val body = bytes.toRequestBody(mimeType.toMediaTypeOrNull())
        return MultipartBody.Part.createFormData("file", fileName, body)
    }

    fun resolveFileName(uri: Uri): String? {
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
    }

    private suspend fun <T> runApiCall(block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: HttpException) {
            val errorBody = e.response()?.errorBody()?.string()
            val parsedMessage = try {
                gson.fromJson(errorBody, MessageResponse::class.java)?.message
            } catch (_: Exception) {
                null
            }
            val msg = when {
                !parsedMessage.isNullOrBlank() -> parsedMessage
                e.code() == 401 -> "Sesi berakhir. Silakan login kembali."
                else -> "Request gagal (HTTP ${e.code()})"
            }
            Result.failure(Exception(msg, e))
        } catch (e: IOException) {
            Result.failure(Exception("Tidak dapat terhubung ke server. Cek Base URL & jaringan Wi-Fi.", e))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

