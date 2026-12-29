<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\CoachMessage;
use App\Models\ScheduledSession;
use App\Services\GeminiCoachService;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Validation\Rule;
use RuntimeException;

class CoachController extends Controller
{
    public function __construct(
        protected GeminiCoachService $coachService,
    ) {}

    public function evaluate(Request $request): JsonResponse
    {
        $validated = $request->validate([
            'context_note' => ['nullable', 'string', 'max:1000'],
        ]);

        try {
            $result = $this->coachService->evaluate($request->user(), $validated);
        } catch (RuntimeException $e) {
            $status = $e->getCode();
            $httpStatus = ($status >= 400 && $status < 600) ? $status : 500;

            return response()->json([
                'message' => $e->getMessage(),
            ], $httpStatus);
        }

        return response()->json($result);
    }

    public function generateWeekly(Request $request): JsonResponse
    {
        $validated = $request->validate([
            'start_date' => ['nullable', 'date_format:Y-m-d'],
            'context_note' => ['nullable', 'string', 'max:1000'],
        ]);

        try {
            $result = $this->coachService->generateWeeklyPlan(
                $request->user(),
                $validated['start_date'] ?? null,
                $validated['context_note'] ?? null,
            );
        } catch (RuntimeException $e) {
            $status = $e->getCode();
            $httpStatus = ($status >= 400 && $status < 600) ? $status : 500;

            return response()->json([
                'message' => $e->getMessage(),
            ], $httpStatus);
        }

        return response()->json($result);
    }

    public function apply(Request $request): JsonResponse
    {
        $user = $request->user();

        $validated = $request->validate([
            'schedule_adjustments' => ['required', 'array', 'min:1'],
            'schedule_adjustments.*.session_id' => [
                'required',
                'integer',
                Rule::exists('scheduled_sessions', 'id')->where('user_id', $user->id),
            ],
            'schedule_adjustments.*.action' => ['required', 'string', Rule::in(['keep', 'modify', 'skip'])],
            'schedule_adjustments.*.new_title' => ['nullable', 'string', 'max:255'],
            'schedule_adjustments.*.new_target_distance_km' => ['nullable', 'numeric', 'min:0'],
            'schedule_adjustments.*.new_target_hr_max' => ['nullable', 'integer', 'min:30', 'max:250'],
            'schedule_adjustments.*.reason' => ['nullable', 'string', 'max:1000'],
        ]);

        $updatedSessions = [];

        foreach ($validated['schedule_adjustments'] as $adj) {
            $session = ScheduledSession::where('user_id', $user->id)
                ->findOrFail($adj['session_id']);

            $updates = [];
            $reason = isset($adj['reason']) && trim($adj['reason']) !== ''
                ? trim($adj['reason'])
                : null;

            switch ($adj['action']) {
                case 'modify':
                    if (! empty($adj['new_title'])) {
                        $updates['title'] = trim($adj['new_title']);
                    }
                    if (array_key_exists('new_target_distance_km', $adj) && $adj['new_target_distance_km'] !== null) {
                        $updates['target_distance_km'] = $adj['new_target_distance_km'];
                    }
                    if (array_key_exists('new_target_hr_max', $adj) && $adj['new_target_hr_max'] !== null) {
                        $updates['target_hr_max'] = $adj['new_target_hr_max'];
                    }
                    if ($reason !== null) {
                        $updates['coach_note'] = $reason;
                    }
                    $updates['status'] = 'modified';
                    break;

                case 'skip':
                    $updates['status'] = 'skipped';
                    if ($reason !== null) {
                        $updates['coach_note'] = $reason;
                    }
                    break;

                case 'keep':
                    if ($reason !== null) {
                        $updates['coach_note'] = $reason;
                    }
                    break;
            }

            if (! empty($updates)) {
                $session->update($updates);
                $session->refresh();
            }

            $updatedSessions[] = [
                'id' => $session->id,
                'scheduled_date' => $session->scheduled_date?->toDateString(),
                'sport_type' => $session->sport_type,
                'title' => $session->title,
                'target_distance_km' => $session->target_distance_km !== null ? (float) $session->target_distance_km : null,
                'target_duration_min' => $session->target_duration_min !== null ? (int) $session->target_duration_min : null,
                'target_hr_max' => $session->target_hr_max !== null ? (int) $session->target_hr_max : null,
                'status' => $session->status,
                'coach_note' => $session->coach_note,
            ];
        }

        return response()->json([
            'updated_count' => count($updatedSessions),
            'sessions' => $updatedSessions,
        ]);
    }

    public function messages(Request $request): JsonResponse
    {
        $messages = CoachMessage::where('user_id', $request->user()->id)
            ->orderByDesc('id')
            ->limit(40)
            ->get()
            ->reverse()
            ->map(fn (CoachMessage $m) => $this->formatMessage($m))
            ->values();

        return response()->json([
            'count' => $messages->count(),
            'messages' => $messages,
        ]);
    }

    public function chat(Request $request): JsonResponse
    {
        $validated = $request->validate([
            'message' => ['required', 'string', 'max:2000'],
            'mode' => ['nullable', 'string', Rule::in(['chat', 'debrief', 'weekly_review', 'pain_check', 'plan_adjust'])],
        ]);

        $user = $request->user();
        $mode = $validated['mode'] ?? 'chat';
        $text = trim($validated['message']);

        $userMsg = CoachMessage::create([
            'user_id' => $user->id,
            'role' => 'user',
            'mode' => $mode,
            'content' => $text,
        ]);

        $result = $this->coachService->chat($user, $text, $mode);

        $coachMsg = CoachMessage::create([
            'user_id' => $user->id,
            'role' => 'coach',
            'mode' => $mode,
            'content' => $result['reply'],
            'log_line' => $result['log_line'],
            'metadata' => $result['metadata'],
        ]);

        return response()->json([
            'user_message' => $this->formatMessage($userMsg),
            'coach_message' => $this->formatMessage($coachMsg),
            'log_line' => $result['log_line'],
            'action_suggestion' => $result['action_suggestion'],
            'action_schedule' => $result['action_schedule'] ?? null,
        ]);
    }

    public function resetChat(Request $request): JsonResponse
    {
        $deleted = CoachMessage::where('user_id', $request->user()->id)->delete();

        return response()->json([
            'message' => 'Riwayat chat berhasil direset.',
            'deleted_count' => $deleted,
        ]);
    }

    /**
     * @return array<string, mixed>
     */
    protected function formatMessage(CoachMessage $m): array
    {
        return [
            'id' => $m->id,
            'role' => $m->role,
            'mode' => $m->mode,
            'content' => $m->content,
            'log_line' => $m->log_line,
            'metadata' => $m->metadata,
            'created_at' => $m->created_at?->utc()->format('Y-m-d\TH:i:s\Z'),
        ];
    }
}
