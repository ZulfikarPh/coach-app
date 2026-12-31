package com.zulfikar.coachapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.zulfikar.coachapp.data.gpx.GpxPoint
import com.zulfikar.coachapp.data.gpx.GpxRouteData
import com.zulfikar.coachapp.ui.components.CoachCard
import com.zulfikar.coachapp.ui.theme.AthleticBackground
import com.zulfikar.coachapp.ui.theme.AthleticLime
import com.zulfikar.coachapp.ui.theme.AthleticOutline
import com.zulfikar.coachapp.ui.theme.AthleticSurfaceElevated
import com.zulfikar.coachapp.ui.theme.AthleticTextPrimary
import com.zulfikar.coachapp.ui.theme.AthleticTextSecondary
import com.zulfikar.coachapp.ui.theme.CoachGreenContainer
import com.zulfikar.coachapp.ui.theme.CoachOnGreenContainer
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GpxViewerScreen(
    route: GpxRouteData,
    onBack: () -> Unit,
    onAskCoachStrategy: (GpxRouteData) -> Unit,
    onCreateGoalFromGpx: ((GpxRouteData) -> Unit)? = null,
    onStartLiveGuide: ((GpxRouteData) -> Unit)? = null
) {
    var selectedIdx by remember(route) { mutableStateOf<Int?>(null) }
    val selectedPoint: GpxPoint? = selectedIdx?.let { route.points.getOrNull(it) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                ),
                title = {
                    Column {
                        Text(route.name, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(
                            String.format(Locale.US, "%.1f km · +%d m EG · max %d mdpl", route.totalDistanceKm, route.elevationGainM, route.maxElevationM),
                            style = MaterialTheme.typography.labelSmall,
                            color = AthleticLime
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Peta Rute Gratis (OpenStreetMap / osmdroid)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                AndroidView(
                    factory = { ctx ->
                        Configuration.getInstance().userAgentValue = ctx.packageName
                        MapView(ctx).apply {
                            setTileSource(TileSourceFactory.MAPNIK)
                            setMultiTouchControls(true)
                            isTilesScaledToDpi = true
                        }
                    },
                    update = { mapView ->
                        mapView.overlays.clear()
                        val geoPoints = route.points.map { GeoPoint(it.lat, it.lon) }
                        if (geoPoints.size >= 2) {
                            val polyline = Polyline().apply {
                                setPoints(geoPoints)
                                outlinePaint.color = android.graphics.Color.parseColor("#A4EB3F")
                                outlinePaint.strokeWidth = 9f
                            }
                            mapView.overlays.add(polyline)

                            val startMarker = Marker(mapView).apply {
                                position = geoPoints.first()
                                title = "Start"
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            }
                            val finishMarker = Marker(mapView).apply {
                                position = geoPoints.last()
                                title = "Finish"
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            }
                            mapView.overlays.add(startMarker)
                            mapView.overlays.add(finishMarker)

                            selectedPoint?.let { sp ->
                                val scrubMarker = Marker(mapView).apply {
                                    position = GeoPoint(sp.lat, sp.lon)
                                    title = String.format(Locale.US, "%.1f km · %d mdpl", sp.distKm, sp.elevM.roundToInt())
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                }
                                mapView.overlays.add(scrubMarker)
                            }

                            if (selectedPoint == null) {
                                val box = BoundingBox.fromGeoPoints(geoPoints)
                                mapView.post {
                                    mapView.zoomToBoundingBox(box, true, 64)
                                }
                            }
                        }
                        mapView.invalidate()
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // 2. Statistik Rute Lengkap
            CoachCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    GpxStatCol("Jarak", String.format(Locale.US, "%.1f km", route.totalDistanceKm))
                    GpxStatCol("Gain", "+${route.elevationGainM} m")
                    GpxStatCol("Loss", "-${route.elevationLossM} m")
                    GpxStatCol("Puncak", "${route.maxElevationM} m")
                    GpxStatCol("Max Grad", String.format(Locale.US, "%.1f%%", route.maxGradientPct))
                }
            }

            // 3. Profil Elevasi Interaktif (geser/ketuk untuk inspeksi km, mdpl, & gradien)
            CoachCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Terrain, contentDescription = null, tint = AthleticLime, modifier = Modifier.size(18.dp))
                            Text("Profil Elevasi (Geser untuk cek)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Text(
                            text = "${route.minElevationM}–${route.maxElevationM} mdpl",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (selectedPoint != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "KM %.2f · %d mdpl · Gradien %.1f%%",
                                    selectedPoint.distKm,
                                    selectedPoint.elevM.roundToInt(),
                                    selectedPoint.gradientPct
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    InteractiveElevationChart(
                        points = route.points,
                        selectedIdx = selectedIdx,
                        onSelectIdx = { selectedIdx = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    )
                }
            }

            // 4. Tombol Aksi Terintegrasi (Live Guide, Coach AI & Goals)
            if (onStartLiveGuide != null) {
                Button(
                    onClick = { onStartLiveGuide(route) },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AthleticLime,
                        contentColor = MaterialTheme.colorScheme.background
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text("Mulai Panduan Live (GPS + Suara)", fontWeight = FontWeight.Bold)
                }
            }
            Button(
                onClick = { onAskCoachStrategy(route) },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AthleticLime,
                    contentColor = MaterialTheme.colorScheme.background
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Tanya Strategi Race ke Coach AI", fontWeight = FontWeight.Bold)
            }

            if (onCreateGoalFromGpx != null) {
                OutlinedButton(
                    onClick = { onCreateGoalFromGpx(route) },
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.Flag, contentDescription = null, tint = AthleticLime, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Jadikan Goal Baru dari GPX Ini", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun GpxStatCol(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun InteractiveElevationChart(
    points: List<GpxPoint>,
    selectedIdx: Int?,
    onSelectIdx: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return
    val minElev = points.minOf { it.elevM }.toFloat()
    val maxElev = points.maxOf { it.elevM }.toFloat()
    val range = (maxElev - minElev).coerceAtLeast(1f)

    val markerInnerColor = MaterialTheme.colorScheme.background
    Canvas(
        modifier = modifier
            .pointerInput(points) {
                detectTapGestures { offset ->
                    val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onSelectIdx((ratio * (points.size - 1)).roundToInt())
                }
            }
            .pointerInput(points) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val ratio = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onSelectIdx((ratio * (points.size - 1)).roundToInt())
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val padY = 10f
        val usableH = (h - padY * 2).coerceAtLeast(1f)

        val linePath = Path()
        val fillPath = Path()

        points.forEachIndexed { idx, pt ->
            val x = (idx.toFloat() / (points.size - 1)) * w
            val norm = ((pt.elevM.toFloat() - minElev) / range)
            val y = h - padY - (norm * usableH)

            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, h)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(w, h)
        fillPath.close()

        drawPath(path = fillPath, color = AthleticLime.copy(alpha = 0.18f))
        drawPath(
            path = linePath,
            color = AthleticLime,
            style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        selectedIdx?.let { idx ->
            val safeIdx = idx.coerceIn(0, points.lastIndex)
            val x = (safeIdx.toFloat() / (points.size - 1)) * w
            val norm = ((points[safeIdx].elevM.toFloat() - minElev) / range)
            val y = h - padY - (norm * usableH)
            drawLine(
                color = Color.White.copy(alpha = 0.5f),
                start = Offset(x, 0f),
                end = Offset(x, h),
                strokeWidth = 2f
            )
            drawCircle(color = AthleticLime, radius = 8f, center = Offset(x, y))
            drawCircle(color = markerInnerColor, radius = 4f, center = Offset(x, y))
        }
    }
}
