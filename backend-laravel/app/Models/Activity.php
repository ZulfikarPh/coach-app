<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;

class Activity extends Model
{
    protected $fillable = [
        'user_id',
        'gear_id',
        'scheduled_session_id',
        'matched_schedule_id',
        'source',
        'title',
        'sport_type',
        'activity_date',
        'distance_km',
        'duration_sec',
        'avg_pace_sec_per_km',
        'elevation_gain_m',
        'avg_hr',
        'max_hr',
        'first_2km_avg_hr',
        'calories',
        'rpe',
        'splits_json',
        'hr_zone_breakdown',
        'raw_file_path',
        'notes',
        'debrief_notes',
        'debrief_ai_summary',
    ];

    protected function casts(): array
    {
        return [
            'activity_date' => 'datetime',
            'distance_km' => 'float',
            'duration_sec' => 'integer',
            'avg_pace_sec_per_km' => 'integer',
            'elevation_gain_m' => 'float',
            'avg_hr' => 'integer',
            'max_hr' => 'integer',
            'first_2km_avg_hr' => 'integer',
            'calories' => 'integer',
            'rpe' => 'integer',
            'splits_json' => 'array',
            'hr_zone_breakdown' => 'array',
        ];
    }

    public function user(): BelongsTo
    {
        return $this->belongsTo(User::class);
    }

    public function gear(): BelongsTo
    {
        return $this->belongsTo(Gear::class);
    }

    public function scheduledSession(): BelongsTo
    {
        return $this->belongsTo(ScheduledSession::class);
    }

    public function matchedSchedule(): BelongsTo
    {
        return $this->belongsTo(ScheduledSession::class, 'matched_schedule_id');
    }
}
