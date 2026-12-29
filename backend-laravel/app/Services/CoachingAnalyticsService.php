<?php

namespace App\Services;

use App\Models\Gear;
use App\Models\User;
use Illuminate\Support\Collection;

class CoachingAnalyticsService
{
    /**
     * Compute readiness score (0-100), zone (green/yellow/red), and short recommendation.
     *
     * @return array<string, mixed>|null
     */
    public function computeReadiness(User $user, ?string $date = null): ?array
    {
        $query = $user->dailyCheckins()->orderByDesc('checkin_date');
        $checkin = $date !== null
            ? $user->dailyCheckins()->whereDate('checkin_date', $date)->first()
            : $query->first();

        if (! $checkin) {
            return null;
        }

        $score = 60.0;

        // Sleep hours (max +20 / min -20)
        if ($checkin->sleep_hours !== null) {
            $sleep = (float) $checkin->sleep_hours;
            $score += match (true) {
                $sleep >= 7.5 => 18,
                $sleep >= 6.5 => 10,
                $sleep >= 5.5 => -5,
                default => -18,
            };
        }

        // Resting HR (baseline heuristic ~60 bpm)
        if ($checkin->resting_hr !== null) {
            $rhr = (int) $checkin->resting_hr;
            $score += match (true) {
                $rhr <= 56 => 10,
                $rhr <= 62 => 4,
                $rhr <= 70 => -6,
                default => -14,
            };
        }

        // DOMS (1-10, lower is better)
        $doms = (int) $checkin->doms_score;
        $score -= max(0, $doms - 2) * 3.0;

        // Stairs pain (1-10, lower is better, strong indicator of quad fatigue)
        $stairs = (int) $checkin->stairs_pain;
        $score -= max(0, $stairs - 2) * 3.5;

        // Energy score (1-10, higher is better)
        if ($checkin->energy_score !== null) {
            $energy = (int) $checkin->energy_score;
            $score += ($energy - 5) * 3.0;
        }

        $finalScore = (int) max(0, min(100, round($score)));

        if ($finalScore >= 75) {
            $zone = 'green';
            $recommendation = $finalScore >= 85 ? 'long_run' : 'tempo';
            $message = $recommendation === 'long_run'
                ? 'Kondisi prima, siap untuk long run atau sesi utama.'
                : 'Tubuh segar, cocok untuk tempo run atau latihan terukur.';
        } elseif ($finalScore >= 50) {
            $zone = 'yellow';
            $recommendation = $finalScore >= 60 ? 'easy' : 'recovery';
            $message = $recommendation === 'easy'
                ? 'Kondisi cukup baik, lakukan easy run Zona 2 (HR ≤ 139).'
                : 'Ada tanda lelah ringan, prioritaskan recovery run/jalan santai.';
        } else {
            $zone = 'red';
            $recommendation = 'rest';
            $message = 'Kelelahan/nyeri tinggi, disarankan istirahat penuh hari ini.';
        }

        return [
            'checkin_date' => $checkin->checkin_date?->toDateString(),
            'score' => $finalScore,
            'zone' => $zone,
            'recommendation' => $recommendation,
            'message' => $message,
        ];
    }

    /**
     * Compute cardiac drift, ACWR (7d vs 28d chronic weekly avg), and personal bests.
     *
     * @return array<string, mixed>
     */
    public function computeAnalytics(User $user): array
    {
        $now = now();
        $acuteFrom = $now->copy()->subDays(6)->startOfDay();
        $chronicFrom = $now->copy()->subDays(27)->startOfDay();

        $allRuns = $user->activities()
            ->whereIn('sport_type', ['run', 'trail_run'])
            ->orderByDesc('activity_date')
            ->get();

        // 1. Cardiac drift (avg_hr vs first_2km_avg_hr)
        $driftActivities = $allRuns
            ->filter(fn ($a) => $a->avg_hr !== null && $a->first_2km_avg_hr !== null && $a->first_2km_avg_hr > 0)
            ->take(10)
            ->map(function ($a) {
                $diff = (int) $a->avg_hr - (int) $a->first_2km_avg_hr;
                $pct = round(($diff / (int) $a->first_2km_avg_hr) * 100, 1);

                return [
                    'activity_id' => $a->id,
                    'title' => $a->title,
                    'activity_date' => $a->activity_date?->toDateString(),
                    'first_2km_avg_hr' => (int) $a->first_2km_avg_hr,
                    'avg_hr' => (int) $a->avg_hr,
                    'drift_bpm' => $diff,
                    'drift_pct' => $pct,
                ];
            })
            ->values();

        // 2. ACWR (Acute 7d vs Chronic 28d weekly average)
        $acuteKm = (float) $allRuns
            ->filter(fn ($a) => $a->activity_date && $a->activity_date->greaterThanOrEqualTo($acuteFrom))
            ->sum('distance_km');

        $chronic28dKm = (float) $allRuns
            ->filter(fn ($a) => $a->activity_date && $a->activity_date->greaterThanOrEqualTo($chronicFrom))
            ->sum('distance_km');

        $chronicWeeklyAvg = $chronic28dKm / 4.0;
        $ratio = $chronicWeeklyAvg > 0 ? round($acuteKm / $chronicWeeklyAvg, 2) : null;

        $acwrStatus = match (true) {
            $ratio === null => 'low',
            $ratio < 0.8 => 'low',
            $ratio <= 1.3 => 'optimal',
            default => 'high_risk',
        };

        // 3. Personal Bests (5K, 10K strictly for sport_type = 'run'; Longest Run across runs)
        $roadRuns = $allRuns->where('sport_type', 'run');
        $best5k = $this->findBestByMinDistance($roadRuns, 4.9);
        $best10k = $this->findBestByMinDistance($roadRuns, 9.9);
        $longestRun = $allRuns->sortByDesc('distance_km')->first();

        return [
            'cardiac_drift' => $driftActivities->all(),
            'acwr' => [
                'acute_7d_km' => round($acuteKm, 2),
                'chronic_weekly_avg_28d_km' => round($chronicWeeklyAvg, 2),
                'ratio' => $ratio,
                'status' => $acwrStatus,
            ],
            'personal_bests' => [
                'best_5k' => $best5k,
                'best_10k' => $best10k,
                'longest_run' => $longestRun ? [
                    'activity_id' => $longestRun->id,
                    'title' => $longestRun->title,
                    'activity_date' => $longestRun->activity_date?->toDateString(),
                    'distance_km' => round((float) $longestRun->distance_km, 2),
                    'duration_sec' => (int) $longestRun->duration_sec,
                    'avg_pace_sec_per_km' => $longestRun->avg_pace_sec_per_km !== null ? (int) $longestRun->avg_pace_sec_per_km : null,
                ] : null,
            ],
        ];
    }

    /**
     * Compute gear stats for all user gears.
     *
     * @return array<int, array<string, mixed>>
     */
    public function gearStats(User $user): array
    {
        return $user->gears()
            ->with(['activities:id,gear_id,distance_km,avg_pace_sec_per_km,avg_hr'])
            ->orderByRaw("CASE status WHEN 'active' THEN 1 ELSE 2 END")
            ->orderBy('id')
            ->get()
            ->map(fn (Gear $gear) => $this->formatGearStats($gear))
            ->values()
            ->all();
    }

    /**
     * @return array<string, mixed>
     */
    public function formatGearStats(Gear $gear): array
    {
        $activities = $gear->activities;
        $loggedKm = (float) $activities->sum('distance_km');
        $totalKm = round((float) $gear->initial_distance_km + $loggedKm, 2);
        $maxKm = $gear->max_distance_km !== null ? (float) $gear->max_distance_km : 600.0;

        $paceItems = $activities->whereNotNull('avg_pace_sec_per_km')->where('avg_pace_sec_per_km', '>', 0);
        $hrItems = $activities->whereNotNull('avg_hr')->where('avg_hr', '>', 0);
        $wearPct = $maxKm > 0 ? round(min(999, ($totalKm / $maxKm) * 100), 1) : 0.0;
        $isRetired = (bool) $gear->is_retired || ($gear->status === 'retired');

        return [
            'id' => $gear->id,
            'name' => $gear->name,
            'brand' => $gear->brand,
            'type' => $gear->type,
            'category' => $gear->category ?? 'road',
            'status' => $isRetired ? 'retired' : 'active',
            'is_retired' => $isRetired,
            'purchase_date' => $gear->purchase_date?->toDateString(),
            'initial_distance_km' => round((float) $gear->initial_distance_km, 2),
            'total_distance_km' => $totalKm,
            'total_km' => $totalKm,
            'max_distance_km' => $maxKm,
            'remaining_km' => round(max(0, $maxKm - $totalKm), 2),
            'usage_pct' => min(100.0, $wearPct),
            'wear_pct' => $wearPct,
            'warning' => $wearPct >= 85.0 && ! $isRetired,
            'activity_count' => $activities->count(),
            'avg_pace_sec_per_km' => $paceItems->isNotEmpty() ? (int) round((float) $paceItems->avg('avg_pace_sec_per_km')) : null,
            'avg_hr' => $hrItems->isNotEmpty() ? (int) round((float) $hrItems->avg('avg_hr')) : null,
            'notes' => $gear->notes,
        ];
    }

    /**
     * Compute race readiness score (0-100) from 30d volume adherence, +EG elevation, and days remaining.
     */
    public function computeRaceReadinessScore(User $user, ?\App\Models\TrainingGoal $goal): ?int
    {
        if (! $goal) {
            return null;
        }

        $thirtyDaysAgo = now()->subDays(29)->startOfDay();
        $recent = $user->activities()->where('activity_date', '>=', $thirtyDaysAgo)->get();
        $totalKm30d = (float) $recent->sum('distance_km');
        $totalElev30d = (float) $recent->sum('elevation_gain_m');

        $targetDist = (float) ($goal->target_distance_km ?: 21.0);
        $targetElev = (float) ($goal->target_elevation_m ?: 500.0);

        // Volume readiness: 4x race distance in 30 days = full 45 pts
        $volScore = min(45.0, ($totalKm30d / max(1.0, $targetDist * 3.0)) * 45.0);

        // Elevation readiness: 2x race +EG in 30 days = full 35 pts
        $elevScore = min(35.0, ($totalElev30d / max(100.0, $targetElev * 2.0)) * 35.0);

        // Consistency / plan adherence (20 pts)
        $schedules = $user->scheduledSessions()
            ->whereDate('scheduled_date', '>=', $thirtyDaysAgo->toDateString())
            ->whereDate('scheduled_date', '<=', now()->toDateString())
            ->get();
        $adherenceScore = $schedules->isNotEmpty()
            ? ($schedules->where('status', 'completed')->count() / $schedules->count()) * 20.0
            : 10.0;

        return (int) max(0, min(100, round($volScore + $elevScore + $adherenceScore)));
    }

    /**
     * @param  Collection<int, \App\Models\Activity>  $runs
     * @return array<string, mixed>|null
     */
    protected function findBestByMinDistance(Collection $runs, float $minKm): ?array
    {
        $best = $runs
            ->filter(fn ($a) => (float) $a->distance_km >= $minKm && $a->avg_pace_sec_per_km !== null && (int) $a->avg_pace_sec_per_km > 0)
            ->sortBy('avg_pace_sec_per_km')
            ->first();

        if (! $best) {
            return null;
        }

        return [
            'activity_id' => $best->id,
            'title' => $best->title,
            'activity_date' => $best->activity_date?->toDateString(),
            'distance_km' => round((float) $best->distance_km, 2),
            'duration_sec' => (int) $best->duration_sec,
            'avg_pace_sec_per_km' => (int) $best->avg_pace_sec_per_km,
        ];
    }
}
