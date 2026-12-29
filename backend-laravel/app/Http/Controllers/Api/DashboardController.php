<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Services\ActivityImportService;
use App\Services\CoachingAnalyticsService;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;

class DashboardController extends Controller
{
    public function __construct(
        protected CoachingAnalyticsService $analytics,
    ) {}

    public function index(Request $request): JsonResponse
    {
        $user = $request->user();
        $fromDate = now()->subDays(6)->startOfDay();

        $rollingActivities = $user->activities()
            ->where('activity_date', '>=', $fromDate)
            ->get();

        $runActivities = $rollingActivities->whereIn('sport_type', ['run', 'trail_run']);
        $activitiesWithHr = $rollingActivities->whereNotNull('avg_hr');
        $avgHr = $activitiesWithHr->isNotEmpty()
            ? (int) round((float) $activitiesWithHr->avg('avg_hr'))
            : null;

        $activeGoal = $user->trainingGoals()
            ->where(function ($q) {
                $q->where('is_primary', true)->orWhere('is_active', true);
            })
            ->orderByDesc('is_primary')
            ->orderByRaw("CASE priority WHEN 'A' THEN 1 WHEN 'high' THEN 1 WHEN 'B' THEN 2 WHEN 'medium' THEN 2 ELSE 3 END")
            ->orderBy('event_date')
            ->first();

        $latestCheckin = $user->dailyCheckins()
            ->orderByDesc('checkin_date')
            ->first();

        $upcomingSessions = $user->scheduledSessions()
            ->with('gear:id,name')
            ->whereDate('scheduled_date', '>=', now()->toDateString())
            ->orderBy('scheduled_date')
            ->limit(7)
            ->get()
            ->map(fn ($session) => [
                'id' => $session->id,
                'scheduled_date' => $session->scheduled_date?->toDateString(),
                'sport_type' => $session->sport_type,
                'title' => $session->title,
                'target_distance_km' => $session->target_distance_km !== null ? (float) $session->target_distance_km : null,
                'target_elevation_m' => $session->target_elevation_m !== null ? (int) $session->target_elevation_m : null,
                'target_pace' => $session->target_pace,
                'target_duration_min' => $session->target_duration_min !== null ? (int) $session->target_duration_min : null,
                'target_hr_max' => $session->target_hr_max !== null ? (int) $session->target_hr_max : null,
                'target_rpe' => $session->target_rpe !== null ? (int) $session->target_rpe : null,
                'status' => $session->status,
                'coach_note' => $session->coach_note,
                'rationale' => $session->rationale,
                'workout_steps' => $session->workout_steps ?? [],
                'nutrition_cue' => $session->nutrition_cue,
                'gear_id' => $session->gear_id,
                'gear_name' => $session->gear?->name,
                'gpx_filename' => $session->gpx_filename,
            ])
            ->values();

        $todayStr = now()->toDateString();
        $todaySession = $user->scheduledSessions()
            ->with('gear:id,name')
            ->whereDate('scheduled_date', $todayStr)
            ->first();

        $streakDays = $this->computeStreakDays($user);

        return response()->json([
            'active_goal' => $activeGoal ? [
                'id' => $activeGoal->id,
                'title' => $activeGoal->title,
                'sport_type' => $activeGoal->sport_type,
                'category' => $activeGoal->category ?? $activeGoal->sport_type,
                'event_date' => $activeGoal->event_date?->toDateString(),
                'target_distance_km' => $activeGoal->target_distance_km !== null ? (float) $activeGoal->target_distance_km : null,
                'target_elevation_m' => $activeGoal->target_elevation_m !== null ? (int) $activeGoal->target_elevation_m : null,
                'elevation_loss_m' => $activeGoal->elevation_loss_m !== null ? (int) $activeGoal->elevation_loss_m : null,
                'max_elevation_m' => $activeGoal->max_elevation_m !== null ? (int) $activeGoal->max_elevation_m : null,
                'min_elevation_m' => $activeGoal->min_elevation_m !== null ? (int) $activeGoal->min_elevation_m : null,
                'max_gradient_pct' => $activeGoal->max_gradient_pct !== null ? (float) $activeGoal->max_gradient_pct : null,
                'elevation_profile' => $activeGoal->elevation_profile_json ?? [],
                'target_duration_min' => $activeGoal->target_duration_min !== null ? (int) $activeGoal->target_duration_min : null,
                'cut_off_time_min' => $activeGoal->cut_off_time_min !== null ? (int) $activeGoal->cut_off_time_min : null,
                'target_pace' => $activeGoal->target_pace,
                'terrain_type' => $activeGoal->terrain_type,
                'location' => $activeGoal->location,
                'gpx_filename' => $activeGoal->gpx_filename,
                'priority' => $activeGoal->priority,
                'status' => $activeGoal->status ?? 'active',
                'is_primary' => (bool) $activeGoal->is_primary,
                'notes' => $activeGoal->notes,
                'checkpoints_notes' => $activeGoal->checkpoints_notes,
                'nutrition_notes' => $activeGoal->nutrition_notes,
                'target_gear_id' => $activeGoal->target_gear_id,
                'days_remaining' => $activeGoal->days_remaining,
                'training_phase' => $activeGoal->training_phase,
                'race_readiness_score' => $this->analytics->computeRaceReadinessScore($user, $activeGoal),
            ] : null,
            'today_schedule' => $todaySession ? [
                'id' => $todaySession->id,
                'scheduled_date' => $todaySession->scheduled_date?->toDateString(),
                'sport_type' => $todaySession->sport_type,
                'title' => $todaySession->title,
                'target_distance_km' => $todaySession->target_distance_km !== null ? (float) $todaySession->target_distance_km : null,
                'target_elevation_m' => $todaySession->target_elevation_m !== null ? (int) $todaySession->target_elevation_m : null,
                'target_pace' => $todaySession->target_pace,
                'target_duration_min' => $todaySession->target_duration_min !== null ? (int) $todaySession->target_duration_min : null,
                'target_hr_max' => $todaySession->target_hr_max !== null ? (int) $todaySession->target_hr_max : null,
                'target_rpe' => $todaySession->target_rpe !== null ? (int) $todaySession->target_rpe : null,
                'status' => $todaySession->status,
                'coach_note' => $todaySession->coach_note,
                'rationale' => $todaySession->rationale,
                'workout_steps' => $todaySession->workout_steps ?? [],
                'nutrition_cue' => $todaySession->nutrition_cue,
                'gear_id' => $todaySession->gear_id,
                'gear_name' => $todaySession->gear?->name,
                'gpx_filename' => $todaySession->gpx_filename,
            ] : null,
            'streak_days' => $streakDays,
            'stats_7d' => [
                'total_distance_km' => round((float) $rollingActivities->sum('distance_km'), 2),
                'run_count' => $runActivities->count(),
                'avg_hr' => $avgHr,
                'max_hr_cap_zone2' => ActivityImportService::FAST_START_HR_THRESHOLD,
            ],
            'readiness' => $this->analytics->computeReadiness($user),
            'analytics' => $this->analytics->computeAnalytics($user),
            'latest_checkin' => $latestCheckin ? [
                'checkin_date' => $latestCheckin->checkin_date?->toDateString(),
                'doms_score' => (int) $latestCheckin->doms_score,
                'stairs_pain' => (int) $latestCheckin->stairs_pain,
                'sleep_hours' => $latestCheckin->sleep_hours !== null ? (float) $latestCheckin->sleep_hours : null,
                'energy_score' => $latestCheckin->energy_score !== null ? (int) $latestCheckin->energy_score : null,
            ] : null,
            'upcoming_sessions' => $upcomingSessions,
            'gears' => $this->analytics->gearStats($user),
        ]);
    }

    protected function computeStreakDays($user): int
    {
        $checkinDates = $user->dailyCheckins()
            ->pluck('checkin_date')
            ->map(fn ($d) => $d?->toDateString())
            ->filter();

        $activityDates = $user->activities()
            ->pluck('activity_date')
            ->map(fn ($d) => $d?->toDateString())
            ->filter();

        $activeSet = $checkinDates->merge($activityDates)->unique()->flip();
        $streak = 0;
        $cursor = now()->startOfDay();

        // Allow streak to stay alive if today has no entry yet but yesterday does
        if (! $activeSet->has($cursor->toDateString())) {
            $cursor = $cursor->subDay();
        }

        while ($activeSet->has($cursor->toDateString())) {
            $streak++;
            $cursor = $cursor->subDay();
        }

        return $streak;
    }
}
