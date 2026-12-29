<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::table('gears', function (Blueprint $table) {
            if (! Schema::hasColumn('gears', 'brand')) {
                $table->string('brand')->nullable()->after('name');
            }
            if (! Schema::hasColumn('gears', 'category')) {
                $table->string('category')->default('road')->after('type'); // road, trail, hike, other
            }
            if (! Schema::hasColumn('gears', 'status')) {
                $table->string('status')->default('active')->after('max_distance_km'); // active, retired
            }
            if (! Schema::hasColumn('gears', 'notes')) {
                $table->text('notes')->nullable()->after('is_active');
            }
        });
    }

    public function down(): void
    {
        Schema::table('gears', function (Blueprint $table) {
            $table->dropColumn(['brand', 'category', 'status', 'notes']);
        });
    }
};
