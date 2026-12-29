<?php

namespace App\Services;

use InvalidArgumentException;
use SimpleXMLElement;

class GpxParserService
{
    /**
     * Parse GPX XML content into course metrics and downsampled elevation profile.
     *
     * @return array{
     *     distance_km: float,
     *     elevation_gain_m: int,
     *     elevation_loss_m: int,
     *     max_elevation_m: int|null,
     *     min_elevation_m: int|null,
     *     max_gradient_pct: float|null,
     *     elevation_profile: array<int, array{km: float, elev: int}>,
     *     point_count: int
     * }
     */
    public function parse(string $xmlContent, int $targetPoints = 30): array
    {
        $xmlContent = trim(preg_replace('/^\xEF\xBB\xBF/', '', $xmlContent) ?? $xmlContent);

        libxml_use_internal_errors(true);
        $xml = simplexml_load_string($xmlContent);
        libxml_clear_errors();

        if (! $xml instanceof SimpleXMLElement) {
            throw new InvalidArgumentException('File GPX tidak valid atau rusak.');
        }

        // Collect all trackpoints or routepoints using local-name() so XML namespaces never block parsing
        $points = $xml->xpath('//*[local-name()="trkpt"]');
        if (empty($points)) {
            $points = $xml->xpath('//*[local-name()="rtept"]');
        }

        if (empty($points)) {
            throw new InvalidArgumentException('File GPX tidak memiliki titik rute (trkpt/rtept).');
        }

        $totalDistM = 0.0;
        $gainM = 0.0;
        $lossM = 0.0;
        $maxElev = null;
        $minElev = null;
        $maxGradient = 0.0;
        $hasGradient = false;

        $prevLat = null;
        $prevLon = null;
        $prevElev = null;

        $profileSamples = [];
        // Smooth gradient window to ignore tiny 1-2m GPS jitter
        $gradWindowDist = 0.0;
        $gradWindowElevStart = null;

        foreach ($points as $pt) {
            $lat = isset($pt['lat']) ? (float) $pt['lat'] : null;
            $lon = isset($pt['lon']) ? (float) $pt['lon'] : null;
            if ($lat === null || $lon === null) {
                continue;
            }

            $eleNodes = $pt->xpath('./*[local-name()="ele"]');
            $elev = ! empty($eleNodes) ? (float) $eleNodes[0] : null;

            $segDistM = 0.0;
            if ($prevLat !== null && $prevLon !== null) {
                $segDistM = $this->haversineMeters($prevLat, $prevLon, $lat, $lon);
                $totalDistM += $segDistM;
            }

            if ($elev !== null) {
                if ($maxElev === null || $elev > $maxElev) {
                    $maxElev = $elev;
                }
                if ($minElev === null || $elev < $minElev) {
                    $minElev = $elev;
                }

                if ($prevElev !== null) {
                    $diff = $elev - $prevElev;
                    if ($diff > 0) {
                        $gainM += $diff;
                    } elseif ($diff < 0) {
                        $lossM += abs($diff);
                    }
                }

                if ($gradWindowElevStart === null) {
                    $gradWindowElevStart = $elev;
                    $gradWindowDist = 0.0;
                } else {
                    $gradWindowDist += $segDistM;
                    if ($gradWindowDist >= 30.0) {
                        $grad = (($elev - $gradWindowElevStart) / $gradWindowDist) * 100.0;
                        $absGrad = min(65.0, abs($grad)); // cap extreme GPS spikes
                        if ($absGrad > $maxGradient) {
                            $maxGradient = $absGrad;
                            $hasGradient = true;
                        }
                        $gradWindowElevStart = $elev;
                        $gradWindowDist = 0.0;
                    }
                }

                $profileSamples[] = [
                    'km' => round($totalDistM / 1000.0, 2),
                    'elev' => (int) round($elev),
                ];

                $prevElev = $elev;
            }

            $prevLat = $lat;
            $prevLon = $lon;
        }

        $elevationProfile = $this->downsample($profileSamples, max(2, min(40, $targetPoints)));

        return [
            'distance_km' => round($totalDistM / 1000.0, 2),
            'elevation_gain_m' => (int) round($gainM),
            'elevation_loss_m' => (int) round($lossM),
            'max_elevation_m' => $maxElev !== null ? (int) round($maxElev) : null,
            'min_elevation_m' => $minElev !== null ? (int) round($minElev) : null,
            'max_gradient_pct' => $hasGradient ? round($maxGradient, 2) : null,
            'elevation_profile' => $elevationProfile,
            'point_count' => count($points),
        ];
    }

    /**
     * Downsample profile points evenly while always keeping first and last points.
     *
     * @param  array<int, array{km: float, elev: int}>  $samples
     * @return array<int, array{km: float, elev: int}>
     */
    protected function downsample(array $samples, int $targetCount): array
    {
        $count = count($samples);
        if ($count <= $targetCount) {
            return array_values($samples);
        }

        $result = [];
        $step = ($count - 1) / ($targetCount - 1);

        for ($i = 0; $i < $targetCount; $i++) {
            $idx = (int) round($i * $step);
            if ($idx >= $count) {
                $idx = $count - 1;
            }
            $result[] = $samples[$idx];
        }

        return $result;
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
}
