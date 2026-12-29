<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::create('training_goals', function (Blueprint $table) {
            $table->id();
            $table->foreignId('user_id')->constrained()->cascadeOnDelete();
            $table->string('title'); // contoh: Argo Lasem, HM 2027, Fitness Umum
            $table->string('sport_type')->default('run');
            $table->date('event_date')->nullable();
            $table->string('priority')->default('medium'); // low, medium, high
            $table->boolean('is_active')->default(true);
            $table->text('notes')->nullable();
            $table->timestamps();
        });

        Schema::create('gears', function (Blueprint $table) {
            $table->id();
            $table->foreignId('user_id')->constrained()->cascadeOnDelete();
            $table->string('name'); // Adidas Adizero Evo SL cuki, Zevma Rausta Speed
            $table->string('type')->default('shoes'); // shoes, bike, etc.
            $table->decimal('initial_distance_km', 8, 2)->default(0);
            $table->decimal('max_distance_km', 8, 2)->nullable();
            $table->boolean('is_active')->default(true);
            $table->timestamps();
        });

        Schema::create('scheduled_sessions', function (Blueprint $table) {
            $table->id();
            $table->foreignId('user_id')->constrained()->cascadeOnDelete();
            $table->foreignId('training_goal_id')->nullable()->constrained()->nullOnDelete();
            $table->date('scheduled_date');
            $table->string('sport_type')->default('run');
            $table->string('title');
            $table->decimal('target_distance_km', 6, 2)->nullable();
            $table->unsignedInteger('target_duration_min')->nullable();
            $table->unsignedSmallInteger('target_hr_max')->nullable();
            $table->string('status')->default('scheduled'); // scheduled, completed, skipped, modified
            $table->text('coach_note')->nullable();
            $table->timestamps();
        });

        Schema::create('activities', function (Blueprint $table) {
            $table->id();
            $table->foreignId('user_id')->constrained()->cascadeOnDelete();
            $table->foreignId('gear_id')->nullable()->constrained()->nullOnDelete();
            $table->foreignId('scheduled_session_id')->nullable()->constrained()->nullOnDelete();
            $table->string('source')->default('manual_import'); // gpx, tcx, csv, health_connect
            $table->string('title');
            $table->string('sport_type')->default('run');
            $table->dateTime('activity_date');
            $table->decimal('distance_km', 7, 3)->default(0);
            $table->unsignedInteger('duration_sec')->default(0);
            $table->unsignedInteger('avg_pace_sec_per_km')->nullable();
            $table->decimal('elevation_gain_m', 7, 1)->nullable();
            $table->unsignedSmallInteger('avg_hr')->nullable();
            $table->unsignedSmallInteger('max_hr')->nullable();
            $table->unsignedSmallInteger('first_2km_avg_hr')->nullable();
            $table->unsignedInteger('calories')->nullable();
            $table->json('splits_json')->nullable();
            $table->string('raw_file_path')->nullable();
            $table->text('notes')->nullable();
            $table->timestamps();
        });

        Schema::create('daily_checkins', function (Blueprint $table) {
            $table->id();
            $table->foreignId('user_id')->constrained()->cascadeOnDelete();
            $table->date('checkin_date');
            $table->unsignedTinyInteger('doms_score')->default(1);      // 1-10
            $table->unsignedTinyInteger('stairs_pain')->default(1);     // 1-10
            $table->decimal('sleep_hours', 4, 2)->nullable();
            $table->unsignedTinyInteger('energy_score')->nullable();    // 1-10
            $table->unsignedSmallInteger('resting_hr')->nullable();
            $table->text('notes')->nullable();
            $table->timestamps();

            $table->unique(['user_id', 'checkin_date']);
        });

        Schema::create('coach_logs', function (Blueprint $table) {
            $table->id();
            $table->foreignId('user_id')->constrained()->cascadeOnDelete();
            $table->json('prompt_payload_json');
            $table->json('ai_response_json');
            $table->string('model_used')->nullable();
            $table->timestamps();
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('coach_logs');
        Schema::dropIfExists('daily_checkins');
        Schema::dropIfExists('activities');
        Schema::dropIfExists('scheduled_sessions');
        Schema::dropIfExists('gears');
        Schema::dropIfExists('training_goals');
    }
};
