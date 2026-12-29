<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::table('training_goals', function (Blueprint $table) {
            if (! Schema::hasColumn('training_goals', 'category')) {
                $table->string('category')->default('trail_run')->after('sport_type');
            }
            if (! Schema::hasColumn('training_goals', 'status')) {
                $table->string('status')->default('active')->after('priority'); // active, completed, archived
            }
            if (! Schema::hasColumn('training_goals', 'target_distance_km')) {
                $table->decimal('target_distance_km', 6, 2)->nullable()->after('event_date');
            }
            if (! Schema::hasColumn('training_goals', 'target_elevation_m')) {
                $table->integer('target_elevation_m')->nullable()->after('target_distance_km');
            }
            if (! Schema::hasColumn('training_goals', 'target_duration_min')) {
                $table->integer('target_duration_min')->nullable()->after('target_elevation_m');
            }
            if (! Schema::hasColumn('training_goals', 'target_pace')) {
                $table->string('target_pace')->nullable()->after('target_duration_min');
            }
            if (! Schema::hasColumn('training_goals', 'terrain_type')) {
                $table->string('terrain_type')->nullable()->after('target_pace');
            }
            if (! Schema::hasColumn('training_goals', 'is_primary')) {
                $table->boolean('is_primary')->default(false)->after('is_active');
            }
        });

        Schema::table('scheduled_sessions', function (Blueprint $table) {
            if (! Schema::hasColumn('scheduled_sessions', 'rationale')) {
                $table->string('rationale')->nullable()->after('coach_note');
            }
        });
    }

    public function down(): void
    {
        Schema::table('training_goals', function (Blueprint $table) {
            $table->dropColumn([
                'category',
                'status',
                'target_distance_km',
                'target_elevation_m',
                'target_duration_min',
                'target_pace',
                'terrain_type',
                'is_primary',
            ]);
        });

        Schema::table('scheduled_sessions', function (Blueprint $table) {
            $table->dropColumn(['rationale']);
        });
    }
};
