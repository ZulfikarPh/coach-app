<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\ScheduledSession;
use App\Services\GpxParserService;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Storage;
use Illuminate\Validation\Rule;
use InvalidArgumentException;

class ScheduleController extends Controller
{
    public function __construct(
        protected GpxParserService $gpxParser,
    ) {}

    public function index(Request $request): JsonResponse
    {
        $query = $request->user()
            ->scheduledSessions()
            ->with('gear:id,name')
            ->orderBy('scheduled_date');

        $month = $request->query('month');
        if (is_string($month) && preg_match('/^\d{4}-\d{2}$/', $month)) {
            $start = \Carbon\Carbon::createFromFormat('Y-m', $month)->startOfMonth()->toDateString();
            $end = \Carbon\Carbon::createFromFormat('Y-m', $month)->endOfMonth()->toDateString();
            $query->whereDate('scheduled_date', '>=', $start)
                ->whereDate('scheduled_date', '<=', $end);
        } else {
            $query->limit(30);
        }

        $sessions = $query->get()
            ->map(fn (ScheduledSession $s) => $this->formatSession($s))
            ->values();

        return response()->json([
            'count' => $sessions->count(),
            'month' => is_string($month) ? $month : null,
            'sessions' => $sessions,
        ]);
    }

    public function store(Request $request): JsonResponse
    {
        $user = $request->user();

        $validated = $request->validate([
            'date' => ['nullable', 'date_format:Y-m-d'],
            'scheduled_date' => ['nullable', 'date_format:Y-m-d'],
            'title' => ['required', 'string', 'max:255'],
            'sport_type' => ['required', 'string', Rule::in(['run', 'trail_run', 'hike', 'cycling', 'walk', 'swim', 'strength', 'futsal', 'rest'])],
            'target_distance_km' => ['nullable', 'numeric', 'min:0'],
            'target_elevation_m' => ['nullable', 'integer', 'min:0'],
            'target_pace' => ['nullable', 'string', 'max:50'],
            'target_duration_min' => ['nullable', 'integer', 'min:0'],
            'target_hr_max' => ['nullable', 'integer', 'min:30', 'max:250'],
            'target_rpe' => ['nullable', 'integer', 'min:1', 'max:10'],
            'intensity' => ['nullable', 'string', 'max:100'],
            'status' => ['nullable', 'string', Rule::in(['planned', 'scheduled', 'completed', 'skipped', 'modified'])],
            'notes' => ['nullable', 'string', 'max:1000'],
            'coach_note' => ['nullable', 'string', 'max:1000'],
            'rationale' => ['nullable', 'string', 'max:500'],
            'workout_steps' => ['nullable', 'array'],
            'nutrition_cue' => ['nullable', 'string', 'max:255'],
            'gear_id' => ['nullable', 'integer', Rule::exists('gears', 'id')->where('user_id', $user->id)],
        ]);

        $scheduledDate = $validated['scheduled_date'] ?? $validated['date'] ?? now()->toDateString();

        $activeGoal = $user->trainingGoals()->where(function ($q) {
            $q->where('is_primary', true)->orWhere('is_active', true);
        })->orderByDesc('is_primary')->first();

        $noteParts = array_filter([
            $validated['intensity'] ?? null ? 'Intensitas: '.$validated['intensity'] : null,
            $validated['coach_note'] ?? $validated['notes'] ?? null,
        ]);

        $attributes = [
            'training_goal_id' => $activeGoal?->id,
            'title' => trim($validated['title']),
            'sport_type' => $validated['sport_type'],
            'target_distance_km' => $validated['target_distance_km'] ?? null,
            'target_elevation_m' => $validated['target_elevation_m'] ?? null,
            'target_pace' => $validated['target_pace'] ?? null,
            'target_duration_min' => $validated['target_duration_min'] ?? null,
            'target_hr_max' => $validated['target_hr_max'] ?? null,
            'target_rpe' => $validated['target_rpe'] ?? null,
            'status' => $validated['status'] ?? 'planned',
            'coach_note' => ! empty($noteParts) ? implode(' · ', $noteParts) : null,
            'rationale' => $validated['rationale'] ?? null,
            'workout_steps' => $validated['workout_steps'] ?? null,
            'nutrition_cue' => $validated['nutrition_cue'] ?? null,
            'gear_id' => $validated['gear_id'] ?? null,
        ];

        // Use whereDate() to prevent duplicate schedules per (user_id, scheduled_date) in SQLite
        $session = ScheduledSession::where('user_id', $user->id)
            ->whereDate('scheduled_date', $scheduledDate)
            ->first();

        if ($session) {
            $session->fill($attributes);
            $session->save();
            $status = 200;
        } else {
            $session = ScheduledSession::create(array_merge([
                'user_id' => $user->id,
                'scheduled_date' => $scheduledDate,
            ], $attributes));
            $status = 201;
        }

        $session->load('gear:id,name');

        return response()->json($this->formatSession($session), $status);
    }

    public function update(Request $request, ScheduledSession $schedule): JsonResponse
    {
        $user = $request->user();
        if ($schedule->user_id !== $user->id) {
            return response()->json(['message' => 'Jadwal tidak ditemukan.'], 404);
        }

        $validated = $request->validate([
            'date' => ['sometimes', 'date_format:Y-m-d'],
            'scheduled_date' => ['sometimes', 'date_format:Y-m-d'],
            'title' => ['sometimes', 'required', 'string', 'max:255'],
            'sport_type' => ['sometimes', 'string', Rule::in(['run', 'trail_run', 'hike', 'cycling', 'walk', 'swim', 'strength', 'futsal', 'rest'])],
            'target_distance_km' => ['nullable', 'numeric', 'min:0'],
            'target_elevation_m' => ['nullable', 'integer', 'min:0'],
            'target_pace' => ['nullable', 'string', 'max:50'],
            'target_duration_min' => ['nullable', 'integer', 'min:0'],
            'target_hr_max' => ['nullable', 'integer', 'min:30', 'max:250'],
            'target_rpe' => ['nullable', 'integer', 'min:1', 'max:10'],
            'intensity' => ['nullable', 'string', 'max:100'],
            'status' => ['sometimes', 'string', Rule::in(['planned', 'scheduled', 'completed', 'skipped', 'modified'])],
            'notes' => ['nullable', 'string', 'max:1000'],
            'coach_note' => ['nullable', 'string', 'max:1000'],
            'rationale' => ['nullable', 'string', 'max:500'],
            'workout_steps' => ['nullable', 'array'],
            'nutrition_cue' => ['nullable', 'string', 'max:255'],
            'gear_id' => ['nullable', 'integer', Rule::exists('gears', 'id')->where('user_id', $user->id)],
        ]);

        $newDate = $validated['scheduled_date'] ?? $validated['date'] ?? null;
        if ($newDate !== null) {
            $conflict = ScheduledSession::where('user_id', $user->id)
                ->whereDate('scheduled_date', $newDate)
                ->where('id', '!=', $schedule->id)
                ->exists();
            if ($conflict) {
                return response()->json([
                    'message' => "Sudah ada jadwal lain di tanggal {$newDate}.",
                ], 422);
            }
            $schedule->scheduled_date = $newDate;
        }

        foreach ([
            'title', 'sport_type', 'target_distance_km', 'target_elevation_m',
            'target_pace', 'target_duration_min', 'target_hr_max', 'target_rpe',
            'status', 'rationale', 'workout_steps', 'nutrition_cue', 'gear_id',
        ] as $field) {
            if (array_key_exists($field, $validated)) {
                $schedule->{$field} = $validated[$field];
            }
        }

        if (array_key_exists('coach_note', $validated) || array_key_exists('notes', $validated) || array_key_exists('intensity', $validated)) {
            $noteParts = array_filter([
                $validated['intensity'] ?? null ? 'Intensitas: '.$validated['intensity'] : null,
                $validated['coach_note'] ?? $validated['notes'] ?? null,
            ]);
            $schedule->coach_note = ! empty($noteParts) ? implode(' · ', $noteParts) : null;
        }

        $schedule->save();
        $schedule->load('gear:id,name');

        return response()->json($this->formatSession($schedule));
    }

    public function updateStatus(Request $request, ScheduledSession $schedule): JsonResponse
    {
        if ($schedule->user_id !== $request->user()->id) {
            return response()->json(['message' => 'Jadwal tidak ditemukan.'], 404);
        }

        $validated = $request->validate([
            'status' => ['required', 'string', Rule::in(['planned', 'completed', 'skipped'])],
        ]);

        $schedule->status = $validated['status'];
        $schedule->save();
        $schedule->load('gear:id,name');

        return response()->json($this->formatSession($schedule));
    }

    public function uploadGpx(Request $request, ScheduledSession $schedule): JsonResponse
    {
        if ($schedule->user_id !== $request->user()->id) {
            return response()->json(['message' => 'Jadwal tidak ditemukan.'], 404);
        }

        $request->validate([
            'file' => ['required', 'file', 'max:20480'],
        ]);

        $file = $request->file('file');
        if (strtolower($file->getClientOriginalExtension()) !== 'gpx') {
            return response()->json(['message' => 'File harus berformat .gpx.'], 422);
        }

        $storedPath = $file->store('gpx/schedules', 'public');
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

        if ($schedule->gpx_path && $schedule->gpx_path !== $storedPath) {
            Storage::disk('public')->delete($schedule->gpx_path);
        }

        $schedule->update([
            'gpx_path' => $storedPath,
            'gpx_filename' => $file->getClientOriginalName(),
            'target_distance_km' => $parsed['distance_km'],
            'target_elevation_m' => $parsed['elevation_gain_m'],
        ]);

        $schedule->load('gear:id,name');

        return response()->json([
            'message' => 'GPX rute jadwal berhasil diparsing.',
            'gpx_summary' => $parsed,
            'session' => $this->formatSession($schedule->fresh(['gear:id,name'])),
        ]);
    }

    public function destroy(Request $request, ScheduledSession $schedule): JsonResponse
    {
        if ($schedule->user_id !== $request->user()->id) {
            return response()->json(['message' => 'Jadwal tidak ditemukan.'], 404);
        }

        if ($schedule->gpx_path) {
            Storage::disk('public')->delete($schedule->gpx_path);
        }

        $schedule->delete();

        return response()->json(['message' => 'Jadwal berhasil dihapus.']);
    }

    /**
     * @return array<string, mixed>
     */
    protected function formatSession(ScheduledSession $session): array
    {
        return [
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
            'gear_name' => $session->relationLoaded('gear') ? $session->gear?->name : null,
            'gpx_path' => $session->gpx_path,
            'gpx_filename' => $session->gpx_filename,
        ];
    }
}
