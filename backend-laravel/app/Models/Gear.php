<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;
use Illuminate\Database\Eloquent\Relations\HasMany;

class Gear extends Model
{
    protected $fillable = [
        'user_id',
        'name',
        'brand',
        'type',
        'category',
        'initial_distance_km',
        'max_distance_km',
        'purchase_date',
        'status',
        'is_active',
        'is_retired',
        'notes',
    ];

    protected function casts(): array
    {
        return [
            'initial_distance_km' => 'float',
            'max_distance_km' => 'float',
            'purchase_date' => 'date',
            'is_active' => 'boolean',
            'is_retired' => 'boolean',
        ];
    }

    public function user(): BelongsTo
    {
        return $this->belongsTo(User::class);
    }

    public function activities(): HasMany
    {
        return $this->hasMany(Activity::class);
    }
}
