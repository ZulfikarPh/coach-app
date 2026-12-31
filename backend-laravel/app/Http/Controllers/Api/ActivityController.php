<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Activity;
use App\Services\ActivityImportService;
use App\Services\CoachingAnalyticsService;
use App\Services\GeminiCoachService;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Validation\Rule;
use InvalidArgumentException;

class ActivityController extends Controller
{
    public function __construct(
        protected ActivityImportService $importService,
        protected CoachingAnalyticsService $analytics,
        protected GeminiCoachService $coachService,
    ) {}

    public function index(Request $request): JsonResponse
    {
        $user = $request->user();
        $prIds = $this->getPrActivityIds($user);

        $activities = $user
            ->activities()
            ->with(['gear:id,name', 'matchedSchedule'])
            ->orderByDesc('activity_date')
            ->limit(50)
            ->get()
            ->map(fn (Activity $activity) => $this->formatActivity($activity, in_array($activity->id, $prIds, true)))
            ->values();

        return response()->json([
            'count' => $activities->count(),
            'activities' => $activities,
        ]);
    }

    public function show(Request $request, Activity $activity): JsonResponse
    {
        $user = $request->user();
        if ($activity->user_id !== $user->id) {
            return response()->json(['message' => 'Aktivitas tidak ditemukan.'], 404);
        }

        $activity->load(['gear:id,name', 'matchedSchedule']);
        $prIds = $this->getPrActivityIds($user);

        return response()->json($this->formatActivity($activity, in_array($activity->id, $prIds, true)));
    }

    public function import(Request $request): JsonResponse
    {
        $user = $request->user();

        $validated = $request->validate([
            'file' => ['required', 'file', 'max:10240'],
            'sport_type' => [
                'nullable',
                'string',
                Rule::in(['run', 'trail_run', 'hike', 'futsal', 'cycling', 'strength', 'walk', 'swim']),
            ],
            'gear_id' => [
                'nullable',
                'integer',
                Rule::exists('gears', 'id')->where('user_id', $user->id),
            ],
            'scheduled_session_id' => [
                'nullable',
                'integer',
                Rule::exists('scheduled_sessions', 'id')->where('user_id', $user->id),
            ],
            'title' => ['nullable', 'string', 'max:255'],
            'notes' => ['nullable', 'string'],
        ]);

        try {
            $result = $this->importService->import(
                $user,
                $request->file('file'),
                $validated,
            );
        } catch (InvalidArgumentException $e) {
            return response()->json([
                'message' => $e->getMessage(),
            ], 422);
        }

        return response()->json($result, 201);
    }

    public function update(Request $request, Activity $activity): JsonResponse
    {
        $user = $request->user();
        if ($activity->user_id !== $user->id) {
            return response()->json(['message' => 'Aktivitas tidak ditemukan.'], 404);
        }

        $validated = $request->validate([
            'title' => ['sometimes', 'required', 'string', 'max:255'],
            'sport_type' => [
                'sometimes',
                'string',
                Rule::in(['run', 'trail_run', 'hike', 'cycling', 'walk', 'swim', 'strength', 'futsal']),
            ],
            'activity_date' => ['sometimes', 'date'],
            'distance_km' => ['sometimes', 'numeric', 'min:0'],
            'duration_sec' => ['sometimes', 'integer', 'min:0'],
            'elevation_gain_m' => ['nullable', 'numeric', 'min:0'],
            'avg_hr' => ['nullable', 'integer', 'min:30', 'max:250'],
            'max_hr' => ['nullable', 'integer', 'min:30', 'max:250'],
            'calories' => ['nullable', 'integer', 'min:0'],
            'rpe' => ['nullable', 'integer', 'min:1', 'max:10'],
            'gear_id' => [
                'nullable',
                'integer',
                Rule::exists('gears', 'id')->where('user_id', $user->id),
            ],
            'notes' => ['nullable', 'string', 'max:2000'],
            'debrief_notes' => ['nullable', 'string', 'max:2000'],
        ]);

        $activity->fill($validated);

        $distanceKm = (float) $activity->distance_km;
        $durationSec = (int) $activity->duration_sec;
        $activity->avg_pace_sec_per_km = ($distanceKm > 0 && $durationSec > 0)
            ? (int) round($durationSec / $distanceKm)
            : null;

        $activity->save();
        $activity->load(['gear:id,name', 'matchedSchedule']);
        $prIds = $this->getPrActivityIds($user);

        return response()->json($this->formatActivity($activity, in_array($activity->id, $prIds, true)));
    }

    public function debrief(Request $request, Activity $activity): JsonResponse
    {
        $user = $request->user();
        if ($activity->user_id !== $user->id) {
            return response()->json(['message' => 'Aktivitas tidak ditemukan.'], 404);
        }

        $validated = $request->validate([
            'rpe' => ['nullable', 'integer', 'min:1', 'max:10'],
            'debrief_notes' => ['required', 'string', 'max:2000'],
        ]);

        $rpe = $validated['rpe'] ?? $activity->rpe;
        $summary = $this->coachService->debriefActivity($user, $activity, $rpe, $validated['debrief_notes']);

        $activity->update([
            'rpe' => $rpe,
            'debrief_notes' => trim($validated['debrief_notes']),
            'debrief_ai_summary' => $summary,
        ]);

        $activity->load(['gear:id,name', 'matchedSchedule']);
        $prIds = $this->getPrActivityIds($user);

        return response()->json([
            'debrief_ai_summary' => $summary,
            'is_pr' => in_array($activity->id, $prIds, true),
            'activity' => $this->formatActivity($activity, in_array($activity->id, $prIds, true)),
        ]);
    }

    /**
     * Strict PR detection: only true when an activity is strictly the fastest
     * in its distance bucket AND there is at least 1 other comparable activity.
     *
     * @return array<int, int>
     */
    protected function getPrActivityIds($user): array
    {
        $buckets = [
            '5k' => [4.8, 5.5],
            '10k' => [9.8, 10.8],
            '21k' => [20.5, 22.0],
            '42k' => [41.5, 43.5],
        ];

        $runs = $user->activities()
            ->where('sport_type', 'run')
            ->whereNotNull('avg_pace_sec_per_km')
            ->where('avg_pace_sec_per_km', '>', 0)
            ->get(['id', 'distance_km', 'duration_sec', 'avg_pace_sec_per_km']);

        $prIds = [];

        foreach ($buckets as [$minKm, $maxKm]) {
            $inBucket = $runs->filter(
                fn ($a) => (float) $a->distance_km >= $minKm && (float) $a->distance_km <= $maxKm
            );

            // Require at least 1 other activity in the same bucket to break a record
            if ($inBucket->count() < 2) {
                continue;
            }

            $sorted = $inBucket->sortBy([
                ['avg_pace_sec_per_km', 'asc'],
                ['duration_sec', 'asc'],
            ])->values();

            $best = $sorted->first();
            $second = $sorted->get(1);

            if ($best && $second && (int) $best->avg_pace_sec_per_km < (int) $second->avg_pace_sec_per_km) {
                $prIds[] = (int) $best->id;
            }
        }

        return array_values(array_unique($prIds));
    }

    /**
     * @return array<string, mixed>
     */

    /**
     * @return array<int, array{lat: float, lon: float, ele: float|null}>
     */
    protected function extractRoutePoints(Activity $activity, int $maxPoints = 100): array
    {
        if ($activity->source !== "gpx" || empty($activity->raw_file_path)) {
            return [];
        }

        $disk = null;
        if (\Illuminate\Support\Facades\Storage::disk("local")->exists($activity->raw_file_path)) {
            $disk = "local";
        } elseif (\Illuminate\Support\Facades\Storage::disk("public")->exists($activity->raw_file_path)) {
            $disk = "public";
        } else {
            return [];
        }

        $xmlContent = \Illuminate\Support\Facades\Storage::disk($disk)->get($activity->raw_file_path);
        if (!$xmlContent) {
            return [];
        }

        $prevUseErrors = libxml_use_internal_errors(true);
        $xml = simplexml_load_string($xmlContent);
        libxml_clear_errors();
        libxml_use_internal_errors($prevUseErrors);

        if ($xml === false) {
            return [];
        }

        $pts = [];
        $nodes = $xml->xpath("//*[local-name()=\"trkpt\"]") ?: [];
        if (empty($nodes)) {
            $nodes = $xml->xpath("//*[local-name()=\"rtept\"]") ?: [];
        }

        foreach ($nodes as $node) {
            $attrs = $node->attributes();
            if (!isset($attrs["lat"], $attrs["lon"])) {
                continue;
            }
            $lat = (float) $attrs["lat"];
            $lon = (float) $attrs["lon"];
            $eleNodes = $node->xpath("./*[local-name()=\"ele\"]");
            $ele = !empty($eleNodes) ? round((float) $eleNodes[0], 1) : null;
            $pts[] = [
                "lat" => round($lat, 6),
                "lon" => round($lon, 6),
                "ele" => $ele,
            ];
        }

        $count = count($pts);
        if ($count <= $maxPoints || $maxPoints < 2) {
            return $pts;
        }

        $sampled = [];
        $step = ($count - 1) / ($maxPoints - 1);
        for ($i = 0; $i < $maxPoints; $i++) {
            $idx = (int) round($i * $step);
            $sampled[] = $pts[min($idx, $count - 1)];
        }
        return $sampled;
    }

    protected function formatActivity(Activity $activity, bool $isPr): array
    {
        $first2kmHr = $activity->first_2km_avg_hr !== null ? (int) $activity->first_2km_avg_hr : null;
        $matched = $activity->relationLoaded('matchedSchedule') ? $activity->matchedSchedule : null;

        $targetVsActual = $matched ? [
            'schedule_id' => $matched->id,
            'schedule_title' => $matched->title,
            'target_distance_km' => $matched->target_distance_km !== null ? (float) $matched->target_distance_km : null,
            'actual_distance_km' => round((float) $activity->distance_km, 2),
            'distance_diff_km' => $matched->target_distance_km !== null
                ? round((float) $activity->distance_km - (float) $matched->target_distance_km, 2)
                : null,
            'target_duration_min' => $matched->target_duration_min !== null ? (int) $matched->target_duration_min : null,
            'actual_duration_min' => $activity->duration_sec > 0 ? (int) round($activity->duration_sec / 60) : 0,
            'target_hr_max' => $matched->target_hr_max !== null ? (int) $matched->target_hr_max : null,
            'actual_avg_hr' => $activity->avg_hr !== null ? (int) $activity->avg_hr : null,
        ] : null;

        return [
            'id' => $activity->id,
            'title' => $activity->title,
            'sport_type' => $activity->sport_type,
            'activity_date' => $activity->activity_date?->utc()->format('Y-m-d\TH:i:s\Z'),
            'distance_km' => round((float) $activity->distance_km, 2),
            'duration_sec' => (int) $activity->duration_sec,
            'avg_pace_sec_per_km' => $activity->avg_pace_sec_per_km !== null ? (int) $activity->avg_pace_sec_per_km : null,
            'elevation_gain_m' => $activity->elevation_gain_m !== null ? round((float) $activity->elevation_gain_m, 1) : null,
            'avg_hr' => $activity->avg_hr !== null ? (int) $activity->avg_hr : null,
            'max_hr' => $activity->max_hr !== null ? (int) $activity->max_hr : null,
            'first_2km_avg_hr' => $first2kmHr,
            'calories' => $activity->calories !== null ? (int) $activity->calories : null,
            'rpe' => $activity->rpe !== null ? (int) $activity->rpe : null,
            'fast_start_warning' => $first2kmHr !== null && $first2kmHr > ActivityImportService::FAST_START_HR_THRESHOLD,
            'splits_json' => $activity->splits_json ?? [],
            'route_points' => $this->extractRoutePoints($activity),
            'hr_zone_breakdown' => $activity->hr_zone_breakdown ?? [],
            'notes' => $activity->notes,
            'debrief_notes' => $activity->debrief_notes,
            'debrief_ai_summary' => $activity->debrief_ai_summary,
            'matched_schedule_id' => $activity->matched_schedule_id,
            'target_vs_actual' => $targetVsActual,
            'is_pr' => $isPr,
            'gear' => $activity->gear ? [
                'id' => $activity->gear->id,
                'name' => $activity->gear->name,
            ] : null,
        ];
    }
}
