<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\AthleteProfile;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;

class AthleteProfileController extends Controller
{
    public function show(Request $request): JsonResponse
    {
        $user = $request->user();
        $profile = $user->athleteProfile()->firstOrCreate(
            ['user_id' => $user->id],
            [
                'weekly_days_available' => 5,
                'experience_level' => 'intermediate',
            ]
        );

        return response()->json([
            'user' => [
                'id' => $user->id,
                'name' => $user->name,
                'email' => $user->email,
            ],
            'profile' => $this->formatProfile($profile),
        ]);
    }

    public function update(Request $request): JsonResponse
    {
        $validated = $request->validate([
            'name' => ['sometimes', 'string', 'max:100'],
            'sex' => ['nullable', 'in:male,female'],
            'birth_date' => ['nullable', 'date', 'before:today'],
            'height_cm' => ['nullable', 'integer', 'min:100', 'max:250'],
            'weight_kg' => ['nullable', 'numeric', 'min:25', 'max:250'],
            'max_hr' => ['nullable', 'integer', 'min:120', 'max:230'],
            'resting_hr_baseline' => ['nullable', 'integer', 'min:30', 'max:120'],
            'z2_hr_max' => ['nullable', 'integer', 'min:90', 'max:200'],
            'weekly_days_available' => ['nullable', 'integer', 'min:1', 'max:7'],
            'experience_level' => ['nullable', 'in:beginner,intermediate,advanced'],
            'injury_history' => ['nullable', 'string', 'max:1000'],
            'dietary_prefs' => ['nullable', 'string', 'max:500'],
            'equipment_access' => ['nullable', 'string', 'max:500'],
            'coach_notes' => ['nullable', 'string', 'max:1000'],
        ]);

        $user = $request->user();
        if (isset($validated['name'])) {
            $user->update(['name' => trim($validated['name'])]);
            unset($validated['name']);
        }

        // Auto-estimate max_hr & z2_hr_max jika birth_date diisi tapi max_hr kosong
        if (empty($validated['max_hr']) && !empty($validated['birth_date'])) {
            $age = now()->diffInYears(\Carbon\Carbon::parse($validated['birth_date']));
            $validated['max_hr'] = max(140, min(220, 220 - $age));
        }
        if (empty($validated['z2_hr_max']) && !empty($validated['max_hr'])) {
            $validated['z2_hr_max'] = (int) round($validated['max_hr'] * 0.70);
        }

        $profile = AthleteProfile::updateOrCreate(
            ['user_id' => $user->id],
            $validated
        );

        return response()->json([
            'message' => 'Profil atlet berhasil diperbarui.',
            'user' => [
                'id' => $user->id,
                'name' => $user->name,
                'email' => $user->email,
            ],
            'profile' => $this->formatProfile($profile),
        ]);
    }

    protected function formatProfile(AthleteProfile $profile): array
    {
        $bmr = null;
        if ($profile->weight_kg && $profile->height_cm && $profile->birth_date && $profile->sex) {
            $age = $profile->birth_date->age;
            $base = (10 * $profile->weight_kg) + (6.25 * $profile->height_cm) - (5 * $age);
            $bmr = (int) round($profile->sex === 'female' ? $base - 161 : $base + 5);
        }

        return [
            'sex' => $profile->sex,
            'birth_date' => $profile->birth_date?->toDateString(),
            'age' => $profile->birth_date?->age,
            'height_cm' => $profile->height_cm,
            'weight_kg' => $profile->weight_kg,
            'max_hr' => $profile->max_hr,
            'resting_hr_baseline' => $profile->resting_hr_baseline,
            'z2_hr_max' => $profile->z2_hr_max,
            'weekly_days_available' => $profile->weekly_days_available,
            'experience_level' => $profile->experience_level,
            'injury_history' => $profile->injury_history,
            'dietary_prefs' => $profile->dietary_prefs,
            'equipment_access' => $profile->equipment_access,
            'coach_notes' => $profile->coach_notes,
            'bmr_kcal' => $bmr,
            'protein_min_g' => $profile->weight_kg ? (int) round($profile->weight_kg * 1.6) : null,
            'protein_max_g' => $profile->weight_kg ? (int) round($profile->weight_kg * 2.2) : null,
            'is_complete' => (bool) ($profile->sex && $profile->birth_date && $profile->height_cm && $profile->weight_kg),
        ];
    }
}
