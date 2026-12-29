<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\DailyCheckin;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;

class CheckinController extends Controller
{
    public function store(Request $request): JsonResponse
    {
        $validated = $request->validate([
            'checkin_date' => ['nullable', 'date_format:Y-m-d'],
            'doms_score' => ['required', 'integer', 'min:1', 'max:10'],
            'stairs_pain' => ['required', 'integer', 'min:1', 'max:10'],
            'sleep_hours' => ['nullable', 'numeric', 'min:0', 'max:24'],
            'energy_score' => ['nullable', 'integer', 'min:1', 'max:10'],
            'resting_hr' => ['nullable', 'integer', 'min:30', 'max:220'],
            'pain_areas' => ['nullable', 'array'],
            'pain_areas.*' => ['string', 'max:50'],
            'pain_notes' => ['nullable', 'string', 'max:1000'],
            'notes' => ['nullable', 'string'],
        ]);

        $user = $request->user();
        $checkinDate = $validated['checkin_date'] ?? now()->toDateString();

        $attributes = [
            'doms_score' => $validated['doms_score'],
            'stairs_pain' => $validated['stairs_pain'],
            'sleep_hours' => $validated['sleep_hours'] ?? null,
            'energy_score' => $validated['energy_score'] ?? null,
            'resting_hr' => $validated['resting_hr'] ?? null,
            'pain_areas' => $validated['pain_areas'] ?? null,
            'pain_notes' => $validated['pain_notes'] ?? null,
            'notes' => $validated['notes'] ?? null,
        ];

        // Use whereDate() to match SQLite values regardless of "Y-m-d" vs "Y-m-d 00:00:00"
        $checkin = DailyCheckin::where('user_id', $user->id)
            ->whereDate('checkin_date', $checkinDate)
            ->first();

        if ($checkin) {
            $checkin->fill($attributes);
            $checkin->save();
        } else {
            $checkin = DailyCheckin::create(array_merge([
                'user_id' => $user->id,
                'checkin_date' => $checkinDate,
            ], $attributes));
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
            'pain_areas' => $checkin->pain_areas ?? [],
            'pain_notes' => $checkin->pain_notes,
            'notes' => $checkin->notes,
            'created_at' => $checkin->created_at?->utc()->format('Y-m-d\TH:i:s\Z'),
            'updated_at' => $checkin->updated_at?->utc()->format('Y-m-d\TH:i:s\Z'),
        ], 201);
    }
}
