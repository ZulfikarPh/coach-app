<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\TrainingGoal;
use App\Services\GeminiCoachService;
use App\Services\GpxParserService;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Storage;
use Illuminate\Validation\Rule;
use InvalidArgumentException;

class GoalController extends Controller
{
    public function __construct(
        protected GpxParserService $gpxParser,
        protected GeminiCoachService $coachService,
    ) {}

    public function index(Request $request): JsonResponse
    {
        $goals = $request->user()
            ->trainingGoals()
            ->with('targetGear:id,name')
            ->orderByDesc('is_primary')
            ->orderByDesc('is_active')
            ->orderBy('event_date')
            ->get()
            ->map(fn (TrainingGoal $g) => $this->formatGoal($g))
            ->values();

        return response()->json([
            'count' => $goals->count(),
            'goals' => $goals,
        ]);
    }

    public function store(Request $request): JsonResponse
    {
        $user = $request->user();

        $validated = $request->validate([
            'title' => ['required', 'string', 'max:255'],
            'sport_type' => ['nullable', 'string', 'max:50'],
            'category' => ['nullable', 'string', 'max:50'],
            'event_date' => ['nullable', 'date_format:Y-m-d'],
            'target_date' => ['nullable', 'date_format:Y-m-d'],
            'target_distance_km' => ['nullable', 'numeric', 'min:0'],
            'target_elevation_m' => ['nullable', 'integer', 'min:0'],
            'elevation_loss_m' => ['nullable', 'integer', 'min:0'],
            'max_elevation_m' => ['nullable', 'integer'],
            'min_elevation_m' => ['nullable', 'integer'],
            'max_gradient_pct' => ['nullable', 'numeric', 'min:0', 'max:100'],
            'target_duration_min' => ['nullable', 'integer', 'min:0'],
            'cut_off_time_min' => ['nullable', 'integer', 'min:0'],
            'target_pace' => ['nullable', 'string', 'max:50'],
            'terrain_type' => ['nullable', 'string', 'max:100'],
            'location' => ['nullable', 'string', 'max:255'],
            'priority' => ['nullable', 'string', Rule::in(['A', 'B', 'C', 'high', 'medium', 'low'])],
            'status' => ['nullable', 'string', Rule::in(['active', 'completed', 'archived'])],
            'is_primary' => ['nullable', 'boolean'],
            'notes' => ['nullable', 'string', 'max:2000'],
            'checkpoints_notes' => ['nullable', 'string', 'max:2000'],
            'nutrition_notes' => ['nullable', 'string', 'max:2000'],
            'target_gear_id' => ['nullable', 'integer', Rule::exists('gears', 'id')->where('user_id', $user->id)],
        ]);

        $isPrimary = (bool) ($validated['is_primary'] ?? false);
        if ($isPrimary) {
            $user->trainingGoals()->update(['is_primary' => false, 'is_active' => false]);
        }

        $category = $validated['category'] ?? $validated['sport_type'] ?? 'trail_run';
        $eventDate = $validated['event_date'] ?? $validated['target_date'] ?? null;

        $goal = $user->trainingGoals()->create([
            'title' => trim($validated['title']),
            'sport_type' => $validated['sport_type'] ?? $category,
            'category' => $category,
            'event_date' => $eventDate,
            'target_distance_km' => $validated['target_distance_km'] ?? null,
            'target_elevation_m' => $validated['target_elevation_m'] ?? null,
            'elevation_loss_m' => $validated['elevation_loss_m'] ?? null,
            'max_elevation_m' => $validated['max_elevation_m'] ?? null,
            'min_elevation_m' => $validated['min_elevation_m'] ?? null,
            'max_gradient_pct' => $validated['max_gradient_pct'] ?? null,
            'target_duration_min' => $validated['target_duration_min'] ?? null,
            'cut_off_time_min' => $validated['cut_off_time_min'] ?? null,
            'target_pace' => $validated['target_pace'] ?? null,
            'terrain_type' => $validated['terrain_type'] ?? null,
            'location' => $validated['location'] ?? null,
            'priority' => $validated['priority'] ?? 'A',
            'status' => $validated['status'] ?? 'active',
            'is_primary' => $isPrimary,
            'is_active' => $isPrimary || ($validated['status'] ?? 'active') === 'active',
            'notes' => $validated['notes'] ?? null,
            'checkpoints_notes' => $validated['checkpoints_notes'] ?? null,
            'nutrition_notes' => $validated['nutrition_notes'] ?? null,
            'target_gear_id' => $validated['target_gear_id'] ?? null,
        ]);

        $goal->load('targetGear:id,name');

        return response()->json($this->formatGoal($goal), 201);
    }

    public function update(Request $request, TrainingGoal $goal): JsonResponse
    {
        $user = $request->user();
        if ($goal->user_id !== $user->id) {
            return response()->json(['message' => 'Goal tidak ditemukan.'], 404);
        }

        $validated = $request->validate([
            'title' => ['sometimes', 'required', 'string', 'max:255'],
            'sport_type' => ['sometimes', 'string', 'max:50'],
            'category' => ['sometimes', 'string', 'max:50'],
            'event_date' => ['nullable', 'date_format:Y-m-d'],
            'target_date' => ['nullable', 'date_format:Y-m-d'],
            'target_distance_km' => ['nullable', 'numeric', 'min:0'],
            'target_elevation_m' => ['nullable', 'integer', 'min:0'],
            'elevation_loss_m' => ['nullable', 'integer', 'min:0'],
            'max_elevation_m' => ['nullable', 'integer'],
            'min_elevation_m' => ['nullable', 'integer'],
            'max_gradient_pct' => ['nullable', 'numeric', 'min:0', 'max:100'],
            'target_duration_min' => ['nullable', 'integer', 'min:0'],
            'cut_off_time_min' => ['nullable', 'integer', 'min:0'],
            'target_pace' => ['nullable', 'string', 'max:50'],
            'terrain_type' => ['nullable', 'string', 'max:100'],
            'location' => ['nullable', 'string', 'max:255'],
            'priority' => ['sometimes', 'string', Rule::in(['A', 'B', 'C', 'high', 'medium', 'low'])],
            'status' => ['sometimes', 'string', Rule::in(['active', 'completed', 'archived'])],
            'is_primary' => ['sometimes', 'boolean'],
            'notes' => ['nullable', 'string', 'max:2000'],
            'checkpoints_notes' => ['nullable', 'string', 'max:2000'],
            'nutrition_notes' => ['nullable', 'string', 'max:2000'],
            'target_gear_id' => ['nullable', 'integer', Rule::exists('gears', 'id')->where('user_id', $user->id)],
        ]);

        if (! empty($validated['is_primary'])) {
            $user->trainingGoals()->where('id', '!=', $goal->id)->update(['is_primary' => false, 'is_active' => false]);
            $validated['is_active'] = true;
        }

        if (array_key_exists('target_date', $validated) && ! array_key_exists('event_date', $validated)) {
            $validated['event_date'] = $validated['target_date'];
        }
        unset($validated['target_date']);

        if (array_key_exists('category', $validated) && ! array_key_exists('sport_type', $validated)) {
            $validated['sport_type'] = $validated['category'];
        }

        $goal->update($validated);
        $goal->load('targetGear:id,name');

        return response()->json($this->formatGoal($goal));
    }

    public function destroy(Request $request, TrainingGoal $goal): JsonResponse
    {
        if ($goal->user_id !== $request->user()->id) {
            return response()->json(['message' => 'Goal tidak ditemukan.'], 404);
        }

        if ($goal->gpx_path) {
            Storage::disk('public')->delete($goal->gpx_path);
        }

        $goal->delete();

        return response()->json(['message' => 'Goal berhasil dihapus.']);
    }

    public function activate(Request $request, TrainingGoal $goal): JsonResponse
    {
        $user = $request->user();
        if ($goal->user_id !== $user->id) {
            return response()->json(['message' => 'Goal tidak ditemukan.'], 404);
        }

        $user->trainingGoals()->update(['is_primary' => false, 'is_active' => false]);
        $goal->update([
            'is_primary' => true,
            'is_active' => true,
            'status' => 'active',
        ]);

        $goal->load('targetGear:id,name');

        return response()->json($this->formatGoal($goal->fresh(['targetGear:id,name'])));
    }

    public function uploadGpx(Request $request, TrainingGoal $goal): JsonResponse
    {
        if ($goal->user_id !== $request->user()->id) {
            return response()->json(['message' => 'Goal tidak ditemukan.'], 404);
        }

        $request->validate([
            'file' => ['required', 'file', 'max:20480'],
        ]);

        $file = $request->file('file');
        $extension = strtolower($file->getClientOriginalExtension());
        if ($extension !== 'gpx') {
            return response()->json(['message' => 'File harus berformat .gpx.'], 422);
        }

        $storedPath = $file->store('gpx/goals', 'public');
        $content = Storage::disk('public')->get($storedPath);

        if ($content === null || trim($content) === '') {
            Storage::disk('public')->delete($storedPath);

            return response()->json(['message' => 'File GPX kosong.'], 422);
        }

        try {
            $parsed = $this->gpxParser->parse($content, 30);
        } catch (InvalidArgumentException $e) {
            Storage::disk('public')->delete($storedPath);

            return response()->json(['message' => $e->getMessage()], 422);
        }

        if ($goal->gpx_path && $goal->gpx_path !== $storedPath) {
            Storage::disk('public')->delete($goal->gpx_path);
        }

        $goal->update([
            'gpx_path' => $storedPath,
            'gpx_filename' => $file->getClientOriginalName(),
            'target_distance_km' => $parsed['distance_km'],
            'target_elevation_m' => $parsed['elevation_gain_m'],
            'elevation_loss_m' => $parsed['elevation_loss_m'],
            'max_elevation_m' => $parsed['max_elevation_m'],
            'min_elevation_m' => $parsed['min_elevation_m'],
            'max_gradient_pct' => $parsed['max_gradient_pct'],
            'elevation_profile_json' => $parsed['elevation_profile'],
        ]);

        $goal->load('targetGear:id,name');

        return response()->json([
            'message' => 'GPX rute goal berhasil diparsing.',
            'gpx_summary' => $parsed,
            'goal' => $this->formatGoal($goal->fresh(['targetGear:id,name'])),
        ]);
    }

    public function downloadGpx(Request $request, TrainingGoal $goal)
    {
        if ($goal->user_id !== $request->user()->id) {
            abort(403, 'Akses ditolak.');
        }
        if (!$goal->gpx_path || !Storage::disk('public')->exists($goal->gpx_path)) {
            return response()->json(['message' => 'File GPX belum tersedia di server.'], 404);
        }
        $content = Storage::disk('public')->get($goal->gpx_path);
        $filename = $goal->gpx_filename ?: 'goal_route.gpx';
        return response($content, 200, [
            'Content-Type' => 'application/gpx+xml; charset=UTF-8',
            'Content-Disposition' => 'attachment; filename="' . addslashes($filename) . '"',
        ]);
    }

    public function racePlan(Request $request, TrainingGoal $goal): JsonResponse
    {
        if ($goal->user_id !== $request->user()->id) {
            return response()->json(['message' => 'Goal tidak ditemukan.'], 404);
        }

        $plan = $this->coachService->generateRacePlan($request->user(), $goal);

        return response()->json($plan);
    }

    /**
     * @return array<string, mixed>
     */
    public function formatGoal(TrainingGoal $g): array
    {
        return [
            'id' => $g->id,
            'title' => $g->title,
            'sport_type' => $g->sport_type,
            'category' => $g->category ?? $g->sport_type,
            'event_date' => $g->event_date?->toDateString(),
            'target_date' => $g->event_date?->toDateString(),
            'target_distance_km' => $g->target_distance_km !== null ? (float) $g->target_distance_km : null,
            'target_elevation_m' => $g->target_elevation_m !== null ? (int) $g->target_elevation_m : null,
            'elevation_loss_m' => $g->elevation_loss_m !== null ? (int) $g->elevation_loss_m : null,
            'max_elevation_m' => $g->max_elevation_m !== null ? (int) $g->max_elevation_m : null,
            'min_elevation_m' => $g->min_elevation_m !== null ? (int) $g->min_elevation_m : null,
            'max_gradient_pct' => $g->max_gradient_pct !== null ? (float) $g->max_gradient_pct : null,
            'elevation_profile' => $g->elevation_profile_json ?? [],
            'target_duration_min' => $g->target_duration_min !== null ? (int) $g->target_duration_min : null,
            'cut_off_time_min' => $g->cut_off_time_min !== null ? (int) $g->cut_off_time_min : null,
            'target_pace' => $g->target_pace,
            'terrain_type' => $g->terrain_type,
            'location' => $g->location,
            'gpx_path' => $g->gpx_path,
            'gpx_filename' => $g->gpx_filename,
            'priority' => $g->priority,
            'status' => $g->status ?? 'active',
            'is_active' => (bool) $g->is_active,
            'is_primary' => (bool) $g->is_primary,
            'notes' => $g->notes,
            'checkpoints_notes' => $g->checkpoints_notes,
            'nutrition_notes' => $g->nutrition_notes,
            'target_gear_id' => $g->target_gear_id,
            'target_gear_name' => $g->relationLoaded('targetGear') ? $g->targetGear?->name : null,
            'days_remaining' => $g->days_remaining,
            'training_phase' => $g->training_phase,
        ];
    }
}
