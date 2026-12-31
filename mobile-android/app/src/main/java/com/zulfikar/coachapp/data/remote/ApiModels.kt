package com.zulfikar.coachapp.data.remote

import com.google.gson.annotations.SerializedName

// --- Auth ---

data class LoginRequest(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
    @SerializedName("device_name") val deviceName: String = "infinix-note-50-pro"
)

data class UserDto(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("email") val email: String
)

data class LoginResponse(
    @SerializedName("token") val token: String,
    @SerializedName("user") val user: UserDto
)

data class MessageResponse(
    @SerializedName("message") val message: String?
)

// --- Dashboard ---

data class DashboardResponse(
    @SerializedName("active_goal") val activeGoal: ActiveGoalDto?,
    @SerializedName("today_schedule") val todaySchedule: ScheduledSessionDto? = null,
    @SerializedName("streak_days") val streakDays: Int = 0,
    @SerializedName("stats_7d") val stats7d: Stats7dDto,
    @SerializedName("readiness") val readiness: ReadinessDto? = null,
    @SerializedName("analytics") val analytics: AnalyticsDto? = null,
    @SerializedName("latest_checkin") val latestCheckin: CheckinSummaryDto?,
    @SerializedName("upcoming_sessions") val upcomingSessions: List<ScheduledSessionDto> = emptyList(),
    @SerializedName("gears") val gears: List<GearDto> = emptyList()
)

data class ReadinessDto(
    @SerializedName("checkin_date") val checkinDate: String?,
    @SerializedName("score") val score: Int,
    @SerializedName("zone") val zone: String,
    @SerializedName("recommendation") val recommendation: String,
    @SerializedName("message") val message: String
)

data class AnalyticsDto(
    @SerializedName("cardiac_drift") val cardiacDrift: List<CardiacDriftItemDto> = emptyList(),
    @SerializedName("acwr") val acwr: AcwrDto? = null,
    @SerializedName("personal_bests") val personalBests: PersonalBestsDto? = null
)

data class CardiacDriftItemDto(
    @SerializedName("activity_id") val activityId: Int,
    @SerializedName("title") val title: String,
    @SerializedName("activity_date") val activityDate: String?,
    @SerializedName("first_2km_avg_hr") val first2kmAvgHr: Int,
    @SerializedName("avg_hr") val avgHr: Int,
    @SerializedName("drift_bpm") val driftBpm: Int,
    @SerializedName("drift_pct") val driftPct: Double
)

data class AcwrDto(
    @SerializedName("acute_7d_km") val acute7dKm: Double = 0.0,
    @SerializedName("chronic_weekly_avg_28d_km") val chronicWeeklyAvg28dKm: Double = 0.0,
    @SerializedName("ratio") val ratio: Double? = null,
    @SerializedName("status") val status: String = "low"
)

data class PersonalBestsDto(
    @SerializedName("best_5k") val best5k: PersonalBestItemDto? = null,
    @SerializedName("best_10k") val best10k: PersonalBestItemDto? = null,
    @SerializedName("longest_run") val longestRun: PersonalBestItemDto? = null
)

data class PersonalBestItemDto(
    @SerializedName("activity_id") val activityId: Int,
    @SerializedName("title") val title: String,
    @SerializedName("activity_date") val activityDate: String?,
    @SerializedName("distance_km") val distanceKm: Double,
    @SerializedName("duration_sec") val durationSec: Int,
    @SerializedName("avg_pace_sec_per_km") val avgPaceSecPerKm: Int? = null
)

data class ElevationPointDto(
    @SerializedName("km") val km: Double,
    @SerializedName("elev") val elev: Int
)

data class WorkoutStepDto(
    @SerializedName("phase") val phase: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("duration_min") val durationMin: Int? = null,
    @SerializedName("instruction") val instruction: String? = null
)

data class GpxSummaryDto(
    @SerializedName("distance_km") val distanceKm: Double = 0.0,
    @SerializedName("elevation_gain_m") val elevationGainM: Int = 0,
    @SerializedName("elevation_loss_m") val elevationLossM: Int = 0,
    @SerializedName("max_elevation_m") val maxElevationM: Int? = null,
    @SerializedName("min_elevation_m") val minElevationM: Int? = null,
    @SerializedName("max_gradient_pct") val maxGradientPct: Double? = null,
    @SerializedName("elevation_profile") val elevationProfile: List<ElevationPointDto> = emptyList(),
    @SerializedName("point_count") val pointCount: Int = 0
)

data class GoalGpxUploadResponse(
    @SerializedName("message") val message: String? = null,
    @SerializedName("gpx_summary") val gpxSummary: GpxSummaryDto? = null,
    @SerializedName("goal") val goal: ActiveGoalDto? = null
)

data class ScheduleGpxUploadResponse(
    @SerializedName("message") val message: String? = null,
    @SerializedName("gpx_summary") val gpxSummary: GpxSummaryDto? = null,
    @SerializedName("session") val session: ScheduledSessionDto? = null
)

data class ActiveGoalDto(
    @SerializedName("id") val id: Int,
    @SerializedName("title") val title: String,
    @SerializedName("sport_type") val sportType: String,
    @SerializedName("category") val category: String? = null,
    @SerializedName("event_date") val eventDate: String? = null,
    @SerializedName("target_date") val targetDate: String? = null,
    @SerializedName("target_distance_km") val targetDistanceKm: Double? = null,
    @SerializedName("target_elevation_m") val targetElevationM: Int? = null,
    @SerializedName("elevation_loss_m") val elevationLossM: Int? = null,
    @SerializedName("max_elevation_m") val maxElevationM: Int? = null,
    @SerializedName("min_elevation_m") val minElevationM: Int? = null,
    @SerializedName("max_gradient_pct") val maxGradientPct: Double? = null,
    @SerializedName("elevation_profile") val elevationProfile: List<ElevationPointDto> = emptyList(),
    @SerializedName("target_duration_min") val targetDurationMin: Int? = null,
    @SerializedName("cut_off_time_min") val cutOffTimeMin: Int? = null,
    @SerializedName("target_pace") val targetPace: String? = null,
    @SerializedName("terrain_type") val terrainType: String? = null,
    @SerializedName("location") val location: String? = null,
    @SerializedName("gpx_filename") val gpxFilename: String? = null,
    @SerializedName("priority") val priority: String = "A",
    @SerializedName("status") val status: String = "active",
    @SerializedName("is_primary") val isPrimary: Boolean = false,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("checkpoints_notes") val checkpointsNotes: String? = null,
    @SerializedName("nutrition_notes") val nutritionNotes: String? = null,
    @SerializedName("target_gear_id") val targetGearId: Int? = null,
    @SerializedName("target_gear_name") val targetGearName: String? = null,
    @SerializedName("days_remaining") val daysRemaining: Int? = null,
    @SerializedName("training_phase") val trainingPhase: String? = null,
    @SerializedName("race_readiness_score") val raceReadinessScore: Int? = null
)

data class GoalsResponse(
    @SerializedName("count") val count: Int,
    @SerializedName("goals") val goals: List<ActiveGoalDto> = emptyList()
)

data class GoalUpsertRequest(
    @SerializedName("title") val title: String,
    @SerializedName("category") val category: String = "trail_run",
    @SerializedName("event_date") val eventDate: String? = null,
    @SerializedName("target_distance_km") val targetDistanceKm: Double? = null,
    @SerializedName("target_elevation_m") val targetElevationM: Int? = null,
    @SerializedName("elevation_loss_m") val elevationLossM: Int? = null,
    @SerializedName("max_elevation_m") val maxElevationM: Int? = null,
    @SerializedName("min_elevation_m") val minElevationM: Int? = null,
    @SerializedName("max_gradient_pct") val maxGradientPct: Double? = null,
    @SerializedName("target_duration_min") val targetDurationMin: Int? = null,
    @SerializedName("cut_off_time_min") val cutOffTimeMin: Int? = null,
    @SerializedName("target_pace") val targetPace: String? = null,
    @SerializedName("terrain_type") val terrainType: String? = null,
    @SerializedName("location") val location: String? = null,
    @SerializedName("priority") val priority: String = "A",
    @SerializedName("status") val status: String = "active",
    @SerializedName("is_primary") val isPrimary: Boolean = false,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("checkpoints_notes") val checkpointsNotes: String? = null,
    @SerializedName("nutrition_notes") val nutritionNotes: String? = null,
    @SerializedName("target_gear_id") val targetGearId: Int? = null
)

data class Stats7dDto(
    @SerializedName("total_distance_km") val totalDistanceKm: Double = 0.0,
    @SerializedName("run_count") val runCount: Int = 0,
    @SerializedName("avg_hr") val avgHr: Int? = null,
    @SerializedName("max_hr_cap_zone2") val maxHrCapZone2: Int = 139
)

data class CheckinSummaryDto(
    @SerializedName("checkin_date") val checkinDate: String?,
    @SerializedName("doms_score") val domsScore: Int,
    @SerializedName("stairs_pain") val stairsPain: Int,
    @SerializedName("sleep_hours") val sleepHours: Double?,
    @SerializedName("energy_score") val energyScore: Int?
)

data class ScheduledSessionDto(
    @SerializedName("id") val id: Int,
    @SerializedName("scheduled_date") val scheduledDate: String,
    @SerializedName("sport_type") val sportType: String,
    @SerializedName("title") val title: String,
    @SerializedName("target_distance_km") val targetDistanceKm: Double?,
    @SerializedName("target_elevation_m") val targetElevationM: Int? = null,
    @SerializedName("target_pace") val targetPace: String? = null,
    @SerializedName("target_duration_min") val targetDurationMin: Int?,
    @SerializedName("target_hr_max") val targetHrMax: Int?,
    @SerializedName("target_rpe") val targetRpe: Int? = null,
    @SerializedName("status") val status: String,
    @SerializedName("coach_note") val coachNote: String?,
    @SerializedName("rationale") val rationale: String? = null,
    @SerializedName("workout_steps") val workoutSteps: List<WorkoutStepDto> = emptyList(),
    @SerializedName("nutrition_cue") val nutritionCue: String? = null,
    @SerializedName("gear_id") val gearId: Int? = null,
    @SerializedName("gear_name") val gearName: String? = null,
    @SerializedName("gpx_filename") val gpxFilename: String? = null
)

data class GearDto(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("brand") val brand: String? = null,
    @SerializedName("type") val type: String = "shoes",
    @SerializedName("category") val category: String = "road",
    @SerializedName("status") val status: String = "active",
    @SerializedName("total_distance_km") val totalDistanceKm: Double = 0.0,
    @SerializedName("total_km") val totalKm: Double? = null,
    @SerializedName("max_distance_km") val maxDistanceKm: Double? = 600.0,
    @SerializedName("remaining_km") val remainingKm: Double? = null,
    @SerializedName("usage_pct") val usagePct: Double? = null,
    @SerializedName("wear_pct") val wearPct: Double? = null,
    @SerializedName("warning") val warning: Boolean = false,
    @SerializedName("is_retired") val isRetired: Boolean = false,
    @SerializedName("purchase_date") val purchaseDate: String? = null,
    @SerializedName("activity_count") val activityCount: Int = 0,
    @SerializedName("avg_pace_sec_per_km") val avgPaceSecPerKm: Int? = null,
    @SerializedName("avg_hr") val avgHr: Int? = null,
    @SerializedName("notes") val notes: String? = null
)

data class GearsResponse(
    @SerializedName("count") val count: Int,
    @SerializedName("gears") val gears: List<GearDto> = emptyList()
)

data class GearCreateRequest(
    @SerializedName("name") val name: String,
    @SerializedName("brand") val brand: String? = null,
    @SerializedName("category") val category: String = "road",
    @SerializedName("max_distance_km") val maxDistanceKm: Double = 600.0,
    @SerializedName("status") val status: String = "active",
    @SerializedName("notes") val notes: String? = null
)

data class GearUpdateRequest(
    @SerializedName("status") val status: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("max_distance_km") val maxDistanceKm: Double? = null,
    @SerializedName("notes") val notes: String? = null
)

// --- Check-in ---

data class CheckinRequest(
    @SerializedName("checkin_date") val checkinDate: String,
    @SerializedName("doms_score") val domsScore: Int,
    @SerializedName("stairs_pain") val stairsPain: Int,
    @SerializedName("sleep_hours") val sleepHours: Double?,
    @SerializedName("energy_score") val energyScore: Int?,
    @SerializedName("resting_hr") val restingHr: Int?,
    @SerializedName("pain_areas") val painAreas: List<String>? = null,
    @SerializedName("pain_notes") val painNotes: String? = null,
    @SerializedName("notes") val notes: String?
)

data class CheckinResponse(
    @SerializedName("id") val id: Int,
    @SerializedName("user_id") val userId: Int,
    @SerializedName("checkin_date") val checkinDate: String,
    @SerializedName("doms_score") val domsScore: Int,
    @SerializedName("stairs_pain") val stairsPain: Int,
    @SerializedName("sleep_hours") val sleepHours: Double?,
    @SerializedName("energy_score") val energyScore: Int?,
    @SerializedName("resting_hr") val restingHr: Int?,
    @SerializedName("notes") val notes: String?,
    @SerializedName("created_at") val createdAt: String?,
    @SerializedName("updated_at") val updatedAt: String?
)

// --- Activity Import ---

data class ImportActivityResponse(
    @SerializedName("imported_count") val importedCount: Int,
    @SerializedName("activities") val activities: List<ImportedActivityDto> = emptyList()
)

data class ImportedActivityDto(
    @SerializedName("id") val id: Int,
    @SerializedName("title") val title: String,
    @SerializedName("sport_type") val sportType: String,
    @SerializedName("activity_date") val activityDate: String?,
    @SerializedName("distance_km") val distanceKm: Double,
    @SerializedName("duration_sec") val durationSec: Int,
    @SerializedName("avg_pace_sec_per_km") val avgPaceSecPerKm: Int?,
    @SerializedName("elevation_gain_m") val elevationGainM: Double?,
    @SerializedName("avg_hr") val avgHr: Int?,
    @SerializedName("max_hr") val maxHr: Int?,
    @SerializedName("first_2km_avg_hr") val first2kmAvgHr: Int?,
    @SerializedName("fast_start_warning") val fastStartWarning: Boolean
)

// --- Coach AI ---

data class CoachEvaluateRequest(
    @SerializedName("context_note") val contextNote: String?
)

data class CoachEvaluateResponse(
    @SerializedName("coach_log_id") val coachLogId: Int,
    @SerializedName("summary") val summary: String,
    @SerializedName("should_generate_plan") val shouldGeneratePlan: Boolean = false,
    @SerializedName("warnings") val warnings: List<String> = emptyList(),
    @SerializedName("schedule_adjustments") val scheduleAdjustments: List<ScheduleAdjustmentDto> = emptyList()
)

data class GenerateWeeklyRequest(
    @SerializedName("start_date") val startDate: String? = null,
    @SerializedName("context_note") val contextNote: String? = null
)

data class GenerateWeeklyResponse(
    @SerializedName("coach_log_id") val coachLogId: Int,
    @SerializedName("summary") val summary: String,
    @SerializedName("sessions_count") val sessionsCount: Int,
    @SerializedName("sessions") val sessions: List<ScheduledSessionDto> = emptyList()
)

data class ScheduleUpsertRequest(
    @SerializedName("scheduled_date") val scheduledDate: String,
    @SerializedName("title") val title: String,
    @SerializedName("sport_type") val sportType: String,
    @SerializedName("target_distance_km") val targetDistanceKm: Double? = null,
    @SerializedName("target_elevation_m") val targetElevationM: Int? = null,
    @SerializedName("target_pace") val targetPace: String? = null,
    @SerializedName("target_duration_min") val targetDurationMin: Int? = null,
    @SerializedName("target_hr_max") val targetHrMax: Int? = null,
    @SerializedName("target_rpe") val targetRpe: Int? = null,
    @SerializedName("intensity") val intensity: String? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("rationale") val rationale: String? = null,
    @SerializedName("nutrition_cue") val nutritionCue: String? = null,
    @SerializedName("gear_id") val gearId: Int? = null
)

data class ScheduleStatusRequest(
    @SerializedName("status") val status: String
)

data class ActivityUpdateRequest(
    @SerializedName("title") val title: String? = null,
    @SerializedName("sport_type") val sportType: String? = null,
    @SerializedName("distance_km") val distanceKm: Double? = null,
    @SerializedName("duration_sec") val durationSec: Int? = null,
    @SerializedName("elevation_gain_m") val elevationGainM: Double? = null,
    @SerializedName("avg_hr") val avgHr: Int? = null,
    @SerializedName("gear_id") val gearId: Int? = null,
    @SerializedName("notes") val notes: String? = null
)

// --- lasthopes.coach Stateful Chat ---

data class CoachMessageDto(
    @SerializedName("id") val id: Int,
    @SerializedName("role") val role: String,
    @SerializedName("mode") val mode: String = "chat",
    @SerializedName("content") val content: String,
    @SerializedName("log_line") val logLine: String? = null,
    @SerializedName("metadata") val metadata: Map<String, Any?>? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class CoachMessagesResponse(
    @SerializedName("count") val count: Int,
    @SerializedName("messages") val messages: List<CoachMessageDto> = emptyList()
)

data class CoachChatRequest(
    @SerializedName("message") val message: String,
    @SerializedName("mode") val mode: String = "chat"
)

data class ActionScheduleDto(
    @SerializedName("date") val date: String?,
    @SerializedName("category") val category: String? = "run",
    @SerializedName("title") val title: String?,
    @SerializedName("target_distance_km") val targetDistanceKm: Double? = null,
    @SerializedName("target_duration_min") val targetDurationMin: Int? = null,
    @SerializedName("target_hr_max") val targetHrMax: Int? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("rationale") val rationale: String? = null
)

data class CoachChatResponse(
    @SerializedName("user_message") val userMessage: CoachMessageDto,
    @SerializedName("coach_message") val coachMessage: CoachMessageDto,
    @SerializedName("log_line") val logLine: String? = null,
    @SerializedName("action_suggestion") val actionSuggestion: String? = null,
    @SerializedName("action_schedule") val actionSchedule: ActionScheduleDto? = null
)

data class ScheduleAdjustmentDto(
    @SerializedName("session_id") val sessionId: Int?,
    @SerializedName("action") val action: String,
    @SerializedName("new_title") val newTitle: String?,
    @SerializedName("new_target_distance_km") val newTargetDistanceKm: Double?,
    @SerializedName("new_target_hr_max") val newTargetHrMax: Int?,
    @SerializedName("reason") val reason: String
)

// --- Activities History (GET /activities) ---

data class ActivityGearDto(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String
)

data class SplitItemDto(
    @SerializedName("km") val km: Int? = null,
    @SerializedName("distance_m") val distanceM: Double? = null,
    @SerializedName("duration_sec") val durationSec: Int? = null,
    @SerializedName("pace_sec") val paceSec: Int? = null,
    @SerializedName("avg_hr") val avgHr: Int? = null,
    @SerializedName("hr") val hr: Int? = null
)

data class TargetVsActualDto(
    @SerializedName("schedule_id") val scheduleId: Int? = null,
    @SerializedName("schedule_title") val scheduleTitle: String? = null,
    @SerializedName("target_distance_km") val targetDistanceKm: Double? = null,
    @SerializedName("actual_distance_km") val actualDistanceKm: Double? = null,
    @SerializedName("distance_diff_km") val distanceDiffKm: Double? = null,
    @SerializedName("target_duration_min") val targetDurationMin: Int? = null,
    @SerializedName("actual_duration_min") val actualDurationMin: Int? = null,
    @SerializedName("target_hr_max") val targetHrMax: Int? = null,
    @SerializedName("actual_avg_hr") val actualAvgHr: Int? = null
)

data class DebriefRequest(
    @SerializedName("rpe") val rpe: Int? = null,
    @SerializedName("debrief_notes") val debriefNotes: String
)

data class DebriefResponse(
    @SerializedName("debrief_ai_summary") val debriefAiSummary: String,
    @SerializedName("is_pr") val isPr: Boolean = false,
    @SerializedName("activity") val activity: ActivityListItemDto
)

data class SchedulesResponse(
    @SerializedName("count") val count: Int,
    @SerializedName("month") val month: String? = null,
    @SerializedName("sessions") val sessions: List<ScheduledSessionDto> = emptyList()
)

data class RacePlanSegmentDto(
    @SerializedName("name") val name: String,
    @SerializedName("target_pace") val targetPace: String? = null,
    @SerializedName("effort_cue") val effortCue: String? = null,
    @SerializedName("nutrition") val nutrition: String? = null
)

data class RaceNutritionPlanDto(
    @SerializedName("water_ml_per_hour") val waterMlPerHour: Int = 500,
    @SerializedName("carbs_g_per_hour") val carbsGPerHour: Int = 45,
    @SerializedName("gel_interval_min") val gelIntervalMin: Int = 40,
    @SerializedName("notes") val notes: String? = null
)

data class RacePlanResponse(
    @SerializedName("goal_id") val goalId: Int,
    @SerializedName("title") val title: String,
    @SerializedName("model_used") val modelUsed: String? = null,
    @SerializedName("estimated_finish_min") val estimatedFinishMin: Int = 0,
    @SerializedName("cut_off_time_min") val cutOffTimeMin: Int? = null,
    @SerializedName("strategy_summary") val strategySummary: String = "",
    @SerializedName("segments") val segments: List<RacePlanSegmentDto> = emptyList(),
    @SerializedName("nutrition_plan") val nutritionPlan: RaceNutritionPlanDto? = null
)

data class WeeklyRecapResponse(
    @SerializedName("period_start") val periodStart: String = "",
    @SerializedName("period_end") val periodEnd: String = "",
    @SerializedName("total_distance_km") val totalDistanceKm: Double = 0.0,
    @SerializedName("total_elevation_gain_m") val totalElevationGainM: Int = 0,
    @SerializedName("total_duration_sec") val totalDurationSec: Int = 0,
    @SerializedName("session_count") val sessionCount: Int = 0,
    @SerializedName("streak_days") val streakDays: Int = 0,
    @SerializedName("planned_sessions") val plannedSessions: Int = 0,
    @SerializedName("completed_sessions") val completedSessions: Int = 0,
    @SerializedName("plan_adherence_pct") val planAdherencePct: Int? = null,
    @SerializedName("personal_bests") val personalBests: PersonalBestsDto? = null,
    @SerializedName("brand") val brand: String = "lasthopes.coach"
)

data class RoutePointDto(
    @SerializedName("lat") val lat: Double,
    @SerializedName("lon") val lon: Double,
    @SerializedName("ele") val ele: Double? = null
)

data class ActivityListItemDto(
    @SerializedName("id") val id: Int,
    @SerializedName("title") val title: String,
    @SerializedName("sport_type") val sportType: String,
    @SerializedName("activity_date") val activityDate: String?,
    @SerializedName("distance_km") val distanceKm: Double,
    @SerializedName("duration_sec") val durationSec: Int,
    @SerializedName("avg_pace_sec_per_km") val avgPaceSecPerKm: Int?,
    @SerializedName("elevation_gain_m") val elevationGainM: Double?,
    @SerializedName("avg_hr") val avgHr: Int?,
    @SerializedName("max_hr") val maxHr: Int?,
    @SerializedName("first_2km_avg_hr") val first2kmAvgHr: Int?,
    @SerializedName("fast_start_warning") val fastStartWarning: Boolean,
    @SerializedName("rpe") val rpe: Int? = null,
    @SerializedName("debrief_notes") val debriefNotes: String? = null,
    @SerializedName("debrief_ai_summary") val debriefAiSummary: String? = null,
    @SerializedName("splits_json") val splitsJson: List<SplitItemDto> = emptyList(),
    @SerializedName("route_points") val routePoints: List<RoutePointDto> = emptyList(),
    @SerializedName("target_vs_actual") val targetVsActual: TargetVsActualDto? = null,
    @SerializedName("is_pr") val isPr: Boolean = false,
    @SerializedName("gear") val gear: ActivityGearDto?
)

data class ActivitiesResponse(
    @SerializedName("count") val count: Int,
    @SerializedName("activities") val activities: List<ActivityListItemDto> = emptyList()
)

// --- Coach Apply (POST /coach/apply) ---

data class CoachApplyRequest(
    @SerializedName("schedule_adjustments") val scheduleAdjustments: List<ScheduleAdjustmentDto>
)

data class CoachApplyResponse(
    @SerializedName("updated_count") val updatedCount: Int,
    @SerializedName("sessions") val sessions: List<ScheduledSessionDto> = emptyList()
)

// --- Health Sync (POST /health-sync) ---

data class HealthSyncRequest(
    @SerializedName("sync_date") val syncDate: String,
    @SerializedName("steps") val steps: Int? = null,
    @SerializedName("sleep_hours") val sleepHours: Double? = null,
    @SerializedName("resting_hr") val restingHr: Int? = null,
    @SerializedName("notes") val notes: String? = null
)

data class HealthSyncResponse(
    @SerializedName("id") val id: Int,
    @SerializedName("user_id") val userId: Int,
    @SerializedName("checkin_date") val checkinDate: String,
    @SerializedName("doms_score") val domsScore: Int,
    @SerializedName("stairs_pain") val stairsPain: Int,
    @SerializedName("sleep_hours") val sleepHours: Double?,
    @SerializedName("energy_score") val energyScore: Int?,
    @SerializedName("resting_hr") val restingHr: Int?,
    @SerializedName("notes") val notes: String?,
    @SerializedName("steps") val steps: Int?,
    @SerializedName("created_at") val createdAt: String?,
    @SerializedName("updated_at") val updatedAt: String?
)
