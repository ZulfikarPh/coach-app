<?php

namespace Database\Seeders;

use App\Models\Gear;
use App\Models\ScheduledSession;
use App\Models\TrainingGoal;
use App\Models\User;
use Illuminate\Database\Console\Seeds\WithoutModelEvents;
use Illuminate\Database\Seeder;

class DatabaseSeeder extends Seeder
{
    use WithoutModelEvents;

    /**
     * Seed the application's database.
     */
    public function run(): void
    {
        $user = User::updateOrCreate(
            ['email' => 'zulfikar@coach.local'],
            [
                'name' => 'Zulfikar',
                'password' => 'password',
            ],
        );

        $goal = TrainingGoal::updateOrCreate(
            [
                'user_id' => $user->id,
                'title' => 'Argo Lasem',
            ],
            [
                'sport_type' => 'trail_run',
                'priority' => 'high',
                'is_active' => true,
                'notes' => 'Target utama trail run Argo Lasem.',
            ],
        );

        // Migrate legacy name if present
        Gear::where('user_id', $user->id)
            ->where('name', 'Adidas Adizero Evo SL cuki')
            ->update(['name' => 'Adidas Adizero Evo SL']);

        Gear::updateOrCreate(
            [
                'user_id' => $user->id,
                'name' => 'Adidas Adizero Evo SL',
            ],
            [
                'brand' => 'Adidas',
                'type' => 'shoes',
                'category' => 'road',
                'max_distance_km' => 600,
                'status' => 'active',
                'is_active' => true,
            ],
        );

        Gear::updateOrCreate(
            [
                'user_id' => $user->id,
                'name' => 'Aerostreet Trex',
            ],
            [
                'brand' => 'Aerostreet',
                'type' => 'shoes',
                'category' => 'trail',
                'max_distance_km' => 600,
                'status' => 'active',
                'is_active' => true,
                'notes' => 'Sepatu trail/hike.',
            ],
        );

        Gear::updateOrCreate(
            [
                'user_id' => $user->id,
                'name' => 'Zevma Rausta Speed',
            ],
            [
                'brand' => 'Zevma',
                'type' => 'shoes',
                'category' => 'road',
                'max_distance_km' => 500,
                'status' => 'retired',
                'is_active' => false,
            ],
        );

        ScheduledSession::updateOrCreate(
            [
                'user_id' => $user->id,
                'training_goal_id' => $goal->id,
                'title' => 'Easy Run Zone 2',
                'scheduled_date' => now()->toDateString(),
            ],
            [
                'sport_type' => 'run',
                'target_distance_km' => 4.00,
                'target_duration_min' => 30,
                'target_hr_max' => 139,
                'status' => 'scheduled',
                'coach_note' => 'Jaga detak jantung di bawah 139 bpm, jangan fast start di 2 km pertama.',
            ],
        );
    }
}
