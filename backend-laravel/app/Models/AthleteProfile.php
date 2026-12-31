<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;

class AthleteProfile extends Model
{
    protected $fillable = [
        'user_id',
        'sex',
        'birth_date',
        'height_cm',
        'weight_kg',
        'max_hr',
        'resting_hr_baseline',
        'z2_hr_max',
        'weekly_days_available',
        'experience_level',
        'injury_history',
        'dietary_prefs',
        'equipment_access',
        'coach_notes',
    ];

    protected $casts = [
        'birth_date' => 'date',
        'weight_kg' => 'float',
        'height_cm' => 'integer',
        'max_hr' => 'integer',
        'resting_hr_baseline' => 'integer',
        'z2_hr_max' => 'integer',
        'weekly_days_available' => 'integer',
    ];

    public function user(): BelongsTo
    {
        return $this->belongsTo(User::class);
    }

    public function toCoachContext(): array
    {
        return [
            'sex' => $this->sex,
            'age' => $this->birth_date ? $this->birth_date->age : null,
            'height_cm' => $this->height_cm,
            'weight_kg' => $this->weight_kg,
            'max_hr' => $this->max_hr,
            'resting_hr_baseline' => $this->resting_hr_baseline,
            'z2_hr_max' => $this->z2_hr_max,
            'weekly_days_available' => $this->weekly_days_available,
            'experience_level' => $this->experience_level,
            'injury_history' => $this->injury_history,
            'dietary_prefs' => $this->dietary_prefs,
            'equipment_access' => $this->equipment_access,
            'coach_notes' => $this->coach_notes,
        ];
    }
}
