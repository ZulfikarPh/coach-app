<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\DailyCheckin;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;

class HealthSyncController extends Controller
{
    public function sync(Request $request): JsonResponse
    {
        $validated = $request->validate([
            'sync_date' => ['required', 'date_format:Y-m-d'],
            'steps' => ['nullable', 'integer', 'min:0', 'max:200000'],
            'sleep_hours' => ['nullable', 'numeric', 'min:0', 'max:24'],
            'resting_hr' => ['nullable', 'integer', 'min:30', 'max:220'],
            'notes' => ['nullable', 'string', 'max:1000'],
        ]);

        $user = $request->user();
        $syncDate = $validated['sync_date'];

        $updates = [];
        if (array_key_exists('sleep_hours', $validated) && $validated['sleep_hours'] !== null) {
            $updates['sleep_hours'] = $validated['sleep_hours'];
        }
        if (array_key_exists('resting_hr', $validated) && $validated['resting_hr'] !== null) {
            $updates['resting_hr'] = $validated['resting_hr'];
        }
        if (array_key_exists('notes', $validated) && $validated['notes'] !== null && trim($validated['notes']) !== '') {
            $updates['notes'] = trim($validated['notes']);
        }

        // Use whereDate() to match SQLite values regardless of "Y-m-d" vs "Y-m-d 00:00:00"
        $checkin = DailyCheckin::where('user_id', $user->id)
            ->whereDate('checkin_date', $syncDate)
            ->first();

        if ($checkin) {
            if (! empty($updates)) {
                $checkin->fill($updates);
                $checkin->save();
            }
        } else {
            $checkin = DailyCheckin::create(array_merge([
                'user_id' => $user->id,
                'checkin_date' => $syncDate,
                'doms_score' => 1,
                'stairs_pain' => 1,
            ], $updates));
        }

        return response()->json([
            'id' => $checkin->id,
            'user_id' => $checkin->user_id,
            'checkin_date' => $checkin->checkin_date?->toDateString(),
            'doms_score' => (int) $checkin->doms_score,
            'stairs_pain' => (int) $checkin->stairs_pain,
            'sleep_hours' => $checkin->sleep_hours !== null ? (float) $checkin->sleep_hours : null,
            'energy_score' => $checkin->energy_score !== null ? (int) $checkin->energy_score : null,
            'resting_hr' => $checkin->resting_hr !== null ? (int) $checkin->resting_hr : null,
            'notes' => $checkin->notes,
            'steps' => isset($validated['steps']) ? (int) $validated['steps'] : null,
            'created_at' => $checkin->created_at?->utc()->format('Y-m-d\TH:i:s\Z'),
            'updated_at' => $checkin->updated_at?->utc()->format('Y-m-d\TH:i:s\Z'),
        ]);
    }
}
