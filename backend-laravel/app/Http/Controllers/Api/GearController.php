<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Gear;
use App\Services\CoachingAnalyticsService;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Validation\Rule;

class GearController extends Controller
{
    public function __construct(
        protected CoachingAnalyticsService $analytics,
    ) {}

    public function index(Request $request): JsonResponse
    {
        $gears = $this->analytics->gearStats($request->user());

        return response()->json([
            'count' => count($gears),
            'gears' => $gears,
        ]);
    }

    public function store(Request $request): JsonResponse
    {
        $validated = $request->validate([
            'name' => ['required', 'string', 'max:255'],
            'brand' => ['nullable', 'string', 'max:100'],
            'type' => ['nullable', 'string', 'max:50'],
            'category' => ['nullable', 'string', Rule::in(['road', 'trail', 'hike', 'other'])],
            'initial_distance_km' => ['nullable', 'numeric', 'min:0'],
            'max_distance_km' => ['nullable', 'numeric', 'min:1'],
            'purchase_date' => ['nullable', 'date_format:Y-m-d'],
            'is_retired' => ['nullable', 'boolean'],
            'status' => ['nullable', 'string', Rule::in(['active', 'retired'])],
            'notes' => ['nullable', 'string', 'max:1000'],
        ]);

        $isRetired = (bool) ($validated['is_retired'] ?? (($validated['status'] ?? 'active') === 'retired'));
        $status = $isRetired ? 'retired' : 'active';

        $gear = $request->user()->gears()->create([
            'name' => $validated['name'],
            'brand' => $validated['brand'] ?? null,
            'type' => $validated['type'] ?? 'shoes',
            'category' => $validated['category'] ?? 'road',
            'initial_distance_km' => $validated['initial_distance_km'] ?? 0,
            'max_distance_km' => $validated['max_distance_km'] ?? 600,
            'purchase_date' => $validated['purchase_date'] ?? null,
            'status' => $status,
            'is_active' => ! $isRetired,
            'is_retired' => $isRetired,
            'notes' => $validated['notes'] ?? null,
        ]);

        $gear->load('activities:id,gear_id,distance_km,avg_pace_sec_per_km,avg_hr');

        return response()->json($this->analytics->formatGearStats($gear), 201);
    }

    public function update(Request $request, Gear $gear): JsonResponse
    {
        if ($gear->user_id !== $request->user()->id) {
            return response()->json(['message' => 'Gear tidak ditemukan.'], 404);
        }

        $validated = $request->validate([
            'name' => ['sometimes', 'required', 'string', 'max:255'],
            'brand' => ['nullable', 'string', 'max:100'],
            'category' => ['sometimes', 'string', Rule::in(['road', 'trail', 'hike', 'other'])],
            'initial_distance_km' => ['sometimes', 'numeric', 'min:0'],
            'max_distance_km' => ['sometimes', 'numeric', 'min:1'],
            'purchase_date' => ['nullable', 'date_format:Y-m-d'],
            'is_retired' => ['sometimes', 'boolean'],
            'status' => ['sometimes', 'string', Rule::in(['active', 'retired'])],
            'notes' => ['nullable', 'string', 'max:1000'],
        ]);

        if (array_key_exists('is_retired', $validated)) {
            $validated['status'] = $validated['is_retired'] ? 'retired' : 'active';
            $validated['is_active'] = ! $validated['is_retired'];
        } elseif (array_key_exists('status', $validated)) {
            $validated['is_retired'] = $validated['status'] === 'retired';
            $validated['is_active'] = $validated['status'] === 'active';
        }

        $gear->update($validated);
        $gear->load('activities:id,gear_id,distance_km,avg_pace_sec_per_km,avg_hr');

        return response()->json($this->analytics->formatGearStats($gear));
    }
}
