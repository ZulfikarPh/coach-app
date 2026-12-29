<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::table('gears', function (Blueprint $table) {
            if (! Schema::hasColumn('gears', 'max_distance_km')) {
                $table->decimal('max_distance_km', 6, 1)->default(600)->after('initial_distance_km');
            }
            if (! Schema::hasColumn('gears', 'purchase_date')) {
                $table->date('purchase_date')->nullable()->after('max_distance_km');
            }
            if (! Schema::hasColumn('gears', 'is_retired')) {
                $table->boolean('is_retired')->default(false)->after('is_active');
            }
        });

        Schema::table('daily_checkins', function (Blueprint $table) {
            if (! Schema::hasColumn('daily_checkins', 'pain_areas')) {
                $table->json('pain_areas')->nullable()->after('resting_hr');
            }
            if (! Schema::hasColumn('daily_checkins', 'pain_notes')) {
                $table->text('pain_notes')->nullable()->after('pain_areas');
            }
        });

        Schema::table('activities', function (Blueprint $table) {
            if (! Schema::hasColumn('activities', 'rpe')) {
                $table->integer('rpe')->nullable()->after('calories');
            }
            if (! Schema::hasColumn('activities', 'debrief_notes')) {
                $table->text('debrief_notes')->nullable()->after('notes');
            }
            if (! Schema::hasColumn('activities', 'debrief_ai_summary')) {
                $table->text('debrief_ai_summary')->nullable()->after('debrief_notes');
            }
            if (! Schema::hasColumn('activities', 'splits_json')) {
                $table->json('splits_json')->nullable()->after('debrief_ai_summary');
            }
            if (! Schema::hasColumn('activities', 'hr_zone_breakdown')) {
                $table->json('hr_zone_breakdown')->nullable()->after('splits_json');
            }
            if (! Schema::hasColumn('activities', 'matched_schedule_id')) {
                $table->foreignId('matched_schedule_id')->nullable()->after('scheduled_session_id')->constrained('scheduled_sessions')->nullOnDelete();
            }
        });
    }

    public function down(): void
    {
        Schema::table('activities', function (Blueprint $table) {
            $table->dropConstrainedForeignId('matched_schedule_id');
            $table->dropColumn(['rpe', 'debrief_notes', 'debrief_ai_summary', 'hr_zone_breakdown']);
        });

        Schema::table('daily_checkins', function (Blueprint $table) {
            $table->dropColumn(['pain_areas', 'pain_notes']);
        });

        Schema::table('gears', function (Blueprint $table) {
            $table->dropColumn(['purchase_date', 'is_retired']);
        });
    }
};
