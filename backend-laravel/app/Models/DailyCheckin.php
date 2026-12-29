<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;

class DailyCheckin extends Model
{
    protected $fillable = [
        'user_id',
        'checkin_date',
        'doms_score',
        'stairs_pain',
        'sleep_hours',
        'energy_score',
        'resting_hr',
        'pain_areas',
        'pain_notes',
        'notes',
    ];

    protected function casts(): array
    {
        return [
            'checkin_date' => 'date',
            'doms_score' => 'integer',
            'stairs_pain' => 'integer',
            'sleep_hours' => 'float',
            'energy_score' => 'integer',
            'resting_hr' => 'integer',
            'pain_areas' => 'array',
        ];
    }

    public function user(): BelongsTo
    {
        return $this->belongsTo(User::class);
    }
}
