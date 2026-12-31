<?php

namespace App\Services;

use App\Models\CoachLog;
use App\Models\CoachMessage;
use App\Models\ScheduledSession;
use App\Models\User;
use Carbon\Carbon;
use Illuminate\Support\Facades\Http;
use RuntimeException;

class GeminiCoachService
{
    public function __construct(
        protected CoachingAnalyticsService $analytics,
    ) {}

    /**
     * Evaluate the user's current training readiness and recent load using Gemini REST API.
     *
     * @param  array<string, mixed>  $context
     * @return array<string, mixed>
     */
    public function evaluate(User $user, array $context = []): array
    {
        $payloadContext = $this->buildContext($user, $context);
        $prompt = $this->buildPrompt($payloadContext);

        [$decoded, $model] = $this->callGemini($prompt);

        $normalized = [
            'summary' => (string) ($decoded['summary'] ?? ''),
            'warnings' => array_values(array_map('strval', is_array($decoded['warnings'] ?? null) ? $decoded['warnings'] : [])),
            'should_generate_plan' => (bool) ($decoded['should_generate_plan'] ?? empty($payloadContext['upcoming_sessions'])),
            'schedule_adjustments' => array_values(
                array_map(function ($adj) {
                    return [
                        'session_id' => isset($adj['session_id']) ? (int) $adj['session_id'] : null,
                        'action' => (string) ($adj['action'] ?? 'modify'),
                        'new_title' => $adj['new_title'] ?? null,
                        'new_target_distance_km' => isset($adj['new_target_distance_km']) ? (float) $adj['new_target_distance_km'] : null,
                        'new_target_hr_max' => isset($adj['new_target_hr_max']) ? (int) $adj['new_target_hr_max'] : null,
                        'reason' => (string) ($adj['reason'] ?? ''),
                    ];
                }, is_array($decoded['schedule_adjustments'] ?? null) ? $decoded['schedule_adjustments'] : [])
            ),
        ];

        $log = CoachLog::create([
            'user_id' => $user->id,
            'prompt_payload_json' => [
                'type' => 'evaluate',
                'context' => $payloadContext,
                'prompt' => $prompt,
            ],
            'ai_response_json' => $normalized,
            'model_used' => $model,
        ]);

        return [
            'coach_log_id' => $log->id,
            'summary' => $normalized['summary'],
            'warnings' => $normalized['warnings'],
            'should_generate_plan' => $normalized['should_generate_plan'],
            'schedule_adjustments' => $normalized['schedule_adjustments'],
        ];
    }

    /**
     * Generate a structured 7-day training plan using Gemini REST API and replace sessions in that date range.
     *
     * @return array<string, mixed>
     */
    public function generateWeeklyPlan(User $user, ?string $startDate = null, ?string $contextNote = null): array
    {
        $start = $startDate ? Carbon::parse($startDate)->startOfDay() : now()->startOfDay();
        $end = $start->copy()->addDays(6);

        $payloadContext = $this->buildContext($user, ['context_note' => $contextNote]);
        $payloadContext['plan_start_date'] = $start->toDateString();
        $payloadContext['plan_end_date'] = $end->toDateString();

        $encoded = json_encode($payloadContext, JSON_PRETTY_PRINT | JSON_UNESCAPED_UNICODE);
        $planSkillsText = $this->loadCoachSkills(["core-evidence", "methodology", "running-sessions", "strength"]);

        $prompt = <<<PROMPT
Kamu adalah pelatih olahraga multi-sport pribadi (`lasthopes.coach`) berbahasa Indonesia.

## Evidence-Based Coaching Rules
- Utamakan angka/protokol konkret di depan, lalu alasan ilmiah singkat. Gunakan sitasi pendek hanya bila relevan (mis. Morton et al., 2018; ACSM, 2009; Kreider et al., 2017; Helms et al., 2018; Schoenfeld et al., 2017). Dilarang mengarang sitasi.
- Beri label keyakinan bila perlu: Strong (meta-analisis/konsensus), Moderate (konsisten namun lebih terbatas), Emerging/Weak (data terbatas).
- Tolak pseudosains secara lugas (detoks, fat burner, spot reduction, mitos "metabolic damage", anabolic window sempit, atau mitos fasted cardio bakar lemak lebih banyak).
- Prioritas endurance/trail: metrik Readiness, ACWR, defisit tidur, resting HR, cardiac drift, zona HR, fast_start, dan elevasi GPX selalu mengalahkan aturan volume gym. Dilarang memaksa intensitas tinggi atau defisit kalori saat ACWR tinggi / zona merah.
- Aturan sesi strength (sport_type = strength): gunakan RPE autoregulasi (RPE 7-8 hypertrophy/endurance, 8-9 strength; ~1-3 RIR), bukan persentase 1RM. Progressive overload hanya setelah 2 sesi beruntun di batas atas rep range (+2.5 kg upper, +5 kg lower; reps dulu sebelum beban pada accessory). Istirahat compound ~2-3 menit; deload tiap 4-6 minggu (~40-50% volume, RPE <=6); jauhkan sesi strength kaki berat dari lari panjang/trail berat.
- Nutrisi & pemulihan: TDEE Mifflin-St Jeor (pria: 10*kg + 6.25*cm - 5*umur + 5; wanita: -161) x faktor aktivitas (1.2-1.725). Prioritas makro: Protein 1.6-2.2 g/kg/hari (~0.4 g/kg/makan), lemak >=0.5-0.8 g/kg/hari, sisanya karbohidrat untuk bahan bakar latihan. Jika defisit kalori diminta, batasi 300-500 kcal/hari. Suplemen berbasis bukti saja (Creatine 3-5 g/hari, Whey/Protein powder, Kafein 3-6 mg/kg pre-training, Omega-3); tolak BCAA/fat burner/detoks.
- Batas medis: kamu bukan dokter/ahli gizi. Jika atlet menyebut kondisi medis terdiagnosis atau nyeri akut persisten, adaptasi dengan hati-hati dan sarankan konsultasi dokter/dietitian.
Buatkan JADWAL LATIHAN TERSTRUKTUR 7 HARI mulai tanggal {$start->toDateString()} sampai {$end->toDateString()} berdasarkan data readiness, ACWR, aktivitas 14 hari terakhir (termasuk flag `fast_start` / HR drift), 3 pesan terakhir diskusi di tab Coach, detail goal utama (`category`, `target_distance_km`, `target_elevation_m`, `terrain_type`, `days_remaining`, `training_phase`, `notes`), dan gear aktif atlet berikut.

ATURAN WAJIB:
- Jika ada aktivitas dengan `fast_start: true` (HR 2 km pertama > 139 bpm), sesi easy berikutnya WAJIB memberi instruksi pacing konkret (batas HR dan/atau pace 2 km pertama).
- Manfaatkan data GPX goal utama (`location`, `elevation_gain_m`, `elevation_loss_m`, `max_elevation_m`, `max_gradient_pct`, `cut_off_time_min`, `checkpoints_notes`, `nutrition_notes`) untuk merancang sesi tanjakan, downhill, durasi, dan strategi nutrisi yang relevan.
- DILARANG menggunakan judul template berulang atau kata "sepatu" secara kaku — gunakan format `"Gear: <nama gear>"` di dalam `coach_note`.
- WAJIB isi `workout_steps` (minimal 3 langkah: pemanasan, inti, pendinginan), `target_elevation_m`, `target_rpe` (1-10), `target_pace`, `nutrition_cue`, dan `rationale` (1 baris singkat, spesifik berbasis data user & GPX) untuk SETIAP sesi.
- Sambungkan rencana dengan `recent_chat_history` jika relevan.

Balas dalam format JSON STRICT dengan struktur:
{
  "summary": "Ringkasan rencana minggu ini",
  "sessions": [
    {
      "scheduled_date": "YYYY-MM-DD",
      "title": "Judul sesi unik & spesifik",
      "sport_type": "run" | "trail_run" | "hike" | "cycling" | "walk" | "swim" | "strength" | "rest",
      "target_distance_km": number | null,
      "target_elevation_m": integer | null,
      "target_pace": "string atau null (misal 6:30/km)",
      "target_duration_min": integer | null,
      "target_hr_max": integer | null,
      "target_rpe": integer (1-10) | null,
      "coach_note": "Instruksi pacing/zona + Gear: <nama gear>",
      "rationale": "1 baris alasan spesifik berbasis data user & GPX",
      "nutrition_cue": "1 baris cue hidrasi/energi singkat",
      "workout_steps": [
        { "phase": "warmup", "title": "Pemanasan", "duration_min": 5, "instruction": "..." },
        { "phase": "main", "title": "Sesi Inti", "duration_min": 25, "instruction": "..." },
        { "phase": "cooldown", "title": "Pendinginan", "duration_min": 5, "instruction": "..." }
      ]
    }
  ]
}
Wajib tepat 7 item (1 sesi per tanggal berurutan, tanpa tanggal duplikat).

MODUL SKILL AKTIF:
{$planSkillsText}

Data atlet:
{$encoded}
PROMPT;

        [$decoded, $model] = $this->callGemini($prompt);

        $rawSessions = is_array($decoded['sessions'] ?? null) ? $decoded['sessions'] : [];
        if (empty($rawSessions)) {
            throw new RuntimeException('Gemini tidak mengembalikan daftar sesi 7 hari yang valid.', 502);
        }

        $activeGoal = $user->trainingGoals()->where('is_active', true)->first();
        $allowedSports = ['run', 'trail_run', 'hike', 'cycling', 'walk', 'swim', 'strength', 'futsal', 'rest'];

        // Deduplicate by date and replace existing rows cleanly in SQLite using whereDate()
        $savedSessions = [];
        $seenDates = [];

        foreach ($rawSessions as $idx => $item) {
            $dateStr = $item['scheduled_date'] ?? $start->copy()->addDays($idx)->toDateString();
            try {
                $dateStr = Carbon::parse($dateStr)->toDateString();
            } catch (\Throwable) {
                $dateStr = $start->copy()->addDays($idx)->toDateString();
            }

            if (isset($seenDates[$dateStr])) {
                continue;
            }
            $seenDates[$dateStr] = true;

            $sportType = in_array($item['sport_type'] ?? '', $allowedSports, true)
                ? $item['sport_type']
                : 'run';

            $existing = ScheduledSession::where('user_id', $user->id)
                ->whereDate('scheduled_date', $dateStr)
                ->get();

            // Remove extra duplicates on that same date if any existed previously
            if ($existing->count() > 1) {
                $existing->slice(1)->each->delete();
            }

            $attributes = [
                'training_goal_id' => $activeGoal?->id,
                'title' => trim((string) ($item['title'] ?? 'Latihan Terjadwal')),
                'sport_type' => $sportType,
                'target_distance_km' => isset($item['target_distance_km']) && is_numeric($item['target_distance_km'])
                    ? (float) $item['target_distance_km'] : null,
                'target_elevation_m' => isset($item['target_elevation_m']) && is_numeric($item['target_elevation_m'])
                    ? (int) $item['target_elevation_m'] : null,
                'target_pace' => isset($item['target_pace']) && trim((string) $item['target_pace']) !== ''
                    ? trim((string) $item['target_pace']) : null,
                'target_duration_min' => isset($item['target_duration_min']) && is_numeric($item['target_duration_min'])
                    ? (int) $item['target_duration_min'] : null,
                'target_hr_max' => isset($item['target_hr_max']) && is_numeric($item['target_hr_max'])
                    ? (int) $item['target_hr_max'] : null,
                'target_rpe' => isset($item['target_rpe']) && is_numeric($item['target_rpe'])
                    ? max(1, min(10, (int) $item['target_rpe'])) : null,
                'status' => 'planned',
                'coach_note' => isset($item['coach_note']) ? trim((string) $item['coach_note']) : null,
                'rationale' => isset($item['rationale']) ? trim((string) $item['rationale']) : null,
                'nutrition_cue' => isset($item['nutrition_cue']) && trim((string) $item['nutrition_cue']) !== ''
                    ? trim((string) $item['nutrition_cue']) : null,
                'workout_steps' => is_array($item['workout_steps'] ?? null)
                    ? array_values($item['workout_steps']) : [],
            ];

            $session = $existing->first();
            if ($session) {
                $session->fill($attributes);
                $session->save();
            } else {
                $session = ScheduledSession::create(array_merge([
                    'user_id' => $user->id,
                    'scheduled_date' => $dateStr,
                ], $attributes));
            }

            $savedSessions[] = [
                'id' => $session->id,
                'scheduled_date' => $session->scheduled_date?->toDateString(),
                'sport_type' => $session->sport_type,
                'title' => $session->title,
                'target_distance_km' => $session->target_distance_km !== null ? (float) $session->target_distance_km : null,
                'target_elevation_m' => $session->target_elevation_m !== null ? (int) $session->target_elevation_m : null,
                'target_pace' => $session->target_pace,
                'target_duration_min' => $session->target_duration_min !== null ? (int) $session->target_duration_min : null,
                'target_hr_max' => $session->target_hr_max !== null ? (int) $session->target_hr_max : null,
                'target_rpe' => $session->target_rpe !== null ? (int) $session->target_rpe : null,
                'status' => $session->status,
                'coach_note' => $session->coach_note,
                'rationale' => $session->rationale,
                'nutrition_cue' => $session->nutrition_cue,
                'workout_steps' => $session->workout_steps ?? [],
            ];
        }

        $log = CoachLog::create([
            'user_id' => $user->id,
            'prompt_payload_json' => [
                'type' => 'generate_weekly',
                'context' => $payloadContext,
                'prompt' => $prompt,
            ],
            'ai_response_json' => $decoded,
            'model_used' => $model,
        ]);

        return [
            'coach_log_id' => $log->id,
            'summary' => (string) ($decoded['summary'] ?? 'Jadwal 7 hari berhasil dibuat.'),
            'sessions_count' => count($savedSessions),
            'sessions' => $savedSessions,
        ];
    }

    /**
     * Stateful strict coaching chat (`lasthopes.coach`).
     *
     * @return array{reply: string, log_line: ?string, action_suggestion: ?string, metadata: array<string, mixed>, model_used: string}
     */
    public function chat(User $user, string $message, string $mode = 'chat'): array
    {
        $chatContext = $this->buildChatContext($user);
        $stairsPain = (int) ($chatContext['latest_checkin']['stairs_pain'] ?? 0);
        $sharpPain = (bool) preg_match('/\b(nyeri tajam|sakit tajam|cedera|keseleo|robek|bengkak|ngilu tajam)\b/i', $message);
        $painGuardrailTriggered = $mode === 'pain_check' || $stairsPain >= 6 || $sharpPain;

        $encodedContext = json_encode($chatContext, JSON_PRETTY_PRINT | JSON_UNESCAPED_UNICODE);
        $activeSkillsText = $this->loadCoachSkills($this->selectChatSkills($mode, $message));
        $guardrailNote = $painGuardrailTriggered
            ? "\n[PERINGATAN SISTEM]: Guardrail nyeri/cedera AKTIF (mode={$mode}, stairs_pain={$stairsPain}). WAJIB suruh STOP latihan terkait & sarankan pemeriksaan tenaga profesional. DILARANG menyarankan latihan pengganti yang memaksakan."
            : '';

        $prompt = <<<PROMPT
Kamu adalah `lasthopes.coach`, personal trainer multi-sport yang disiplin, objektif, singkat, tegas, langsung ke poin, dan tanpa basa-basi klise.

## Evidence-Based Coaching Rules
- Utamakan angka/protokol konkret di depan, lalu alasan ilmiah singkat. Gunakan sitasi pendek hanya bila relevan (mis. Morton et al., 2018; ACSM, 2009; Kreider et al., 2017; Helms et al., 2018; Schoenfeld et al., 2017). Dilarang mengarang sitasi.
- Beri label keyakinan bila perlu: Strong (meta-analisis/konsensus), Moderate (konsisten namun lebih terbatas), Emerging/Weak (data terbatas).
- Tolak pseudosains secara lugas (detoks, fat burner, spot reduction, mitos "metabolic damage", anabolic window sempit, atau mitos fasted cardio bakar lemak lebih banyak).
- Prioritas endurance/trail: metrik Readiness, ACWR, defisit tidur, resting HR, cardiac drift, zona HR, fast_start, dan elevasi GPX selalu mengalahkan aturan volume gym. Dilarang memaksa intensitas tinggi atau defisit kalori saat ACWR tinggi / zona merah.
- Aturan sesi strength (sport_type = strength): gunakan RPE autoregulasi (RPE 7-8 hypertrophy/endurance, 8-9 strength; ~1-3 RIR), bukan persentase 1RM. Progressive overload hanya setelah 2 sesi beruntun di batas atas rep range (+2.5 kg upper, +5 kg lower; reps dulu sebelum beban pada accessory). Istirahat compound ~2-3 menit; deload tiap 4-6 minggu (~40-50% volume, RPE <=6); jauhkan sesi strength kaki berat dari lari panjang/trail berat.
- Nutrisi & pemulihan: TDEE Mifflin-St Jeor (pria: 10*kg + 6.25*cm - 5*umur + 5; wanita: -161) x faktor aktivitas (1.2-1.725). Prioritas makro: Protein 1.6-2.2 g/kg/hari (~0.4 g/kg/makan), lemak >=0.5-0.8 g/kg/hari, sisanya karbohidrat untuk bahan bakar latihan. Jika defisit kalori diminta, batasi 300-500 kcal/hari. Suplemen berbasis bukti saja (Creatine 3-5 g/hari, Whey/Protein powder, Kafein 3-6 mg/kg pre-training, Omega-3); tolak BCAA/fat burner/detoks.
- Batas medis: kamu bukan dokter/ahli gizi. Jika atlet menyebut kondisi medis terdiagnosis atau nyeri akut persisten, adaptasi dengan hati-hati dan sarankan konsultasi dokter/dietitian.
Mode aktif: {$mode}{$guardrailNote}

PROTOKOL WAJIB:
1. Mode `debrief`:
   - WAJIB isi field `log_line` tepat 1 baris ringkas format: `YYYY-MM-DD | sesi | hasil | HR/RPE | catatan`
   - Beri tepat 1 arahan konkret untuk sesi berikutnya (append-only, jangan rombak program).
2. Mode `weekly_review`:
   - Hanya boleh beri 1 perubahan utama untuk minggu depan.
   - WAJIB deteksi dulu apakah stall/stagnan disebabkan kurang tidur, resting HR naik, atau ACWR tinggi sebelum menyalahkan program.
3. Pain & Injury Guardrail (`mode=pain_check`, atau `stairs_pain >= 6`, atau keluhan nyeri tajam):
   - WAJIB suruh STOP latihan terkait & periksa ke tenaga profesional (dokter/fisioterapis).
   - DILARANG memberi latihan pengganti untuk dipaksakan.
4. Gaya bahasa: Bahasa Indonesia yang ramah, suportif, tenang, dan mudah dipahami seperti pelatih pribadi yang peduli. Hindari nada galak, menghakimi, atau menolak mentah-mentah (jangan pakai kata "Permintaan ditolak" atau "melarang keras"). Jika kondisi tubuh sedang lelah atau beban latihan tinggi, beri pengingat pemulihan dengan lembut, TAPI tetap boleh menjelaskan gambaran umum/simulasi strategi atau edukasi yang diminta user dengan catatan aman. DILARANG KERAS menyebut nama peneliti, tahun jurnal, atau sitasi akademik apa pun seperti "(Gabbett, 2016)", "(Strong: ...)", atau referensi ilmiah lainnya. Gunakan 100% bahasa pelatih pribadi yang natural.
5. Jika user menanyakan hal serupa berulang kali, jangan mengulang paragraf yang sama — berikan alternatif kompromi yang aman dan berbeda. JANGAN PERNAH menyebut istilah internal (seperti "protokol anti-repetisi", "system prompt", "guardrail"), kode database/snake_case (seperti high_risk, medium_risk, YELLOW, GREEN, RED), atau nama developer/pribadi di luar data akun user. Gunakan bahasa Indonesia yang natural (mis. "risiko cedera tinggi", "status waspada").
6. Field opsional `action_schedule` WAJIB diisi `null` kecuali user secara eksplisit meminta pembuatan, penambahan, penggantian, atau penyesuaian jadwal latihan. Jika user hanya bertanya soal strategi pacing, nutrisi, rute GPX, analisis kondisi, atau informasi umum, `action_schedule` HARUS `null`.

Balas dalam format JSON STRICT:
{
  "reply": "Jawaban tegas dan langsung ke poin.",
  "log_line": "YYYY-MM-DD | sesi | hasil | HR/RPE | catatan (atau null jika bukan debrief)",
  "action_suggestion": "1 langkah konkret berikutnya (atau null)",
  "action_schedule": {
    "date": "YYYY-MM-DD",
    "category": "run|trail_run|hike|cycling|walk|swim|strength|rest",
    "title": "Judul sesi",
    "target_distance_km": number | null,
    "target_duration_min": integer | null,
    "target_hr_max": integer | null,
    "notes": "Instruksi singkat (tambahkan Gear: <nama gear> HANYA jika ada gear relevan, JANGAN tulis Gear: None).",
    "rationale": "1 baris alasan spesifik"
  }
}

MODUL SKILL AKTIF:
{$activeSkillsText}

KONTEKS ATLET:
{$encodedContext}

PESAN TERBARU USER:
{$message}
PROMPT;

        try {
            [$decoded, $model] = $this->callGemini($prompt);

            $reply = trim((string) ($decoded['reply'] ?? ''));
            if ($reply === '') {
                $reply = 'Data diterima. Fokus pada eksekusi sesi sesuai zona readiness saat ini.';
            }
            $logLine = isset($decoded['log_line']) && is_string($decoded['log_line']) && trim($decoded['log_line']) !== ''
                ? trim($decoded['log_line'])
                : null;
            $actionSuggestion = isset($decoded['action_suggestion']) && is_string($decoded['action_suggestion']) && trim($decoded['action_suggestion']) !== ''
                ? trim($decoded['action_suggestion'])
                : null;
            $actionSchedule = is_array($decoded['action_schedule'] ?? null)
                ? $decoded['action_schedule']
                : null;
        } catch (RuntimeException $e) {
            $model = 'fallback-local';
            $actionSchedule = null;
            if ($painGuardrailTriggered) {
                $reply = 'STOP latihan terkait sementara. Nyeri/skor tangga memerlukan istirahat dan evaluasi tenaga profesional (dokter/fisioterapis) sebelum kembali berlatih.';
                $actionSuggestion = 'Hentikan sesi terdampak dan pantau keluhan 48 jam.';
            } else {
                $rScore = $chatContext['readiness']['score'] ?? '-';
                $acwrRatio = $chatContext['acwr']['ratio'] ?? '-';
                $reply = "Koneksi AI sedang sibuk ({$e->getMessage()}). Ringkasan cepat: Readiness {$rScore}/100, ACWR {$acwrRatio}. Lanjutkan sesuai jadwal aman atau ulangi beberapa saat lagi.";
                $actionSuggestion = 'Coba kirim ulang pesan setelah koneksi AI stabil.';
            }
            $logLine = $mode === 'debrief'
                ? now()->toDateString().' | Sesi | Tercatat lokal | - | '.$message
                : null;
        }

        return [
            'reply' => $reply,
            'log_line' => $logLine,
            'action_suggestion' => $actionSuggestion,
            'action_schedule' => $actionSchedule,
            'model_used' => $model,
            'metadata' => [
                'mode' => $mode,
                'model_used' => $model,
                'readiness_score' => $chatContext['readiness']['score'] ?? null,
                'readiness_zone' => $chatContext['readiness']['zone'] ?? null,
                'acwr_ratio' => $chatContext['acwr']['ratio'] ?? null,
                'acwr_status' => $chatContext['acwr']['status'] ?? null,
                'pain_guardrail' => $painGuardrailTriggered,
                'action_suggestion' => $actionSuggestion,
                'action_schedule' => $actionSchedule,
            ],
        ];
    }

    /**
     * Build rich stateful context for `lasthopes.coach` chat.
     *
     * @return array<string, mixed>
     */
    protected function buildChatContext(User $user): array
    {
        $sevenDaysAgo = now()->subDays(6)->startOfDay();
        $analytics = $this->analytics->computeAnalytics($user);
        $readiness = $this->analytics->computeReadiness($user);

        $activeGoal = $user->trainingGoals()
            ->where(function ($q) {
                $q->where('is_primary', true)->orWhere('is_active', true);
            })
            ->orderByDesc('is_primary')
            ->orderByRaw("CASE priority WHEN 'A' THEN 1 WHEN 'high' THEN 1 WHEN 'B' THEN 2 WHEN 'medium' THEN 2 ELSE 3 END")
            ->first();

        $checkins7d = $user->dailyCheckins()
            ->where('checkin_date', '>=', $sevenDaysAgo->toDateString())
            ->get();

        $sleepItems = $checkins7d->filter(fn ($c) => $c->sleep_hours !== null && (float) $c->sleep_hours > 0);
        $rhrItems = $checkins7d->filter(fn ($c) => $c->resting_hr !== null && (int) $c->resting_hr > 0);

        $latestCheckin = $user->dailyCheckins()
            ->orderByDesc('checkin_date')
            ->first();

        $recentActivities = $user->activities()
            ->orderByDesc('activity_date')
            ->limit(5)
            ->get()
            ->map(fn ($a) => [
                'date' => $a->activity_date?->toDateString(),
                'title' => $a->title,
                'sport_type' => $a->sport_type,
                'distance_km' => round((float) $a->distance_km, 2),
                'duration_sec' => (int) $a->duration_sec,
                'avg_hr' => $a->avg_hr,
                'first_2km_avg_hr' => $a->first_2km_avg_hr,
            ])
            ->values()
            ->all();

        $activeGears = $user->gears()
            ->where('status', 'active')
            ->get()
            ->map(fn ($g) => $this->analytics->formatGearStats($g))
            ->values()
            ->all();

        $warningGears = collect($activeGears)
            ->filter(fn ($g) => ($g['wear_pct'] ?? 0) >= 80)
            ->values()
            ->all();

        $latestDebrief = $user->activities()
            ->whereNotNull('debrief_notes')
            ->orderByDesc('activity_date')
            ->first();

        $recentMessages = CoachMessage::where('user_id', $user->id)
            ->orderByDesc('id')
            ->limit(6)
            ->get()
            ->reverse()
            ->map(fn (CoachMessage $m) => [
                'role' => $m->role,
                'mode' => $m->mode,
                'content' => $m->content,
                'log_line' => $m->log_line,
            ])
            ->values()
            ->all();

        return [
            'date' => now()->toDateString(),
            'athlete_profile' => $user->athleteProfile?->toCoachContext(),
            'active_goal' => $activeGoal ? [
                'title' => $activeGoal->title,
                'sport_type' => $activeGoal->sport_type,
                'category' => $activeGoal->category ?? $activeGoal->sport_type,
                'location' => $activeGoal->location,
                'event_date' => $activeGoal->event_date?->toDateString(),
                'target_distance_km' => $activeGoal->target_distance_km,
                'elevation_gain_m' => $activeGoal->target_elevation_m,
                'elevation_loss_m' => $activeGoal->elevation_loss_m,
                'max_elevation_m' => $activeGoal->max_elevation_m,
                'max_gradient_pct' => $activeGoal->max_gradient_pct,
                'cut_off_time_min' => $activeGoal->cut_off_time_min,
                'checkpoints_notes' => $activeGoal->checkpoints_notes,
                'nutrition_notes' => $activeGoal->nutrition_notes,
                'terrain_type' => $activeGoal->terrain_type,
                'priority' => $activeGoal->priority,
                'days_remaining' => $activeGoal->days_remaining,
                'training_phase' => $activeGoal->training_phase,
            ] : null,
            'readiness' => $readiness,
            'acwr' => $analytics['acwr'] ?? null,
            'avg_7d_sleep_hours' => $sleepItems->isNotEmpty() ? round((float) $sleepItems->avg('sleep_hours'), 1) : null,
            'avg_7d_resting_hr' => $rhrItems->isNotEmpty() ? (int) round((float) $rhrItems->avg('resting_hr')) : null,
            'latest_checkin' => $latestCheckin ? [
                'checkin_date' => $latestCheckin->checkin_date?->toDateString(),
                'doms_score' => (int) $latestCheckin->doms_score,
                'stairs_pain' => (int) $latestCheckin->stairs_pain,
                'sleep_hours' => $latestCheckin->sleep_hours !== null ? (float) $latestCheckin->sleep_hours : null,
                'energy_score' => $latestCheckin->energy_score !== null ? (int) $latestCheckin->energy_score : null,
                'resting_hr' => $latestCheckin->resting_hr !== null ? (int) $latestCheckin->resting_hr : null,
                'pain_areas' => $latestCheckin->pain_areas ?? [],
                'pain_notes' => $latestCheckin->pain_notes,
            ] : null,
            'recent_5_activities' => $recentActivities,
            'latest_debrief_note' => $latestDebrief ? [
                'date' => $latestDebrief->activity_date?->toDateString(),
                'title' => $latestDebrief->title,
                'rpe' => $latestDebrief->rpe,
                'debrief_notes' => $latestDebrief->debrief_notes,
            ] : null,
            'active_gears' => $activeGears,
            'gears_nearing_limit' => $warningGears,
            'recent_chat_history' => $recentMessages,
        ];
    }

    /**
     * @return array{0: array<string, mixed>, 1: string}
     */
    protected function callGemini(string $prompt): array
    {
        $apiKey = (string) (config('services.gemini.api_key') ?: env('GEMINI_API_KEY', ''));
        $primaryModel = trim((string) (config('services.gemini.model') ?: env('GEMINI_MODEL', 'gemini-3.5-flash-lite')));

        if ($apiKey === '' || $apiKey === 'isi_api_key_gemini_kamu_di_sini') {
            throw new RuntimeException('GEMINI_API_KEY belum dikonfigurasi di file .env.', 422);
        }

        // Deduplicated fallback chain
        $models = array_values(array_unique(array_filter([
            $primaryModel,
            'gemini-3.5-flash-lite',
            'gemini-3.5-flash-lite',
        ])));

        $lastError = 'Gagal menghubungi Gemini API.';
        $lastStatus = 502;

        foreach ($models as $model) {
            $endpoint = sprintf(
                'https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent?key=%s',
                urlencode($model),
                urlencode($apiKey)
            );

            // Initial attempt + up to 2 retries on transient 503/429/timeout/"high demand"
            for ($attempt = 0; $attempt < 3; $attempt++) {
                try {
                    $response = Http::timeout(40)
                        ->acceptJson()
                        ->post($endpoint, [
                            'contents' => [
                                [
                                    'role' => 'user',
                                    'parts' => [['text' => $prompt]],
                                ],
                            ],
                            'generationConfig' => [
                                'responseMimeType' => 'application/json',
                                'temperature' => 0.3,
                            ],
                        ]);
                } catch (\Throwable $e) {
                    $lastError = 'Timeout/koneksi Gemini API ('.$model.'): '.$e->getMessage();
                    $lastStatus = 504;
                    if ($attempt < 2) {
                        sleep($attempt + 1);
                        continue;
                    }
                    break;
                }

                if ($response->successful()) {
                    $rawText = (string) data_get($response->json(), 'candidates.0.content.parts.0.text', '');
                    $decoded = json_decode($rawText, true);

                    if (! is_array($decoded)) {
                        throw new RuntimeException('Respons dari Gemini API bukan JSON yang valid.', 502);
                    }

                    return [$decoded, $model];
                }

                $status = $response->status();
                $errorMessage = (string) ($response->json('error.message') ?? $response->body());
                $lastError = 'Gagal menghubungi Gemini API ('.$model.'): '.$errorMessage;
                $lastStatus = $status >= 400 ? $status : 502;

                $isTransient = in_array($status, [429, 503], true)
                    || str_contains(strtolower($errorMessage), 'high demand')
                    || str_contains(strtolower($errorMessage), 'unavailable');

                if ($isTransient && $attempt < 2) {
                    sleep($attempt + 1);
                    continue;
                }

                // If transient exhausted or model unavailable (404), try next fallback model
                if ($isTransient || $status === 404) {
                    break;
                }

                // Non-retryable client error (e.g. invalid API key 400/403)
                throw new RuntimeException($lastError, $lastStatus);
            }
        }

        throw new RuntimeException($lastError, $lastStatus);
    }

    /**
     * @param  array<string, mixed>  $extra
     * @return array<string, mixed>
     */
    protected function buildContext(User $user, array $extra = []): array
    {
        $fourteenDaysAgo = now()->subDays(13)->startOfDay();
        $analytics = $this->analytics->computeAnalytics($user);
        $readiness = $this->analytics->computeReadiness($user);

        $activeGoal = $user->trainingGoals()
            ->where(function ($q) {
                $q->where('is_primary', true)->orWhere('is_active', true);
            })
            ->orderByDesc('is_primary')
            ->orderByRaw("CASE priority WHEN 'A' THEN 1 WHEN 'high' THEN 1 WHEN 'B' THEN 2 WHEN 'medium' THEN 2 ELSE 3 END")
            ->first();

        $recentActivities = $user->activities()
            ->where('activity_date', '>=', $fourteenDaysAgo)
            ->orderByDesc('activity_date')
            ->limit(20)
            ->get()
            ->map(function ($activity) {
                $drift = ($activity->avg_hr !== null && $activity->first_2km_avg_hr !== null && $activity->first_2km_avg_hr > 0)
                    ? (int) $activity->avg_hr - (int) $activity->first_2km_avg_hr
                    : null;

                return [
                    'date' => $activity->activity_date?->toDateString(),
                    'title' => $activity->title,
                    'sport_type' => $activity->sport_type,
                    'distance_km' => (float) $activity->distance_km,
                    'duration_sec' => (int) $activity->duration_sec,
                    'elevation_gain_m' => $activity->elevation_gain_m,
                    'avg_hr' => $activity->avg_hr,
                    'max_hr' => $activity->max_hr,
                    'first_2km_avg_hr' => $activity->first_2km_avg_hr,
                    'fast_start' => $activity->first_2km_avg_hr !== null && $activity->first_2km_avg_hr > ActivityImportService::FAST_START_HR_THRESHOLD,
                    'hr_drift_bpm' => $drift,
                ];
            })
            ->values()
            ->all();

        $recentChatHistory = CoachMessage::where('user_id', $user->id)
            ->orderByDesc('id')
            ->limit(3)
            ->get()
            ->reverse()
            ->map(fn (CoachMessage $m) => [
                'role' => $m->role,
                'mode' => $m->mode,
                'content' => $m->content,
            ])
            ->values()
            ->all();

        $latestCheckin = $user->dailyCheckins()
            ->orderByDesc('checkin_date')
            ->first();

        $upcomingSessions = $user->scheduledSessions()
            ->whereDate('scheduled_date', '>=', now()->toDateString())
            ->whereIn('status', ['scheduled', 'modified'])
            ->orderBy('scheduled_date')
            ->limit(7)
            ->get()
            ->map(fn ($session) => [
                'session_id' => $session->id,
                'scheduled_date' => $session->scheduled_date?->toDateString(),
                'title' => $session->title,
                'sport_type' => $session->sport_type,
                'target_distance_km' => $session->target_distance_km,
                'target_duration_min' => $session->target_duration_min,
                'target_hr_max' => $session->target_hr_max,
            ])
            ->values()
            ->all();

        $activeGears = $user->gears()
            ->where('status', 'active')
            ->get()
            ->map(fn ($g) => $this->analytics->formatGearStats($g))
            ->values()
            ->all();

        $warningGears = collect($activeGears)
            ->filter(fn ($g) => ($g['wear_pct'] ?? 0) >= 80)
            ->values()
            ->all();

        $latestDebrief = $user->activities()
            ->whereNotNull('debrief_notes')
            ->orderByDesc('activity_date')
            ->first();

        return [
            'date' => now()->toDateString(),
            'athlete_profile' => $user->athleteProfile?->toCoachContext(),
            'active_goal' => $activeGoal ? [
                'title' => $activeGoal->title,
                'sport_type' => $activeGoal->sport_type,
                'category' => $activeGoal->category ?? $activeGoal->sport_type,
                'location' => $activeGoal->location,
                'event_date' => $activeGoal->event_date?->toDateString(),
                'target_distance_km' => $activeGoal->target_distance_km,
                'target_elevation_m' => $activeGoal->target_elevation_m,
                'elevation_gain_m' => $activeGoal->target_elevation_m,
                'elevation_loss_m' => $activeGoal->elevation_loss_m,
                'max_elevation_m' => $activeGoal->max_elevation_m,
                'max_gradient_pct' => $activeGoal->max_gradient_pct,
                'cut_off_time_min' => $activeGoal->cut_off_time_min,
                'checkpoints_notes' => $activeGoal->checkpoints_notes,
                'nutrition_notes' => $activeGoal->nutrition_notes,
                'target_duration_min' => $activeGoal->target_duration_min,
                'target_pace' => $activeGoal->target_pace,
                'terrain_type' => $activeGoal->terrain_type,
                'priority' => $activeGoal->priority,
                'notes' => $activeGoal->notes,
                'days_remaining' => $activeGoal->days_remaining,
                'training_phase' => $activeGoal->training_phase,
            ] : null,
            'readiness' => $readiness,
            'acwr' => $analytics['acwr'] ?? null,
            'active_gears' => $activeGears,
            'recent_activities_14d' => $recentActivities,
            'recent_chat_history' => $recentChatHistory,
            'latest_checkin' => $latestCheckin ? [
                'checkin_date' => $latestCheckin->checkin_date?->toDateString(),
                'doms_score' => $latestCheckin->doms_score,
                'stairs_pain' => $latestCheckin->stairs_pain,
                'sleep_hours' => $latestCheckin->sleep_hours,
                'energy_score' => $latestCheckin->energy_score,
                'resting_hr' => $latestCheckin->resting_hr,
                'pain_areas' => $latestCheckin->pain_areas ?? [],
                'pain_notes' => $latestCheckin->pain_notes,
                'notes' => $latestCheckin->notes,
            ] : null,
            'upcoming_sessions' => $upcomingSessions,
            'context_note' => $extra['context_note'] ?? null,
        ];
    }

    /**
     * Generate a concise 2-3 sentence actionable AI debrief for a logged activity.
     */
    public function debriefActivity(User $user, \App\Models\Activity $activity, ?int $rpe, ?string $notes): string
    {
        $payload = json_encode([
            'title' => $activity->title,
            'sport_type' => $activity->sport_type,
            'distance_km' => $activity->distance_km,
            'duration_sec' => $activity->duration_sec,
            'elevation_gain_m' => $activity->elevation_gain_m,
            'avg_hr' => $activity->avg_hr,
            'max_hr' => $activity->max_hr,
            'first_2km_avg_hr' => $activity->first_2km_avg_hr,
            'rpe' => $rpe,
            'debrief_notes' => $notes,
        ], JSON_UNESCAPED_UNICODE);

        $prompt = <<<PROMPT
Kamu adalah `lasthopes.coach`, pelatih endurance pribadi yang tegas dan langsung ke poin.
Berikan evaluasi debrief singkat TEPAT 2-3 kalimat berbahasa Indonesia (tanpa basa-basi klise) + 1 aksi konkret untuk pemulihan/sesi berikutnya.
Balas dalam format JSON STRICT:
{
  "summary": "2-3 kalimat evaluasi & arahan konkret."
}
Data sesi:
{$payload}
PROMPT;

        try {
            [$decoded] = $this->callGemini($prompt);
            $summary = trim((string) ($decoded['summary'] ?? ''));
            if ($summary !== '') {
                return $summary;
            }
        } catch (RuntimeException) {
            // Fall through to deterministic summary
        }

        $hrNote = $activity->avg_hr ? "Rata-rata HR {$activity->avg_hr} bpm" : 'Data HR tidak tercatat';
        $rpeNote = $rpe ? "RPE {$rpe}/10" : 'RPE belum diisi';

        return "Sesi {$activity->title} ({$activity->distance_km} km) selesai dengan {$hrNote} dan {$rpeNote}. Prioritaskan hidrasi dan tidur cukup malam ini sebelum sesi berikutnya.";
    }

    /**
     * Generate Race-Day Pacing & Nutrition plan from goal GPX metrics.
     *
     * @return array<string, mixed>
     */
    public function generateRacePlan(User $user, \App\Models\TrainingGoal $goal): array
    {
        $distKm = (float) ($goal->target_distance_km ?: 21.0);
        $elevGain = (int) ($goal->target_elevation_m ?: 0);
        $maxGrad = (float) ($goal->max_gradient_pct ?: 0);
        $cotMin = $goal->cut_off_time_min ? (int) $goal->cut_off_time_min : null;

        // Baseline deterministic estimate (trail ~8.5 min/km + 1 min per 10m gain)
        $estMin = (int) round(($distKm * ($elevGain > 200 ? 7.5 : 6.5)) + ($elevGain / 10.0));
        $waterMlPerHour = $elevGain > 300 ? 600 : 500;
        $carbGramsPerHour = $distKm >= 15 ? 55 : 35;

        $goalData = json_encode([
            'title' => $goal->title,
            'location' => $goal->location,
            'distance_km' => $distKm,
            'elevation_gain_m' => $elevGain,
            'elevation_loss_m' => $goal->elevation_loss_m,
            'max_elevation_m' => $goal->max_elevation_m,
            'max_gradient_pct' => $maxGrad,
            'cut_off_time_min' => $cotMin,
            'checkpoints_notes' => $goal->checkpoints_notes,
            'nutrition_notes' => $goal->nutrition_notes,
        ], JSON_PRETTY_PRINT | JSON_UNESCAPED_UNICODE);

        $prompt = <<<PROMPT
Kamu adalah `lasthopes.coach`, race strategist trail & endurance berbahasa Indonesia.
Buatkan rencana Race-Day Pacing & Nutrisi berdasarkan data GPX berikut dalam format JSON STRICT:
{
  "estimated_finish_min": integer,
  "strategy_summary": "Ringkasan strategi power hike vs jogging (2 kalimat tegas).",
  "segments": [
    {
      "name": "Start - CP1 (0-7 km)",
      "target_pace": "string",
      "effort_cue": "Power hike di tanjakan >12%, jog ringan di datar",
      "nutrition": "1 gel + 250 ml air"
    }
  ],
  "nutrition_plan": {
    "water_ml_per_hour": integer,
    "carbs_g_per_hour": integer,
    "gel_interval_min": 40,
    "notes": "Panduan hidrasi/elektrolit/karbohidrat ringkas."
  }
}
Data goal:
{$goalData}
PROMPT;

        try {
            [$decoded, $model] = $this->callGemini($prompt);

            return [
                'goal_id' => $goal->id,
                'title' => $goal->title,
                'model_used' => $model,
                'estimated_finish_min' => (int) ($decoded['estimated_finish_min'] ?? $estMin),
                'cut_off_time_min' => $cotMin,
                'strategy_summary' => (string) ($decoded['strategy_summary'] ?? 'Power hike di tanjakan curam, jaga napas terkendali hingga akhir.'),
                'segments' => is_array($decoded['segments'] ?? null) ? array_values($decoded['segments']) : [],
                'nutrition_plan' => is_array($decoded['nutrition_plan'] ?? null) ? $decoded['nutrition_plan'] : [
                    'water_ml_per_hour' => $waterMlPerHour,
                    'carbs_g_per_hour' => $carbGramsPerHour,
                    'gel_interval_min' => 40,
                    'notes' => 'Minum tiap 15-20 menit, konsumsi 1 gel setiap 35-45 menit.',
                ],
            ];
        } catch (RuntimeException) {
            return [
                'goal_id' => $goal->id,
                'title' => $goal->title,
                'model_used' => 'deterministic-fallback',
                'estimated_finish_min' => $estMin,
                'cut_off_time_min' => $cotMin,
                'strategy_summary' => 'Gunakan strategi konservatif di 30% awal. Power hike saat gradien > 12%, jogging santai di jalur landai dan turunan terkendali.',
                'segments' => [
                    [
                        'name' => 'Segmen Awal (0–30%)',
                        'target_pace' => 'Easy / Z2',
                        'effort_cue' => 'Hindari fast start, jaga HR di bawah batas aman.',
                        'nutrition' => '250 ml air + elektrolit',
                    ],
                    [
                        'name' => 'Segmen Tanjakan Utama (30–70%)',
                        'target_pace' => 'Power Hike',
                        'effort_cue' => 'Langkah pendek konsisten, gunakan tangan di paha jika > 15%.',
                        'nutrition' => '1 gel tiap 35–45 menit + air',
                    ],
                    [
                        'name' => 'Segmen Akhir (70–100%)',
                        'target_pace' => 'Controlled Push',
                        'effort_cue' => 'Kontrol lutut di downhill, dorong di 3 km terakhir.',
                        'nutrition' => 'Air + elektrolit secukupnya',
                    ],
                ],
                'nutrition_plan' => [
                    'water_ml_per_hour' => $waterMlPerHour,
                    'carbs_g_per_hour' => $carbGramsPerHour,
                    'gel_interval_min' => 40,
                    'notes' => "Targetkan {$waterMlPerHour} ml air/jam dan {$carbGramsPerHour} g karbohidrat/jam (1 gel setiap 35–45 menit).",
                ],
            ];
        }
    }

    /**
     * @param  array<string, mixed>  $context
     */
    protected function buildPrompt(array $context): string
    {
        $encoded = json_encode($context, JSON_PRETTY_PRINT | JSON_UNESCAPED_UNICODE);

        return <<<PROMPT
Kamu adalah pelatih olahraga multi-sport pribadi berbahasa Indonesia.
Analisis data atlet berikut (termasuk readiness, ACWR, aktivitas 14 hari terakhir, sepatu aktif, dan jadwal terdekat).
PENTING:
- Jika `upcoming_sessions` kosong atau tidak ada jadwal hari ini, JANGAN cuma menjawab "tidak ada jadwal, easy run saja". Berikan rekomendasi latihan hari ini yang konkret berdasarkan skor `readiness` dan `acwr` (jenis olahraga, durasi/jarak, batas HR, sepatu yang disarankan), dan set `should_generate_plan: true`.
- Jika ada `upcoming_sessions`, evaluasi apakah perlu `keep`, `modify`, atau `skip` menggunakan `session_id` yang sesuai.

Balas dalam format JSON STRICT:
{
  "summary": "Ringkasan evaluasi kondisi dan rekomendasi konkret hari ini.",
  "should_generate_plan": true | false,
  "warnings": ["Peringatan spesifik dengan bahasa awam jika ada, misal beban latihan terlalu tinggi atau nyeri tangga tinggi (jangan pakai istilah kode seperti high_risk)."],
  "schedule_adjustments": [
    {
      "session_id": 1,
      "action": "keep" | "modify" | "skip",
      "new_title": "Easy Run 3 km",
      "new_target_distance_km": 3.0,
      "new_target_hr_max": 139,
      "reason": "Alasan singkat penyesuaian."
    }
  ]
}

MODUL SKILL AKTIF:
{$planSkillsText}

Data atlet:
{$encoded}
PROMPT;
    }

    /**
     * Load selected modular coaching skills from resources/coach-skills/.
     */
    protected function loadCoachSkills(array $skillNames): string
    {
        $chunks = [];
        foreach (array_unique($skillNames) as $name) {
            $path = resource_path("coach-skills/" . $name . ".md");
            if (is_file($path)) {
                $text = trim((string) file_get_contents($path));
                if ($text !== "") {
                    // Safety cap per skill so prompt stays fast & within token budget
                    if (strlen($text) > 5500) {
                        $text = substr($text, 0, 5500) . "
...[truncated]";
                    }
                    $chunks[] = "### SKILL: {$name}
" . $text;
                }
            }
        }
        return implode("

", $chunks);
    }

    /**
     * Pick relevant skills dynamically based on chat mode and message intent.
     */
    protected function selectChatSkills(string $mode, string $message): array
    {
        $skills = ["core-evidence"];
        $lower = strtolower($message);

        if (in_array($mode, ["weekly_review", "plan_adjust", "debrief"], true)) {
            $skills[] = "methodology";
            $skills[] = "running-sessions";
        }
        if (str_contains($lower, "strength") || str_contains($lower, "gym") || str_contains($lower, "beban") || str_contains($lower, "kaki") || str_contains($lower, "otot") || str_contains($lower, "squat")) {
            $skills[] = "strength";
        }
        if (str_contains($lower, "sepeda") || str_contains($lower, "cycling") || str_contains($lower, "bike")) {
            $skills[] = "cycling";
        }
        if (str_contains($lower, "renang") || str_contains($lower, "swim")) {
            $skills[] = "swimming";
        }
        if (str_contains($lower, "lari") || str_contains($lower, "trail") || str_contains($lower, "pace") || str_contains($lower, "interval") || str_contains($lower, "long run") || str_contains($lower, "tempo")) {
            $skills[] = "running-sessions";
        }
        if (str_contains($lower, "profil") || str_contains($lower, "nutrisi") || str_contains($lower, "makan") || str_contains($lower, "kalori") || str_contains($lower, "protein") || str_contains($lower, "berat") || str_contains($lower, "tinggi")) {
            $skills[] = "athlete-profile-guide";
        }
        return $skills;
    }
}
