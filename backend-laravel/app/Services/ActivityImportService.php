<?php

namespace App\Services;

use App\Models\Activity;
use App\Models\Gear;
use App\Models\ScheduledSession;
use App\Models\User;
use Carbon\Carbon;
use Illuminate\Http\UploadedFile;
use Illuminate\Support\Facades\Storage;
use InvalidArgumentException;
use SimpleXMLElement;

class ActivityImportService
{
    public const FAST_START_HR_THRESHOLD = 139;

    /**
     * Import an activity file (.gpx, .tcx, or .csv Strava export).
     *
     * @param  array<string, mixed>  $meta
     * @return array{imported_count: int, activities: array<int, array<string, mixed>>}
     */
    public function import(User $user, UploadedFile $file, array $meta = []): array
    {
        $extension = strtolower($file->getClientOriginalExtension());

        if (! in_array($extension, ['gpx', 'tcx', 'csv'], true)) {
            throw new InvalidArgumentException('Format file tidak didukung. Gunakan file .gpx, .tcx, atau .csv.');
        }

        $storedPath = $file->store("activities/{$user->id}", 'local');
        $content = Storage::disk('local')->get($storedPath);

        if ($content === null || trim($content) === '') {
            throw new InvalidArgumentException('File yang diunggah kosong.');
        }

        $parsedList = match ($extension) {
            'gpx' => [$this->parseGpx($content)],
            'tcx' => [$this->parseTcx($content)],
            'csv' => $this->parseCsv($content),
        };

        $userGears = $user->gears()->get();
        $activities = [];

        foreach ($parsedList as $parsed) {
            $distanceKm = round((float) ($parsed['distance_km'] ?? 0), 3);
            $durationSec = (int) ($parsed['duration_sec'] ?? 0);
            $avgPaceSecPerKm = $distanceKm > 0 && $durationSec > 0
                ? (int) round($durationSec / $distanceKm)
                : null;

            $first2kmAvgHr = $parsed['first_2km_avg_hr'] ?? null;
            $activityDateStr = $parsed['activity_date'] ?? now()->utc()->toDateTimeString();
            $activityCarbon = Carbon::parse($activityDateStr)->utc();
            $sportType = $meta['sport_type'] ?? $parsed['sport_type'] ?? 'run';

            // Auto-match gear from CSV "Perlengkapan Aktivitas" / "Activity Gear" if gear_id not provided
            $gearId = $meta['gear_id'] ?? $this->matchGearId($userGears, $parsed['gear_name'] ?? null);

            $payload = [
                'gear_id' => $gearId,
                'scheduled_session_id' => $meta['scheduled_session_id'] ?? null,
                'source' => $extension,
                'title' => $meta['title'] ?? $parsed['title'] ?? pathinfo($file->getClientOriginalName(), PATHINFO_FILENAME),
                'sport_type' => $sportType,
                'activity_date' => $activityCarbon->toDateTimeString(),
                'distance_km' => $distanceKm,
                'duration_sec' => $durationSec,
                'avg_pace_sec_per_km' => $avgPaceSecPerKm,
                'elevation_gain_m' => $parsed['elevation_gain_m'] ?? null,
                'avg_hr' => $parsed['avg_hr'] ?? null,
                'max_hr' => $parsed['max_hr'] ?? null,
                'first_2km_avg_hr' => $first2kmAvgHr,
                'calories' => $parsed['calories'] ?? null,
                'splits_json' => $parsed['splits_json'] ?? null,
                'raw_file_path' => $storedPath,
                'notes' => $meta['notes'] ?? $parsed['notes'] ?? null,
            ];

            // Cross-source duplicate check: same sport_type, ±5 min, ±0.15 km
            $duplicate = $this->findDuplicateActivity($user, $sportType, $activityCarbon, $distanceKm);

            if ($duplicate) {
                $fillUpdates = [];
                foreach (['gear_id', 'elevation_gain_m', 'avg_hr', 'max_hr', 'first_2km_avg_hr', 'calories', 'avg_pace_sec_per_km', 'splits_json', 'notes'] as $field) {
                    if ($duplicate->{$field} === null && $payload[$field] !== null) {
                        $fillUpdates[$field] = $payload[$field];
                    }
                }
                if (! empty($fillUpdates)) {
                    $duplicate->update($fillUpdates);
                    $duplicate->refresh();
                }
                $activity = $duplicate;
            } else {
                $matchedSchedule = ScheduledSession::where('user_id', $user->id)
                    ->whereDate('scheduled_date', $activityCarbon->toDateString())
                    ->first();

                if ($matchedSchedule) {
                    $payload['matched_schedule_id'] = $matchedSchedule->id;
                }

                $activity = Activity::create(array_merge(['user_id' => $user->id], $payload));

                // Auto-mark planned/scheduled session on the same date as completed
                if ($matchedSchedule && in_array($matchedSchedule->status, ['planned', 'scheduled'], true)) {
                    $matchedSchedule->update(['status' => 'completed']);
                }
            }

            $activities[] = [
                'id' => $activity->id,
                'title' => $activity->title,
                'sport_type' => $activity->sport_type,
                'activity_date' => $activity->activity_date?->utc()->format('Y-m-d\TH:i:s\Z'),
                'distance_km' => round((float) $activity->distance_km, 3),
                'duration_sec' => (int) $activity->duration_sec,
                'avg_pace_sec_per_km' => $activity->avg_pace_sec_per_km !== null ? (int) $activity->avg_pace_sec_per_km : null,
                'elevation_gain_m' => $activity->elevation_gain_m !== null ? round((float) $activity->elevation_gain_m, 1) : null,
                'avg_hr' => $activity->avg_hr !== null ? (int) $activity->avg_hr : null,
                'max_hr' => $activity->max_hr !== null ? (int) $activity->max_hr : null,
                'first_2km_avg_hr' => $activity->first_2km_avg_hr !== null ? (int) $activity->first_2km_avg_hr : null,
                'fast_start_warning' => $activity->first_2km_avg_hr !== null && $activity->first_2km_avg_hr > self::FAST_START_HR_THRESHOLD,
                'deduplicated' => $duplicate !== null,
            ];
        }

        return [
            'imported_count' => count($activities),
            'activities' => $activities,
        ];
    }

    /**
     * Parse a Strava CSV export (Indonesian & English headers, supports duplicate header names).
     *
     * @return array<int, array<string, mixed>>
     */
    public function parseCsv(string $csvContent): array
    {
        // Strip UTF-8 BOM from the beginning of content if present
        $csvContent = preg_replace('/^\xEF\xBB\xBF/', '', $csvContent) ?? $csvContent;
        $lines = preg_split('/\r\n|\r|\n/', trim($csvContent));

        if (! $lines || count($lines) < 2) {
            throw new InvalidArgumentException('File CSV tidak memiliki baris data.');
        }

        $rawHeaders = str_getcsv(array_shift($lines), ',', '"', '\\');
        $normalizedHeaders = array_map(
            fn ($h) => strtolower(trim(preg_replace('/^\xEF\xBB\xBF/', '', (string) $h) ?? '')),
            $rawHeaders
        );

        // Map normalized header name => array of column indices (preserves duplicates)
        $headerIndices = [];
        foreach ($normalizedHeaders as $idx => $name) {
            if ($name !== '') {
                $headerIndices[$name][] = $idx;
            }
        }

        $results = [];

        foreach ($lines as $line) {
            if (trim($line) === '') {
                continue;
            }

            $dataRow = str_getcsv($line, ',', '"', '\\');

            // Build grouped values by header name using column index (never array_combine)
            $cols = [];
            foreach ($headerIndices as $name => $indices) {
                $cols[$name] = array_map(
                    fn (int $idx) => isset($dataRow[$idx]) ? trim((string) $dataRow[$idx]) : '',
                    $indices
                );
            }

            $distanceKm = $this->extractDistanceKm($cols);

            $durationRaw = $this->firstNonEmptyValue($cols, [
                'waktu bergerak',
                'moving time',
                'waktu total',
                'elapsed time',
                'duration_sec',
                'duration',
            ]);
            $durationSec = $this->parseDurationToSeconds($durationRaw);

            $dateRaw = $this->firstNonEmptyValue($cols, [
                'tanggal aktivitas',
                'activity date',
                'activity_date',
                'date',
            ]);
            $activityDate = $this->parseActivityDate($dateRaw);

            $eleRaw = $this->firstNonEmptyValue($cols, [
                'kenaikan elevasi',
                'elevation gain',
                'elevation_gain_m',
                'elevation',
            ]);
            $avgHrRaw = $this->firstNonEmptyValue($cols, [
                'detak jantung rata2',
                'average heart rate',
                'avg_hr',
                'heart rate',
            ]);
            $maxHrRaw = $this->firstNonEmptyValue($cols, [
                'detak jantung maks',
                'max heart rate',
                'max_hr',
            ]);
            $first2kmHrRaw = $this->firstNonEmptyValue($cols, [
                'first_2km_avg_hr',
                'first 2km avg hr',
            ]);
            $caloriesRaw = $this->firstNonEmptyValue($cols, [
                'kalori',
                'calories',
            ]);

            $eleNum = $this->parseLocalizedFloat($eleRaw);
            $avgHrNum = $this->parseLocalizedFloat($avgHrRaw);
            $maxHrNum = $this->parseLocalizedFloat($maxHrRaw);
            $first2kmHrNum = $this->parseLocalizedFloat($first2kmHrRaw);
            $caloriesNum = $this->parseLocalizedFloat($caloriesRaw);

            $results[] = [
                'external_id' => $this->firstNonEmptyValue($cols, ['id aktivitas', 'activity id']),
                'title' => $this->firstNonEmptyValue($cols, ['nama aktivitas', 'activity name', 'title', 'name']),
                'sport_type' => $this->normalizeSportType(
                    $this->firstNonEmptyValue($cols, ['jenis aktivitas', 'activity type', 'sport_type', 'type']) ?? 'run'
                ),
                'activity_date' => $activityDate,
                'distance_km' => round($distanceKm, 3),
                'duration_sec' => $durationSec,
                'elevation_gain_m' => $eleNum !== null ? round($eleNum, 1) : null,
                'avg_hr' => $avgHrNum !== null ? (int) round($avgHrNum) : null,
                'max_hr' => $maxHrNum !== null ? (int) round($maxHrNum) : null,
                'first_2km_avg_hr' => $first2kmHrNum !== null ? (int) round($first2kmHrNum) : null,
                'calories' => $caloriesNum !== null ? (int) round($caloriesNum) : null,
                'gear_name' => $this->firstNonEmptyValue($cols, [
                    'perlengkapan aktivitas',
                    'activity gear',
                    'perlengkapan',
                    'gear',
                ]),
                'notes' => $this->firstNonEmptyValue($cols, ['deskripsi aktivitas', 'activity description', 'notes', 'description']),
            ];
        }

        if (empty($results)) {
            throw new InvalidArgumentException('File CSV tidak memiliki baris aktivitas.');
        }

        return $results;
    }

    /**
     * Handle duplicate `Jarak` / `Distance` columns in Strava CSV:
     * - 1st column is usually rounded km (possibly comma decimal, e.g. "11,28").
     * - 2nd column is usually precise meters (dot decimal, e.g. "11286.0").
     * Prioritize the 2nd occurrence (meters / 1000), fallback to 1st occurrence (km).
     *
     * @param  array<string, array<int, string>>  $cols
     */
    protected function extractDistanceKm(array $cols): float
    {
        foreach (['jarak', 'distance'] as $header) {
            if (! empty($cols[$header])) {
                $occurrences = $cols[$header];

                // Prioritize 2nd occurrence (meters in Strava export)
                if (isset($occurrences[1]) && $occurrences[1] !== '') {
                    $meters = $this->parseLocalizedFloat($occurrences[1]);
                    if ($meters !== null && $meters > 0) {
                        return $meters / 1000.0;
                    }
                }

                // Fallback to 1st occurrence (usually km, e.g. "11,28")
                if (isset($occurrences[0]) && $occurrences[0] !== '') {
                    $raw = $occurrences[0];
                    $val = $this->parseLocalizedFloat($raw);
                    if ($val !== null && $val > 0) {
                        // If no comma and very large number (> 100), assume meters
                        if (! str_contains($raw, ',') && $val > 100) {
                            return $val / 1000.0;
                        }

                        return $val;
                    }
                }
            }
        }

        $explicitKm = $this->firstNonEmptyValue($cols, ['distance_km']);
        if ($explicitKm !== null) {
            $val = $this->parseLocalizedFloat($explicitKm);
            if ($val !== null && $val > 0) {
                return $val;
            }
        }

        return 0.0;
    }

    /**
     * Parse Indonesian or English activity date strings, e.g.:
     * "15 Des 2026, 12.43.51" -> "2026-12-15 12:43:51"
     */
    protected function parseActivityDate(?string $raw): ?string
    {
        if ($raw === null || trim($raw) === '') {
            return null;
        }

        $normalized = strtolower(trim($raw));

        // Replace Indonesian month names (abbreviations and full names) with English equivalents
        $months = [
            '/\bjanuari\b/u' => 'January',
            '/\bfebruari\b/u' => 'February',
            '/\bmaret\b/u' => 'March',
            '/\bapril\b/u' => 'April',
            '/\bmei\b/u' => 'May',
            '/\bjuni\b/u' => 'June',
            '/\bjuli\b/u' => 'July',
            '/\bagustus\b/u' => 'August',
            '/\bseptember\b/u' => 'September',
            '/\boktober\b/u' => 'October',
            '/\bnovember\b/u' => 'November',
            '/\bdesember\b/u' => 'December',
            '/\bjan\b/u' => 'Jan',
            '/\bfeb\b/u' => 'Feb',
            '/\bmar\b/u' => 'Mar',
            '/\bapr\b/u' => 'Apr',
            '/\bjun\b/u' => 'Jun',
            '/\bjul\b/u' => 'Jul',
            '/\bagu\b/u' => 'Aug',
            '/\bsep\b/u' => 'Sep',
            '/\bokt\b/u' => 'Oct',
            '/\bnov\b/u' => 'Nov',
            '/\bdes\b/u' => 'Dec',
        ];
        $normalized = preg_replace(array_keys($months), array_values($months), $normalized) ?? $normalized;

        // Convert time separator dots (12.43.51 or 12.43) into colons (12:43:51 or 12:43)
        $normalized = preg_replace('/\b(\d{1,2})\.(\d{2})\.(\d{2})\b/', '$1:$2:$3', $normalized) ?? $normalized;
        $normalized = preg_replace('/\b(\d{1,2})\.(\d{2})\b/', '$1:$2', $normalized) ?? $normalized;

        try {
            return Carbon::parse($normalized)->utc()->toDateTimeString();
        } catch (\Throwable) {
            return null;
        }
    }

    /**
     * Convert localized numeric strings (e.g. "11,28" or "11286.0") into float.
     */
    protected function parseLocalizedFloat(?string $raw): ?float
    {
        if ($raw === null) {
            return null;
        }

        $clean = trim($raw);
        if ($clean === '') {
            return null;
        }

        // Remove spaces
        $clean = str_replace(' ', '', $clean);

        if (str_contains($clean, ',') && str_contains($clean, '.')) {
            // Decide which is decimal separator based on last occurrence
            if (strrpos($clean, ',') > strrpos($clean, '.')) {
                $clean = str_replace('.', '', $clean);
                $clean = str_replace(',', '.', $clean);
            } else {
                $clean = str_replace(',', '', $clean);
            }
        } elseif (str_contains($clean, ',')) {
            $clean = str_replace(',', '.', $clean);
        }

        return is_numeric($clean) ? (float) $clean : null;
    }

    /**
     * Return first non-empty string across candidate headers (checking all duplicate occurrences).
     *
     * @param  array<string, array<int, string>>  $cols
     * @param  array<int, string>  $keys
     */
    protected function firstNonEmptyValue(array $cols, array $keys): ?string
    {
        foreach ($keys as $key) {
            if (! empty($cols[$key])) {
                foreach ($cols[$key] as $value) {
                    if (trim($value) !== '') {
                        return trim($value);
                    }
                }
            }
        }

        return null;
    }

    /**
     * @return array<string, mixed>
     */
    protected function parseGpx(string $xmlContent): array
    {
        libxml_use_internal_errors(true);
        $xml = simplexml_load_string($xmlContent);
        libxml_clear_errors();

        if (! $xml instanceof SimpleXMLElement) {
            throw new InvalidArgumentException('File GPX tidak valid atau rusak.');
        }

        $title = null;
        $sportType = 'run';
        $distanceM = 0.0;
        $elevationGainM = 0.0;
        $hasElevation = false;
        $startTime = null;
        $endTime = null;

        $hrValues = [];
        $first2kmHrValues = [];
        $splits = [];
        $currentKmIndex = 1;
        $currentKmStartTime = null;
        $currentKmStartDistM = 0.0;
        $currentKmHr = [];
        $currentKmEleGain = 0.0;

        $prevLat = null;
        $prevLon = null;
        $prevEle = null;

        foreach ($xml->trk ?? [] as $trk) {
            if ($title === null && isset($trk->name) && trim((string) $trk->name) !== '') {
                $title = trim((string) $trk->name);
            }
            if (isset($trk->type) && trim((string) $trk->type) !== '') {
                $sportType = $this->normalizeSportType((string) $trk->type);
            }

            foreach ($trk->trkseg ?? [] as $seg) {
                foreach ($seg->trkpt ?? [] as $pt) {
                    $lat = (float) $pt['lat'];
                    $lon = (float) $pt['lon'];

                    $ele = isset($pt->ele) ? (float) $pt->ele : null;
                    $time = null;
                    if (isset($pt->time) && trim((string) $pt->time) !== '') {
                        try {
                            $time = Carbon::parse((string) $pt->time)->utc();
                        } catch (\Throwable) {
                            $time = null;
                        }
                    }

                    $hr = $this->extractHeartRate($pt);

                    if ($time !== null) {
                        if ($startTime === null) {
                            $startTime = $time;
                            $currentKmStartTime = $time;
                        }
                        $endTime = $time;
                    }

                    $segmentEleGain = 0.0;
                    if ($prevLat !== null && $prevLon !== null) {
                        $distanceM += $this->haversineMeters($prevLat, $prevLon, $lat, $lon);
                    }

                    if ($ele !== null) {
                        $hasElevation = true;
                        if ($prevEle !== null && $ele > $prevEle) {
                            $segmentEleGain = $ele - $prevEle;
                            $elevationGainM += $segmentEleGain;
                            $currentKmEleGain += $segmentEleGain;
                        }
                        $prevEle = $ele;
                    }

                    if ($hr !== null) {
                        $hrValues[] = $hr;
                        $currentKmHr[] = $hr;
                        if ($distanceM <= 2000.0) {
                            $first2kmHrValues[] = $hr;
                        }
                    }

                    if ($distanceM >= $currentKmIndex * 1000.0) {
                        $splitDuration = ($currentKmStartTime !== null && $time !== null)
                            ? max(0, (int) $currentKmStartTime->diffInSeconds($time))
                            : null;
                        $splits[] = [
                            'km' => $currentKmIndex,
                            'distance_m' => round($distanceM - $currentKmStartDistM, 1),
                            'duration_sec' => $splitDuration,
                            'elevation_gain_m' => $hasElevation ? round($currentKmEleGain, 1) : null,
                            'avg_hr' => ! empty($currentKmHr) ? (int) round(array_sum($currentKmHr) / count($currentKmHr)) : null,
                        ];
                        $currentKmIndex++;
                        $currentKmStartDistM = $distanceM;
                        $currentKmStartTime = $time;
                        $currentKmHr = [];
                        $currentKmEleGain = 0.0;
                    }

                    $prevLat = $lat;
                    $prevLon = $lon;
                }
            }
        }

        $durationSec = ($startTime !== null && $endTime !== null)
            ? max(0, (int) $startTime->diffInSeconds($endTime))
            : 0;

        return [
            'title' => $title,
            'sport_type' => $sportType,
            'activity_date' => $startTime?->toDateTimeString(),
            'distance_km' => round($distanceM / 1000.0, 3),
            'duration_sec' => $durationSec,
            'elevation_gain_m' => $hasElevation ? round($elevationGainM, 1) : null,
            'avg_hr' => ! empty($hrValues) ? (int) round(array_sum($hrValues) / count($hrValues)) : null,
            'max_hr' => ! empty($hrValues) ? max($hrValues) : null,
            'first_2km_avg_hr' => ! empty($first2kmHrValues)
                ? (int) round(array_sum($first2kmHrValues) / count($first2kmHrValues))
                : null,
            'splits_json' => ! empty($splits) ? $splits : null,
        ];
    }

    /**
     * Basic TCX XML parser supporting distance, elevation, duration, calories, and heart rate.
     *
     * @return array<string, mixed>
     */
    protected function parseTcx(string $xmlContent): array
    {
        libxml_use_internal_errors(true);
        $xml = simplexml_load_string($xmlContent);
        libxml_clear_errors();

        if (! $xml instanceof SimpleXMLElement) {
            throw new InvalidArgumentException('File TCX tidak valid atau rusak.');
        }

        $distanceM = 0.0;
        $totalTimeSec = 0;
        $calories = 0;
        $hasCalories = false;
        $elevationGainM = 0.0;
        $hasElevation = false;
        $prevAlt = null;
        $startTime = null;
        $endTime = null;
        $hrValues = [];
        $first2kmHrValues = [];
        $sportType = 'run';

        $activityNodes = $xml->xpath('//*[local-name()="Activity"]') ?: [];
        foreach ($activityNodes as $activityNode) {
            if (isset($activityNode['Sport'])) {
                $sportType = $this->normalizeSportType((string) $activityNode['Sport']);
            }

            $laps = $activityNode->xpath('.//*[local-name()="Lap"]') ?: [];
            foreach ($laps as $lap) {
                $timeNodes = $lap->xpath('./*[local-name()="TotalTimeSeconds"]');
                if (! empty($timeNodes)) {
                    $totalTimeSec += (int) round((float) $timeNodes[0]);
                }
                $calNodes = $lap->xpath('./*[local-name()="Calories"]');
                if (! empty($calNodes)) {
                    $hasCalories = true;
                    $calories += (int) round((float) $calNodes[0]);
                }

                $trackpoints = $lap->xpath('.//*[local-name()="Trackpoint"]') ?: [];
                foreach ($trackpoints as $tp) {
                    $tpTime = $tp->xpath('./*[local-name()="Time"]');
                    if (! empty($tpTime)) {
                        try {
                            $parsedTime = Carbon::parse((string) $tpTime[0])->utc();
                            if ($startTime === null) {
                                $startTime = $parsedTime;
                            }
                            $endTime = $parsedTime;
                        } catch (\Throwable) {
                            // skip invalid timestamp
                        }
                    }

                    $distNodes = $tp->xpath('./*[local-name()="DistanceMeters"]');
                    $currentDistM = ! empty($distNodes) ? (float) $distNodes[0] : $distanceM;
                    if ($currentDistM > $distanceM) {
                        $distanceM = $currentDistM;
                    }

                    $altNodes = $tp->xpath('./*[local-name()="AltitudeMeters"]');
                    if (! empty($altNodes)) {
                        $hasElevation = true;
                        $alt = (float) $altNodes[0];
                        if ($prevAlt !== null && $alt > $prevAlt) {
                            $elevationGainM += ($alt - $prevAlt);
                        }
                        $prevAlt = $alt;
                    }

                    $hrNodes = $tp->xpath('.//*[local-name()="HeartRateBpm"]/*[local-name()="Value"]');
                    if (! empty($hrNodes)) {
                        $hr = (int) round((float) $hrNodes[0]);
                        $hrValues[] = $hr;
                        if ($distanceM <= 2000.0) {
                            $first2kmHrValues[] = $hr;
                        }
                    }
                }
            }
        }

        if ($totalTimeSec === 0 && $startTime !== null && $endTime !== null) {
            $totalTimeSec = max(0, (int) $startTime->diffInSeconds($endTime));
        }

        return [
            'title' => null,
            'sport_type' => $sportType,
            'activity_date' => $startTime?->toDateTimeString(),
            'distance_km' => round($distanceM / 1000.0, 3),
            'duration_sec' => $totalTimeSec,
            'elevation_gain_m' => $hasElevation ? round($elevationGainM, 1) : null,
            'avg_hr' => ! empty($hrValues) ? (int) round(array_sum($hrValues) / count($hrValues)) : null,
            'max_hr' => ! empty($hrValues) ? max($hrValues) : null,
            'first_2km_avg_hr' => ! empty($first2kmHrValues)
                ? (int) round(array_sum($first2kmHrValues) / count($first2kmHrValues))
                : null,
            'calories' => $hasCalories ? $calories : null,
            'splits_json' => null,
        ];
    }

    protected function extractHeartRate(SimpleXMLElement $pt): ?int
    {
        if (! isset($pt->extensions)) {
            return null;
        }

        $xml = $pt->extensions->asXML();
        if (! is_string($xml)) {
            return null;
        }

        if (preg_match('/<(?:\w+:)?hr>\s*(\d+(?:\.\d+)?)\s*<\/(?:\w+:)?hr>/i', $xml, $matches)) {
            return (int) round((float) $matches[1]);
        }

        return null;
    }

    protected function haversineMeters(float $lat1, float $lon1, float $lat2, float $lon2): float
    {
        $earthRadius = 6371000.0;
        $dLat = deg2rad($lat2 - $lat1);
        $dLon = deg2rad($lon2 - $lon1);

        $a = sin($dLat / 2) * sin($dLat / 2)
            + cos(deg2rad($lat1)) * cos(deg2rad($lat2))
            * sin($dLon / 2) * sin($dLon / 2);

        $c = 2 * atan2(sqrt($a), sqrt(1 - $a));

        return $earthRadius * $c;
    }

    protected function normalizeSportType(string $raw): string
    {
        $value = strtolower(trim($raw));

        return match (true) {
            str_contains($value, 'trail') || str_contains($value, 'lintas alam') => 'trail_run',
            str_contains($value, 'run') || str_contains($value, 'lari') => 'run',
            str_contains($value, 'futsal') => 'futsal',
            str_contains($value, 'ride') || str_contains($value, 'cycl') || str_contains($value, 'bike') || str_contains($value, 'sepeda') => 'cycling',
            str_contains($value, 'hike') || str_contains($value, 'mendaki') || str_contains($value, 'pendakian') => 'hike',
            str_contains($value, 'walk') || str_contains($value, 'jalan') => 'walk',
            str_contains($value, 'swim') || str_contains($value, 'berenang') || str_contains($value, 'renang') => 'swim',
            str_contains($value, 'strength') || str_contains($value, 'weight') || str_contains($value, 'kekuatan') || str_contains($value, 'beban') => 'strength',
            default => 'run',
        };
    }

    /**
     * Match Strava CSV gear name against user's gears (case-insensitive exact/substring match).
     *
     * @param  \Illuminate\Support\Collection<int, Gear>  $userGears
     */
    protected function matchGearId($userGears, ?string $gearName): ?int
    {
        if ($gearName === null || trim($gearName) === '') {
            return null;
        }

        $needle = strtolower(trim($gearName));

        $exact = $userGears->first(fn (Gear $g) => strtolower($g->name) === $needle);
        if ($exact) {
            return $exact->id;
        }

        $partial = $userGears->first(
            fn (Gear $g) => str_contains($needle, strtolower($g->name)) || str_contains(strtolower($g->name), $needle)
        );

        return $partial?->id;
    }

    /**
     * Find duplicate activity across sources: same sport_type, activity_date ±5 min, distance_km ±0.15 km.
     */
    protected function findDuplicateActivity(User $user, string $sportType, Carbon $activityDate, float $distanceKm): ?Activity
    {
        $from = $activityDate->copy()->subMinutes(5)->toDateTimeString();
        $to = $activityDate->copy()->addMinutes(5)->toDateTimeString();

        return $user->activities()
            ->where('sport_type', $sportType)
            ->whereBetween('activity_date', [$from, $to])
            ->whereBetween('distance_km', [max(0, $distanceKm - 0.15), $distanceKm + 0.15])
            ->first();
    }

    protected function parseDurationToSeconds(?string $raw): int
    {
        if ($raw === null || $raw === '') {
            return 0;
        }

        $num = $this->parseLocalizedFloat($raw);
        if ($num !== null) {
            return max(0, (int) round($num));
        }

        if (str_contains($raw, ':')) {
            $parts = array_map('intval', explode(':', $raw));
            if (count($parts) === 3) {
                return ($parts[0] * 3600) + ($parts[1] * 60) + $parts[2];
            }
            if (count($parts) === 2) {
                return ($parts[0] * 60) + $parts[1];
            }
        }

        return 0;
    }
}
