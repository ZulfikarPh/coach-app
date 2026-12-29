<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;
use Illuminate\Database\Eloquent\Relations\HasMany;

class TrainingGoal extends Model
{
    protected $fillable = [
        'user_id',
        'title',
        'sport_type',
        'category',
        'event_date',
        'target_distance_km',
        'target_elevation_m',
        'elevation_loss_m',
        'max_elevation_m',
        'min_elevation_m',
        'max_gradient_pct',
        'elevation_profile_json',
        'target_duration_min',
        'cut_off_time_min',
        'target_pace',
        'terrain_type',
        'location',
        'gpx_path',
        'gpx_filename',
        'priority',
        'status',
        'is_active',
        'is_primary',
        'notes',
        'checkpoints_notes',
        'nutrition_notes',
        'target_gear_id',
    ];

    protected function casts(): array
    {
        return [
            'event_date' => 'date',
            'target_distance_km' => 'float',
            'target_elevation_m' => 'integer',
            'elevation_loss_m' => 'integer',
            'max_elevation_m' => 'integer',
            'min_elevation_m' => 'integer',
            'max_gradient_pct' => 'float',
            'elevation_profile_json' => 'array',
            'target_duration_min' => 'integer',
            'cut_off_time_min' => 'integer',
            'is_active' => 'boolean',
            'is_primary' => 'boolean',
        ];
    }

    public function user(): BelongsTo
    {
        return $this->belongsTo(User::class);
    }

    public function targetGear(): BelongsTo
    {
        return $this->belongsTo(Gear::class, 'target_gear_id');
    }

    public function scheduledSessions(): HasMany
    {
        return $this->hasMany(ScheduledSession::class);
    }

    public function getDaysRemainingAttribute(): ?int
    {
        if (! $this->event_date) {
            return null;
        }

        return (int) now()->startOfDay()->diffInDays($this->event_date->copy()->startOfDay(), false);
    }

    public function getTrainingPhaseAttribute(): string
    {
        $days = $this->days_remaining;
        if ($days === null) {
            return 'Base';
        }

        return match (true) {
            $days < 0 => 'Recovery',
            $days <= 14 => 'Taper',
            $days <= 35 => 'Peak',
            $days <= 70 => 'Build',
            default => 'Base',
        };
    }
}
