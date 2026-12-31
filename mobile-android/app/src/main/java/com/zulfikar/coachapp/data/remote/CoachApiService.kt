package com.zulfikar.coachapp.data.remote

import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface CoachApiService {

    @POST("login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @POST("logout")
    suspend fun logout(): MessageResponse

    @GET("user")
    suspend fun getUser(): UserDto

    @GET("dashboard")
    suspend fun getDashboard(): DashboardResponse

    @POST("checkins")
    suspend fun submitCheckin(@Body request: CheckinRequest): CheckinResponse

    @Multipart
    @POST("activities/import")
    suspend fun importActivity(
        @Part file: MultipartBody.Part,
        @Part("sport_type") sportType: RequestBody?,
        @Part("gear_id") gearId: RequestBody?,
        @Part("title") title: RequestBody?,
        @Part("notes") notes: RequestBody?
    ): ImportActivityResponse

    @POST("coach/evaluate")
    suspend fun evaluateCoach(@Body request: CoachEvaluateRequest): CoachEvaluateResponse

    @POST("coach/apply")
    suspend fun applyCoachAdjustments(@Body request: CoachApplyRequest): CoachApplyResponse

    @GET("activities")
    suspend fun getActivities(): ActivitiesResponse

    @POST("health-sync")
    suspend fun syncHealth(@Body request: HealthSyncRequest): HealthSyncResponse

    @GET("gears")
    suspend fun getGears(): GearsResponse

    @POST("gears")
    suspend fun createGear(@Body request: GearCreateRequest): GearDto

    @PATCH("gears/{id}")
    suspend fun updateGear(@Path("id") id: Int, @Body request: GearUpdateRequest): GearDto

    @POST("coach/generate-weekly")
    suspend fun generateWeeklyPlan(@Body request: GenerateWeeklyRequest): GenerateWeeklyResponse

    @POST("schedules")
    suspend fun createSchedule(@Body request: ScheduleUpsertRequest): ScheduledSessionDto

    @PATCH("schedules/{id}")
    suspend fun updateSchedule(@Path("id") id: Int, @Body request: ScheduleUpsertRequest): ScheduledSessionDto

    @PATCH("schedules/{id}/status")
    suspend fun updateScheduleStatus(@Path("id") id: Int, @Body request: ScheduleStatusRequest): ScheduledSessionDto

    @DELETE("schedules/{id}")
    suspend fun deleteSchedule(@Path("id") id: Int): MessageResponse

    @PATCH("activities/{id}")
    suspend fun updateActivity(@Path("id") id: Int, @Body request: ActivityUpdateRequest): ActivityListItemDto

    @GET("coach/messages")
    suspend fun getCoachMessages(): CoachMessagesResponse

    @POST("coach/chat")
    suspend fun sendCoachMessage(@Body request: CoachChatRequest): CoachChatResponse

    @POST("coach/reset-chat")
    suspend fun resetCoachChat(): MessageResponse

    @GET("goals")
    suspend fun getGoals(): GoalsResponse

    @POST("goals")
    suspend fun createGoal(@Body request: GoalUpsertRequest): ActiveGoalDto

    @PUT("goals/{id}")
    suspend fun updateGoal(@Path("id") id: Int, @Body request: GoalUpsertRequest): ActiveGoalDto

    @DELETE("goals/{id}")
    suspend fun deleteGoal(@Path("id") id: Int): MessageResponse

    @POST("goals/{id}/activate")
    suspend fun activateGoal(@Path("id") id: Int): ActiveGoalDto

    @Multipart
    @POST("goals/{id}/upload-gpx")
    suspend fun uploadGoalGpx(
        @Path("id") id: Int,
        @Part file: MultipartBody.Part
    ): GoalGpxUploadResponse

    @GET("goals/{id}/gpx")
    suspend fun downloadGoalGpx(@Path("id") id: Int): ResponseBody

    @Multipart
    @POST("schedules/{id}/upload-gpx")
    suspend fun uploadScheduleGpx(
        @Path("id") id: Int,
        @Part file: MultipartBody.Part
    ): ScheduleGpxUploadResponse

    @POST("activities/{id}/debrief")
    suspend fun submitDebrief(
        @Path("id") id: Int,
        @Body request: DebriefRequest
    ): DebriefResponse

    @GET("goals/{id}/race-plan")
    suspend fun getRacePlan(@Path("id") id: Int): RacePlanResponse

    @GET("schedules")
    suspend fun getMonthlySchedules(@Query("month") month: String): SchedulesResponse

    @GET("stats/weekly-recap")
    suspend fun getWeeklyRecap(): WeeklyRecapResponse

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): LoginResponse

    @GET("profile")
    suspend fun getProfile(): AthleteProfileResponse

    @PUT("profile")
    suspend fun updateProfile(@Body request: AthleteProfileUpdateRequest): AthleteProfileResponse
}

