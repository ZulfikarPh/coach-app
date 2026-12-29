<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;
use Illuminate\Database\Eloquent\Relations\HasMany;

class ScheduledSession extends Model
{
    protected $fillable = [
        'user_id',
        'training_goal_id',
        'scheduled_date',
        'sport_type',
        'title',
        'target_distance_km',
        'target_elevation_m',
        'target_pace',
        'target_duration_min',
        'target_hr_max',
        'target_rpe',
        'status',
        'coach_note',
        'rationale',
        'workout_steps',
        'nutrition_cue',
        'gear_id',
        'gpx_path',
        'gpx_filename',
    ];

    protected function casts(): array
    {
        return [
            'scheduled_date' => 'date',
            'target_distance_km' => 'float',
            'target_elevation_m' => 'integer',
            'target_duration_min' => 'integer',
            'target_hr_max' => 'integer',
            'target_rpe' => 'integer',
            'workout_steps' => 'array',
        ];
    }

    public function user(): BelongsTo
    {
        return $this->belongsTo(User::class);
    }

    public function trainingGoal(): BelongsTo
    {
        return $this->belongsTo(TrainingGoal::class);
    }

    public function gear(): BelongsTo
    {
        return $this->belongsTo(Gear::class);
    }

    public function activities(): HasMany
    {
        return $this->hasMany(Activity::class);
    }
}
