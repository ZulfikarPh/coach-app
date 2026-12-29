<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::table('training_goals', function (Blueprint $table) {
            if (! Schema::hasColumn('training_goals', 'location')) {
                $table->string('location')->nullable()->after('terrain_type');
            }
            if (! Schema::hasColumn('training_goals', 'gpx_path')) {
                $table->string('gpx_path')->nullable()->after('location');
            }
            if (! Schema::hasColumn('training_goals', 'gpx_filename')) {
                $table->string('gpx_filename')->nullable()->after('gpx_path');
            }
            if (! Schema::hasColumn('training_goals', 'elevation_loss_m')) {
                $table->integer('elevation_loss_m')->nullable()->after('target_elevation_m');
            }
            if (! Schema::hasColumn('training_goals', 'max_elevation_m')) {
                $table->integer('max_elevation_m')->nullable()->after('elevation_loss_m');
            }
            if (! Schema::hasColumn('training_goals', 'min_elevation_m')) {
                $table->integer('min_elevation_m')->nullable()->after('max_elevation_m');
            }
            if (! Schema::hasColumn('training_goals', 'max_gradient_pct')) {
                $table->decimal('max_gradient_pct', 5, 2)->nullable()->after('min_elevation_m');
            }
            if (! Schema::hasColumn('training_goals', 'elevation_profile_json')) {
                $table->json('elevation_profile_json')->nullable()->after('max_gradient_pct');
            }
            if (! Schema::hasColumn('training_goals', 'cut_off_time_min')) {
                $table->integer('cut_off_time_min')->nullable()->after('target_duration_min');
            }
            if (! Schema::hasColumn('training_goals', 'checkpoints_notes')) {
                $table->text('checkpoints_notes')->nullable()->after('notes');
            }
            if (! Schema::hasColumn('training_goals', 'nutrition_notes')) {
                $table->text('nutrition_notes')->nullable()->after('checkpoints_notes');
            }
            if (! Schema::hasColumn('training_goals', 'target_gear_id')) {
                $table->foreignId('target_gear_id')->nullable()->after('nutrition_notes')->constrained('gears')->nullOnDelete();
            }
        });

        Schema::table('scheduled_sessions', function (Blueprint $table) {
            if (! Schema::hasColumn('scheduled_sessions', 'target_elevation_m')) {
                $table->integer('target_elevation_m')->nullable()->after('target_distance_km');
            }
            if (! Schema::hasColumn('scheduled_sessions', 'target_pace')) {
                $table->string('target_pace')->nullable()->after('target_elevation_m');
            }
            if (! Schema::hasColumn('scheduled_sessions', 'target_rpe')) {
                $table->integer('target_rpe')->nullable()->after('target_hr_max');
            }
            if (! Schema::hasColumn('scheduled_sessions', 'workout_steps')) {
                $table->json('workout_steps')->nullable()->after('rationale');
            }
            if (! Schema::hasColumn('scheduled_sessions', 'nutrition_cue')) {
                $table->string('nutrition_cue')->nullable()->after('workout_steps');
            }
            if (! Schema::hasColumn('scheduled_sessions', 'gear_id')) {
                $table->foreignId('gear_id')->nullable()->after('nutrition_cue')->constrained('gears')->nullOnDelete();
            }
            if (! Schema::hasColumn('scheduled_sessions', 'gpx_path')) {
                $table->string('gpx_path')->nullable()->after('gear_id');
            }
            if (! Schema::hasColumn('scheduled_sessions', 'gpx_filename')) {
                $table->string('gpx_filename')->nullable()->after('gpx_path');
            }
        });
    }

    public function down(): void
    {
        Schema::table('training_goals', function (Blueprint $table) {
            $table->dropConstrainedForeignId('target_gear_id');
            $table->dropColumn([
                'location',
                'gpx_path',
                'gpx_filename',
                'elevation_loss_m',
                'max_elevation_m',
                'min_elevation_m',
                'max_gradient_pct',
                'elevation_profile_json',
                'cut_off_time_min',
                'checkpoints_notes',
                'nutrition_notes',
            ]);
        });

        Schema::table('scheduled_sessions', function (Blueprint $table) {
            $table->dropConstrainedForeignId('gear_id');
            $table->dropColumn([
                'target_elevation_m',
                'target_pace',
                'target_rpe',
                'workout_steps',
                'nutrition_cue',
                'gpx_path',
                'gpx_filename',
            ]);
        });
    }
};
