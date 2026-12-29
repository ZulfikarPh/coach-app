<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Services\CoachingAnalyticsService;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;

class StatsController extends Controller
{
    public function __construct(
        protected CoachingAnalyticsService $analytics,
    ) {}

    public function weeklyRecap(Request $request): JsonResponse
    {
        $user = $request->user();
        $from = now()->subDays(6)->startOfDay();
        $to = now()->endOfDay();

        $activities = $user->activities()
            ->where('activity_date', '>=', $from)
            ->orderByDesc('activity_date')
            ->get();

        $totalKm = round((float) $activities->sum('distance_km'), 2);
        $totalElev = (int) round((float) $activities->sum('elevation_gain_m'));
        $totalDurationSec = (int) $activities->sum('duration_sec');
        $sessionCount = $activities->count();

        $schedules = $user->scheduledSessions()
            ->whereDate('scheduled_date', '>=', $from->toDateString())
            ->whereDate('scheduled_date', '<=', $to->toDateString())
            ->get();

        $plannedCount = $schedules->count();
        $completedCount = $schedules->where('status', 'completed')->count();
        $planAdherencePct = $plannedCount > 0
            ? (int) round(($completedCount / $plannedCount) * 100)
            : null;

        // Compute streak days
        $checkinDates = $user->dailyCheckins()->pluck('checkin_date')->map(fn ($d) => $d?->toDateString())->filter();
        $activityDates = $user->activities()->pluck('activity_date')->map(fn ($d) => $d?->toDateString())->filter();
        $activeSet = $checkinDates->merge($activityDates)->unique()->flip();
        $streak = 0;
        $cursor = now()->startOfDay();
        if (! $activeSet->has($cursor->toDateString())) {
            $cursor = $cursor->subDay();
        }
        while ($activeSet->has($cursor->toDateString())) {
            $streak++;
            $cursor = $cursor->subDay();
        }

        $analytics = $this->analytics->computeAnalytics($user);

        return response()->json([
            'period_start' => $from->toDateString(),
            'period_end' => now()->toDateString(),
            'total_distance_km' => $totalKm,
            'total_elevation_gain_m' => $totalElev,
            'total_duration_sec' => $totalDurationSec,
            'session_count' => $sessionCount,
            'streak_days' => $streak,
            'planned_sessions' => $plannedCount,
            'completed_sessions' => $completedCount,
            'plan_adherence_pct' => $planAdherencePct,
            'personal_bests' => $analytics['personal_bests'] ?? null,
            'brand' => 'lasthopes.coach',
        ]);
    }
}
