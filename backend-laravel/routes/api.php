<?php

use App\Http\Controllers\Api\ActivityController;
use App\Http\Controllers\Api\AthleteProfileController;
use App\Http\Controllers\Api\AuthController;
use App\Http\Controllers\Api\CheckinController;
use App\Http\Controllers\Api\CoachController;
use App\Http\Controllers\Api\DashboardController;
use App\Http\Controllers\Api\GearController;
use App\Http\Controllers\Api\GoalController;
use App\Http\Controllers\Api\HealthSyncController;
use App\Http\Controllers\Api\RegisterController;
use App\Http\Controllers\Api\ScheduleController;
use App\Http\Controllers\Api\StatsController;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Route;

Route::post('/login', [AuthController::class, 'login']);
Route::post('/auth/register', RegisterController::class);

Route::middleware('auth:sanctum')->group(function () {
    Route::get('/user', function (Request $request) {
        $user = $request->user();

        return response()->json([
            'id' => $user->id,
            'name' => $user->name,
            'email' => $user->email,
        ]);
    });
    Route::post('/logout', [AuthController::class, 'logout']);

    Route::get('/profile', [AthleteProfileController::class, 'show']);
    Route::put('/profile', [AthleteProfileController::class, 'update']);

    Route::get('/dashboard', [DashboardController::class, 'index']);
    Route::get('/goals', [GoalController::class, 'index']);
    Route::post('/goals', [GoalController::class, 'store']);
    Route::put('/goals/{goal}', [GoalController::class, 'update']);
    Route::delete('/goals/{goal}', [GoalController::class, 'destroy']);
    Route::post('/goals/{goal}/activate', [GoalController::class, 'activate']);
    Route::post('/goals/{goal}/upload-gpx', [GoalController::class, 'uploadGpx']);
    Route::get('/goals/{goal}/gpx', [GoalController::class, 'downloadGpx']);
    Route::get('/goals/{goal}/race-plan', [GoalController::class, 'racePlan']);
    Route::get('/activities', [ActivityController::class, 'index']);
    Route::get('/activities/{activity}', [ActivityController::class, 'show']);
    Route::post('/activities/import', [ActivityController::class, 'import']);
    Route::match(['put', 'patch'], '/activities/{activity}', [ActivityController::class, 'update']);
    Route::post('/activities/{activity}/debrief', [ActivityController::class, 'debrief']);
    Route::get('/stats/weekly-recap', [StatsController::class, 'weeklyRecap']);
    Route::get('/schedules', [ScheduleController::class, 'index']);
    Route::post('/schedules', [ScheduleController::class, 'store']);
    Route::match(['put', 'patch'], '/schedules/{schedule}', [ScheduleController::class, 'update']);
    Route::patch('/schedules/{schedule}/status', [ScheduleController::class, 'updateStatus']);
    Route::post('/schedules/{schedule}/upload-gpx', [ScheduleController::class, 'uploadGpx']);
    Route::delete('/schedules/{schedule}', [ScheduleController::class, 'destroy']);
    Route::get('/gears', [GearController::class, 'index']);
    Route::post('/gears', [GearController::class, 'store']);
    Route::patch('/gears/{gear}', [GearController::class, 'update']);
    Route::post('/checkins', [CheckinController::class, 'store']);
    Route::post('/coach/evaluate', [CoachController::class, 'evaluate']);
    Route::post('/coach/apply', [CoachController::class, 'apply']);
    Route::post('/coach/generate-weekly', [CoachController::class, 'generateWeekly']);
    Route::get('/coach/messages', [CoachController::class, 'messages']);
    Route::post('/coach/chat', [CoachController::class, 'chat']);
    Route::post('/coach/reset-chat', [CoachController::class, 'resetChat']);
    Route::post('/health-sync', [HealthSyncController::class, 'sync']);
});
