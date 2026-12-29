<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;

class CoachLog extends Model
{
    protected $fillable = [
        'user_id',
        'prompt_payload_json',
        'ai_response_json',
        'model_used',
    ];

    protected function casts(): array
    {
        return [
            'prompt_payload_json' => 'array',
            'ai_response_json' => 'array',
        ];
    }

    public function user(): BelongsTo
    {
        return $this->belongsTo(User::class);
    }
}
