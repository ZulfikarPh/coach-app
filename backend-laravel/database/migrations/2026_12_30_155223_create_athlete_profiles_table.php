<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::create('athlete_profiles', function (Blueprint $table) {
            $table->id();
            $table->foreignId('user_id')->unique()->constrained()->cascadeOnDelete();
            $table->string('sex', 16)->nullable(); // male | female
            $table->date('birth_date')->nullable();
            $table->unsignedSmallInteger('height_cm')->nullable();
            $table->decimal('weight_kg', 5, 2)->nullable();
            $table->unsignedSmallInteger('max_hr')->nullable();
            $table->unsignedSmallInteger('resting_hr_baseline')->nullable();
            $table->unsignedSmallInteger('z2_hr_max')->nullable();
            $table->unsignedTinyInteger('weekly_days_available')->default(5);
            $table->string('experience_level', 32)->default('intermediate');
            $table->text('injury_history')->nullable();
            $table->text('dietary_prefs')->nullable();
            $table->text('equipment_access')->nullable();
            $table->text('coach_notes')->nullable();
            $table->timestamps();
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('athlete_profiles');
    }
};
