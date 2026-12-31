package com.zulfikar.coachapp.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.zulfikar.coachapp.data.gpx.GpxPoint
import com.zulfikar.coachapp.data.gpx.GpxRouteData
import com.zulfikar.coachapp.data.gpx.TrailVoiceCoach
import com.zulfikar.coachapp.ui.theme.AthleticBackground
import com.zulfikar.coachapp.ui.theme.AthleticLime
import com.zulfikar.coachapp.ui.theme.AthleticOutline
import com.zulfikar.coachapp.ui.theme.AthleticSurface
import com.zulfikar.coachapp.ui.theme.AthleticSurfaceElevated
import com.zulfikar.coachapp.ui.theme.AthleticTextPrimary
import com.zulfikar.coachapp.ui.theme.AthleticTextSecondary
import kotlinx.coroutines.delay
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

@SuppressLint("MissingPermission")
@Composable
fun LiveGuideScreen(
    route: GpxRouteData,
    nutritionNote: String? = null,
    nutritionIntervalMin: Int = 20,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val voiceCoach = remember { TrailVoiceCoach(context) }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        hasLocationPermission = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    var isTracking by remember { mutableStateOf(false) }
    var voiceEnabled by remember { mutableStateOf(true) }
    var followUser by remember { mutableStateOf(true) }

    var currentLat by remember { mutableStateOf<Double?>(null) }
    var currentLon by remember { mutableStateOf<Double?>(null) }
    var currentElevM by remember { mutableIntStateOf(route.minElevationM) }
    var speedKmh by remember { mutableDoubleStateOf(0.0) }
    var distanceTraveledKm by remember { mutableDoubleStateOf(0.0) }
    var offRouteMeters by remember { mutableIntStateOf(0) }
    var elapsedSec by remember { mutableLongStateOf(0L) }

    var lastKmAnnounced by remember { mutableIntStateOf(0) }
    var lastOffRouteAlertMs by remember { mutableLongStateOf(0L) }
    var lastNutritionAlertMin by remember { mutableIntStateOf(0) }
    var lastClimbAlertIdx by remember { mutableIntStateOf(-10) }
    var lastLoc by remember { mutableStateOf<Location?>(null) }

    var mapRef by remember { mutableStateOf<MapView?>(null) }

    LaunchedEffect(voiceEnabled) {
        voiceCoach.isEnabled = voiceEnabled
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    // Timer sesi aktif + pengingat nutrisi berkala
    LaunchedEffect(isTracking) {
        if (isTracking) {
            voiceCoach.speak("Panduan rute ${route.name} dimulai. Tetap di jalur dan jaga ritme.")
            while (isTracking) {
                delay(1000L)
                elapsedSec += 1L
                val elapsedMin = (elapsedSec / 60L).toInt()
                if (nutritionIntervalMin > 0 && elapsedMin > 0 && elapsedMin % nutritionIntervalMin == 0 && elapsedMin != lastNutritionAlertMin) {
                    lastNutritionAlertMin = elapsedMin
                    voiceCoach.announceNutrition(
                        nutritionNote?.takeIf { it.isNotBlank() }
                            ?: "Waktunya minum dan isi ulang energi."
                    )
                }
            }
        }
    }

    // Listener GPS real-time
    DisposableEffect(hasLocationPermission, isTracking) {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val listener = object : LocationListener {
            override fun onLocationChanged(loc: Location) {
                currentLat = loc.latitude
                currentLon = loc.longitude
                if (loc.hasAltitude()) currentElevM = loc.altitude.roundToInt()
                speedKmh = if (loc.hasSpeed()) (loc.speed * 3.6).coerceAtLeast(0.0) else 0.0

                val nearest = findNearestPoint(loc.latitude, loc.longitude, route.points)
                offRouteMeters = nearest.distanceMeters.roundToInt()

                if (isTracking) {
                    lastLoc?.let { prev ->
                        val deltaM = prev.distanceTo(loc)
                        if (deltaM in 2f..120f) {
                            distanceTraveledKm += deltaM / 1000.0
                        }
                    }
                    lastLoc = loc

                    // 1. Alert suara Off-Route (> 45 meter, jeda 45 detik)
                    val now = System.currentTimeMillis()
                    if (offRouteMeters > 45 && now - lastOffRouteAlertMs > 45_000L) {
                        lastOffRouteAlertMs = now
                        voiceCoach.announceOffRoute(offRouteMeters)
                    }

                    // 2. Alert suara tiap 1 km
                    val curKm = distanceTraveledKm.toInt()
                    if (curKm > lastKmAnnounced) {
                        lastKmAnnounced = curKm
                        val paceSec = if (distanceTraveledKm > 0.05) (elapsedSec / distanceTraveledKm).roundToInt() else 0
                        val rem = (route.totalDistanceKm - distanceTraveledKm).coerceAtLeast(0.0)
                        voiceCoach.announceKmSplit(curKm, paceSec, currentElevM, rem)
                    }

                    // 3. Peringatan tanjakan terjal di depan
                    val nextIdx = (nearest.index + 2).coerceAtMost(route.points.lastIndex)
                    val nextPt = route.points[nextIdx]
                    if (nextPt.gradientPct >= 12.0 && nearest.index - lastClimbAlertIdx >= 8) {
                        lastClimbAlertIdx = nearest.index
                        voiceCoach.announceSteepClimb(nextPt.gradientPct.roundToInt())
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        }

        if (hasLocationPermission) {
            try {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000L, 4f, listener)
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 4000L, 8f, listener)
            } catch (_: SecurityException) {
            }
        }

        onDispose {
            try {
                lm.removeUpdates(listener)
            } catch (_: Exception) {
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { voiceCoach.shutdown() }
    }

    val remainingKm = (route.totalDistanceKm - distanceTraveledKm).coerceAtLeast(0.0)
    val isOffRoute = currentLat != null && offRouteMeters > 45

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // 1. Peta Navigasi Layar Penuh (OSM)
        AndroidView(
            factory = { ctx ->
                Configuration.getInstance().userAgentValue = ctx.packageName
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    isTilesScaledToDpi = true
                    mapRef = this
                }
            },
            update = { mapView ->
                mapView.overlays.clear()
                val geoPoints = route.points.map { GeoPoint(it.lat, it.lon) }
                if (geoPoints.size >= 2) {
                    val polyline = Polyline().apply {
                        setPoints(geoPoints)
                        outlinePaint.color = android.graphics.Color.parseColor("#A4EB3F")
                        outlinePaint.strokeWidth = 11f
                    }
                    mapView.overlays.add(polyline)

                    mapView.overlays.add(Marker(mapView).apply {
                        position = geoPoints.first()
                        title = "Start"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    })
                    mapView.overlays.add(Marker(mapView).apply {
                        position = geoPoints.last()
                        title = "Finish"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    })
                }

                if (currentLat != null && currentLon != null) {
                    val userPt = GeoPoint(currentLat!!, currentLon!!)
                    mapView.overlays.add(Marker(mapView).apply {
                        position = userPt
                        title = "Posisi Anda"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    })
                    if (followUser) {
                        mapView.controller.setZoom(16.5)
                        mapView.controller.animateTo(userPt)
                    }
                } else if (geoPoints.size >= 2) {
                    val box = BoundingBox.fromGeoPoints(geoPoints)
                    mapView.post { mapView.zoomToBoundingBox(box, true, 90) }
                }
                mapView.invalidate()
            },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Top Bar Melayang
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = MaterialTheme.colorScheme.onSurface)
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isOffRoute) Color(0xFFD32F2F) else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, if (isOffRoute) Color(0xFFFF8A80) else MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isOffRoute) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("MELENCENG ${offRouteMeters}m", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    } else {
                        Text(route.name, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, if (voiceEnabled) AthleticLime else MaterialTheme.colorScheme.outline)
            ) {
                IconButton(onClick = { voiceEnabled = !voiceEnabled }) {
                    Icon(
                        if (voiceEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = "Pemandu Suara",
                        tint = if (voiceEnabled) AthleticLime else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 3. Tombol Re-center GPS di kanan bawah (atas HUD)
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 190.dp)
        ) {
            IconButton(onClick = {
                followUser = true
                if (currentLat != null && currentLon != null) {
                    mapRef?.controller?.animateTo(GeoPoint(currentLat!!, currentLon!!))
                }
            }) {
                Icon(Icons.Default.MyLocation, contentDescription = "Pusatkan GPS", tint = AthleticLime)
            }
        }

        // 4. HUD Melayang Bawah (Dark Athletic)
        Surface(
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    HudMetric("SPEED", String.format(Locale.US, "%.1f km/h", speedKmh), highlight = true)
                    HudMetric("SISA", String.format(Locale.US, "%.1f km", remainingKm))
                    HudMetric("ELEV", "$currentElevM m")
                    HudMetric("WAKTU", formatDuration(elapsedSec))
                }

                Button(
                    onClick = {
                        if (!hasLocationPermission) {
                            permissionLauncher.launch(
                                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                            )
                        } else {
                            isTracking = !isTracking
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isTracking) MaterialTheme.colorScheme.surfaceVariant else AthleticLime,
                        contentColor = if (isTracking) AthleticLime else MaterialTheme.colorScheme.background
                    ),
                    border = if (isTracking) BorderStroke(1.dp, AthleticLime) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(
                        if (isTracking) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (isTracking) "Jeda Panduan" else "Mulai Panduan GPS & Suara",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun HudMetric(label: String, value: String, highlight: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = if (highlight) AthleticLime else MaterialTheme.colorScheme.onSurface
        )
    }
}

private data class NearestResult(val index: Int, val distanceMeters: Double)

private fun findNearestPoint(lat: Double, lon: Double, points: List<GpxPoint>): NearestResult {
    var bestIdx = 0
    var bestDist = Double.MAX_VALUE
    points.forEachIndexed { i, p ->
        val d = haversineM(lat, lon, p.lat, p.lon)
        if (d < bestDist) {
            bestDist = d
            bestIdx = i
        }
    }
    return NearestResult(bestIdx, bestDist)
}

private fun haversineM(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2) * sin(dLon / 2)
    return r * 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
}

private fun formatDuration(sec: Long): String {
    val h = sec / 3600
    val m = (sec % 3600) / 60
    val s = sec % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%02d:%02d", m, s)
}