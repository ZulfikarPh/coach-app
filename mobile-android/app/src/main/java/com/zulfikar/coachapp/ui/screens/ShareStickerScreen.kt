package com.zulfikar.coachapp.ui.screens

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.TextPaint
import android.text.TextUtils
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.zulfikar.coachapp.R
import com.zulfikar.coachapp.data.remote.ActivityListItemDto
import com.zulfikar.coachapp.data.remote.WeeklyRecapResponse
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private val STICKER_TEMPLATES = listOf("Badge", "Splits", "Ringkasan", "Weekly Recap")
private val STICKER_BGS = listOf("Transparan", "Gelap", "Teal")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareStickerScreen(
    activity: ActivityListItemDto?,
    weeklyRecap: WeeklyRecapResponse?,
    initialTemplate: Int = if (activity != null) 2 else 3,
    onLoadWeeklyRecap: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var templateIdx by remember { mutableIntStateOf(initialTemplate) }
    var bgIdx by remember { mutableIntStateOf(2) } // 0=Transparan, 1=Gelap, 2=Teal

    LaunchedEffect(Unit) {
        if (weeklyRecap == null || weeklyRecap.totalDistanceKm == 0.0) {
            onLoadWeeklyRecap()
        }
    }

    val logoBitmap = remember(context) {
        runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.logo_lasthopes_coach)
        }.getOrNull()
    }

    val previewBitmap = remember(templateIdx, bgIdx, activity, weeklyRecap, logoBitmap) {
        renderStickerBitmap(
            width = 1080,
            height = 1920,
            templateIdx = templateIdx,
            bgIdx = bgIdx,
            activity = activity,
            weeklyRecap = weeklyRecap,
            logoBitmap = logoBitmap
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Share Studio", fontWeight = FontWeight.Bold) },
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Soft checkerboard backdrop to visualize transparent PNG
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .aspectRatio(9f / 16f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFFCBD5E1)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cell = 22f
                    val light = Color(0xFFE9EEF2)
                    val dark = Color(0xFFD5DEE5)
                    var y = 0f
                    var row = 0
                    while (y < size.height) {
                        var x = 0f
                        var col = 0
                        while (x < size.width) {
                            drawRect(
                                color = if ((row + col) % 2 == 0) light else dark,
                                topLeft = androidx.compose.ui.geometry.Offset(x, y),
                                size = androidx.compose.ui.geometry.Size(cell, cell)
                            )
                            x += cell
                            col++
                        }
                        y += cell
                        row++
                    }
                }
                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = "Preview Sticker",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Template Chips
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                STICKER_TEMPLATES.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = templateIdx == idx,
                        onClick = { templateIdx = idx },
                        label = { Text(label) }
                    )
                }
            }

            // Background Mode Chips
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                STICKER_BGS.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = bgIdx == idx,
                        onClick = { bgIdx = idx },
                        label = { Text(label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { saveBitmapToGallery(context, previewBitmap) },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Simpan")
                }
                Button(
                    onClick = { shareBitmap(context, previewBitmap) },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Bagikan PNG")
                }
            }
        }
    }
}

private fun renderStickerBitmap(
    width: Int,
    height: Int,
    templateIdx: Int,
    bgIdx: Int,
    activity: ActivityListItemDto?,
    weeklyRecap: WeeklyRecapResponse?,
    logoBitmap: Bitmap?
): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    val isTransparent = bgIdx == 0
    val isTeal = bgIdx == 2
    val shadowColor = android.graphics.Color.argb(if (isTransparent) 190 else 80, 0, 0, 0)
    val shadowRadius = if (isTransparent) 14f else 6f
    val shadowDy = if (isTransparent) 4f else 2f

    // 1. Background rendering (NO inner gray wrapper box in any mode)
    when (bgIdx) {
        1 -> { // Dark radial gradient (#090F0E -> #111E1C)
            val basePaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, 0f, height.toFloat(),
                    android.graphics.Color.parseColor("#090F0E"),
                    android.graphics.Color.parseColor("#111E1C"),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), basePaint)
            val glowPaint = Paint().apply {
                shader = RadialGradient(
                    width * 0.5f, height * 0.38f, width * 0.85f,
                    android.graphics.Color.argb(55, 0, 191, 165),
                    android.graphics.Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), glowPaint)
        }
        2 -> { // Teal gradient (#00695C -> #003D35)
            val bgPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    android.graphics.Color.parseColor("#00695C"),
                    android.graphics.Color.parseColor("#003D35"),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
        }
        else -> {
            canvas.drawColor(android.graphics.Color.TRANSPARENT)
        }
    }

    // 2. Typography helpers (with subtle shadow for floating legibility on photos)
    fun makeTextPaint(color: Int, size: Float, bold: Boolean = true, align: Paint.Align = Paint.Align.LEFT): Paint {
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = size
            this.textAlign = align
            this.typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
            if (isTransparent) {
                setShadowLayer(shadowRadius, 0f, shadowDy, shadowColor)
            }
        }
    }

    val whiteColor = android.graphics.Color.WHITE
    val mutedColor = if (isTeal) android.graphics.Color.parseColor("#CCEBE6") else android.graphics.Color.parseColor("#C7D5D2")
    val accentColor = if (isTeal) android.graphics.Color.parseColor("#80CBC4") else android.graphics.Color.parseColor("#00BFA5")
    val dividerColor = if (isTransparent) android.graphics.Color.argb(140, 255, 255, 255) else android.graphics.Color.argb(65, 255, 255, 255)

    val padX = 92f
    val contentW = width - padX * 2f

    // 3. Real tinted brand logo helper
    fun drawLogo(centerX: Float?, leftX: Float?, topY: Float, targetHeight: Float) {
        if (logoBitmap != null && logoBitmap.height > 0) {
            val scale = targetHeight / logoBitmap.height.toFloat()
            val targetW = logoBitmap.width * scale
            val x = centerX?.minus(targetW / 2f) ?: leftX ?: padX
            val dest = RectF(x, topY, x + targetW, topY + targetHeight)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = PorterDuffColorFilter(whiteColor, PorterDuff.Mode.SRC_IN)
                if (isTransparent) {
                    setShadowLayer(shadowRadius, 0f, shadowDy, shadowColor)
                }
            }
            canvas.drawBitmap(logoBitmap, Rect(0, 0, logoBitmap.width, logoBitmap.height), dest, paint)
        } else {
            val p = makeTextPaint(whiteColor, 48f, bold = true, align = if (centerX != null) Paint.Align.CENTER else Paint.Align.LEFT)
            canvas.drawText("lasthopes.coach", centerX ?: leftX ?: padX, topY + targetHeight * 0.78f, p)
        }
    }

    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = dividerColor
        strokeWidth = 2.5f
    }

    // 4. Template contents
    when (templateIdx) {
        0 -> { // Badge (PR with gold medal if true, clean sunburst lh + category if false)
            val cx = width / 2f
            val isPr = activity?.isPr == true
            val badgeAccent = if (isPr) android.graphics.Color.parseColor("#F59E0B") else accentColor

            // Circular Sunburst Icon with fine radiating rays
            val medalCy = 500f
            val medalR = 86f
            val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = badgeAccent
                strokeWidth = 4f
                strokeCap = Paint.Cap.ROUND
                if (isTransparent) setShadowLayer(8f, 0f, 2f, shadowColor)
            }
            for (i in 0 until 12) {
                val angle = Math.toRadians((i * 30).toDouble())
                val r1 = medalR + 22f
                val r2 = medalR + 50f
                canvas.drawLine(
                    cx + (cos(angle) * r1).toFloat(),
                    medalCy + (sin(angle) * r1).toFloat(),
                    cx + (cos(angle) * r2).toFloat(),
                    medalCy + (sin(angle) * r2).toFloat(),
                    rayPaint
                )
            }
            val circleStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isPr) badgeAccent else whiteColor
                style = Paint.Style.STROKE
                strokeWidth = 6f
                if (isTransparent) setShadowLayer(shadowRadius, 0f, shadowDy, shadowColor)
            }
            canvas.drawCircle(cx, medalCy, medalR, circleStroke)

            val centerIconText = if (isPr) "★" else "lh"
            val centerIconSize = if (isPr) 82f else 68f
            canvas.drawText(
                centerIconText,
                cx,
                medalCy + (if (isPr) 28f else 22f),
                makeTextPaint(badgeAccent, centerIconSize, bold = true, align = Paint.Align.CENTER)
            )

            val rawDist = activity?.distanceKm ?: weeklyRecap?.totalDistanceKm ?: 0.0
            val distHero = when {
                rawDist in 4.8..5.5 -> "5K"
                rawDist in 9.8..10.8 -> "10K"
                rawDist in 20.5..22.0 -> "21K"
                rawDist in 41.5..43.5 -> "42K"
                else -> String.format(Locale.US, "%.2f KM", rawDist)
            }

            // Badge label: strictly honest (no "PR" if isPr == false)
            val sportTag = when (activity?.sportType?.lowercase(Locale.getDefault())) {
                "trail_run" -> "TRAIL RUN"
                "cycling" -> "CYCLING"
                "hike" -> "HIKE"
                "walk" -> "WALK"
                "swim" -> "SWIM"
                "strength" -> "STRENGTH"
                "run" -> "RUN"
                else -> null
            }
            val badgeLabel = if (isPr) {
                "PR · PERSONAL RECORD"
            } else {
                if (sportTag != null) "$distHero $sportTag" else "SESSION DONE"
            }
            canvas.drawText(
                badgeLabel,
                cx,
                710f,
                makeTextPaint(badgeAccent, 38f, bold = true, align = Paint.Align.CENTER).apply { letterSpacing = 0.2f }
            )

            // Distance label
            canvas.drawText(distHero, cx, 855f, makeTextPaint(whiteColor, 108f, bold = true, align = Paint.Align.CENTER))

            // Huge Total Time
            val durStr = formatStickerDuration(activity?.durationSec ?: 0)
            canvas.drawText(durStr, cx, 1085f, makeTextPaint(whiteColor, 200f, bold = true, align = Paint.Align.CENTER))
            canvas.drawText("TOTAL WAKTU", cx, 1148f, makeTextPaint(mutedColor, 34f, bold = true, align = Paint.Align.CENTER).apply { letterSpacing = 0.16f })

            // Pace + Elevation
            val paceStr = formatStickerPace(activity?.avgPaceSecPerKm)
            val elevStr = activity?.elevationGainM?.let { String.format(Locale.US, "+%.0f m EG", it) } ?: ""
            val subLine = if (elevStr.isNotBlank()) "$paceStr   ·   $elevStr" else paceStr
            canvas.drawText(subLine, cx, 1290f, makeTextPaint(whiteColor, 54f, bold = true, align = Paint.Align.CENTER))

            // Thin horizontal accent rule
            canvas.drawLine(cx - 180f, 1385f, cx + 180f, 1385f, dividerPaint)

            // Brand logo centered cleanly at bottom
            drawLogo(centerX = cx, leftX = null, topY = 1480f, targetHeight = 68f)
        }

        1 -> { // Splits / Pemisahan KM (Strava-style Clean Bars)
            drawLogo(centerX = null, leftX = padX, topY = 165f, targetHeight = 56f)

            val title = ellipsizeText(activity?.title ?: "Splits Pace / km", makeTextPaint(whiteColor, 62f), contentW)
            canvas.drawText(title, padX, 340f, makeTextPaint(whiteColor, 62f, bold = true))
            val subMeta = listOfNotNull(
                activity?.activityDate?.take(10),
                activity?.distanceKm?.let { String.format(Locale.US, "%.2f km", it) },
                activity?.avgPaceSecPerKm?.let { "Avg ${formatStickerPace(it)}" }
            ).joinToString("  ·  ")
            canvas.drawText(subMeta, padX, 405f, makeTextPaint(mutedColor, 36f, bold = false))
            canvas.drawLine(padX, 455f, width - padX, 455f, dividerPaint)

            val splits = activity?.splitsJson.orEmpty().take(12)
            if (splits.isEmpty()) {
                canvas.drawText(
                    "Belum ada data splits per km.",
                    padX, 600f, makeTextPaint(mutedColor, 42f, bold = false)
                )
            } else {
                // Header columns
                canvas.drawText("KM", padX, 535f, makeTextPaint(mutedColor, 30f, bold = true))
                canvas.drawText("PACE", width - padX, 535f, makeTextPaint(mutedColor, 30f, bold = true, align = Paint.Align.RIGHT))

                // Fastest pace (smallest duration/pace) = LONGEST bar (100%)
                val durations = splits.map { (it.durationSec ?: it.paceSec ?: 300).coerceAtLeast(1) }
                val fastest = durations.minOrNull() ?: 240
                val slowest = durations.maxOrNull() ?: fastest
                val spread = (slowest - fastest).coerceAtLeast(1)

                val kmColW = 108f
                val paceColW = 210f // dedicated right column so "10:05/km" never clips
                val barStartX = padX + kmColW
                val barMaxW = (width - padX - paceColW) - barStartX

                val barMainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isTeal) android.graphics.Color.WHITE else android.graphics.Color.parseColor("#00BFA5")
                    if (isTransparent) setShadowLayer(8f, 0f, 2f, shadowColor)
                }
                val barTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isTransparent) android.graphics.Color.argb(65, 255, 255, 255) else android.graphics.Color.argb(38, 255, 255, 255)
                }

                val rowStep = if (splits.size > 10) 86f else 98f
                val barH = 44f
                val startY = 585f

                splits.forEachIndexed { idx, split ->
                    val y = startY + idx * rowStep
                    val dur = durations[idx]
                    val normalizedFastest = if (slowest == fastest) 1f else {
                        1f - ((dur - fastest).toFloat() / spread.toFloat())
                    }
                    val barFraction = 0.25f + (0.75f * normalizedFastest.coerceIn(0f, 1f))
                    val barW = barMaxW * barFraction

                    // KM label
                    canvas.drawText(
                        "${split.km ?: (idx + 1)}",
                        padX,
                        y + 34f,
                        makeTextPaint(whiteColor, 40f, bold = true)
                    )
                    // Subtle track + bar
                    canvas.drawRoundRect(RectF(barStartX, y, barStartX + barMaxW, y + barH), 14f, 14f, barTrackPaint)
                    canvas.drawRoundRect(RectF(barStartX, y, barStartX + barW, y + barH), 14f, 14f, barMainPaint)

                    // Right-aligned pace text in dedicated column (no clipping ever)
                    canvas.drawText(
                        formatStickerPace(dur),
                        width - padX,
                        y + 34f,
                        makeTextPaint(whiteColor, 38f, bold = true, align = Paint.Align.RIGHT)
                    )
                }
            }
        }

        2 -> { // Ringkasan Aktivitas (Editorial Stat Grid)
            drawLogo(centerX = null, leftX = padX, topY = 170f, targetHeight = 60f)

            val title = ellipsizeText(activity?.title ?: "Aktivitas", makeTextPaint(whiteColor, 66f), contentW)
            canvas.drawText(title, padX, 420f, makeTextPaint(whiteColor, 66f, bold = true))
            canvas.drawText(
                activity?.activityDate?.take(10) ?: "",
                padX, 490f, makeTextPaint(mutedColor, 38f, bold = false)
            )

            // Hero Distance
            canvas.drawText(
                String.format(Locale.US, "%.2f", activity?.distanceKm ?: 0.0),
                padX, 745f, makeTextPaint(whiteColor, 220f, bold = true)
            )
            canvas.drawText("KILOMETER", padX + 6f, 815f, makeTextPaint(accentColor, 38f, bold = true).apply { letterSpacing = 0.2f })

            // Editorial 2x2 Grid with thin dividers (no gray inner box)
            val gridTop = 920f
            val rowH = 220f
            val midX = width / 2f + 16f

            canvas.drawLine(padX, gridTop, width - padX, gridTop, dividerPaint)
            canvas.drawLine(padX, gridTop + rowH, width - padX, gridTop + rowH, dividerPaint)
            canvas.drawLine(padX, gridTop + rowH * 2, width - padX, gridTop + rowH * 2, dividerPaint)
            canvas.drawLine(midX - 24f, gridTop + 26f, midX - 24f, gridTop + rowH * 2 - 26f, dividerPaint)

            fun drawStatCell(x: Float, y: Float, label: String, value: String) {
                canvas.drawText(label, x, y + 66f, makeTextPaint(mutedColor, 32f, bold = true).apply { letterSpacing = 0.14f })
                canvas.drawText(value, x, y + 150f, makeTextPaint(whiteColor, 72f, bold = true))
            }

            drawStatCell(padX, gridTop, "DURASI", formatStickerDuration(activity?.durationSec ?: 0))
            drawStatCell(midX, gridTop, "PACE", formatStickerPace(activity?.avgPaceSecPerKm))
            drawStatCell(padX, gridTop + rowH, "ELEVASI", activity?.elevationGainM?.let { String.format(Locale.US, "+%.0f m", it) } ?: "-")
            drawStatCell(midX, gridTop + rowH, "AVG HR", activity?.avgHr?.let { "$it bpm" } ?: "-")

            // Gear Pill (with ellipsis safety)
            activity?.gear?.name?.takeIf { it.isNotBlank() }?.let { gearName ->
                val gearText = "Gear: $gearName"
                val gearPaint = makeTextPaint(whiteColor, 36f, bold = true)
                val maxPillTextW = contentW - 88f
                val safeGear = ellipsizeText(gearText, gearPaint, maxPillTextW)
                val textW = gearPaint.measureText(safeGear)
                val pillTop = 1440f
                val pillRect = RectF(padX, pillTop, padX + textW + 64f, pillTop + 82f)
                val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isTeal) android.graphics.Color.argb(50, 255, 255, 255)
                    else android.graphics.Color.argb(if (isTransparent) 130 else 48, 0, 191, 165)
                }
                canvas.drawRoundRect(pillRect, 41f, 41f, pillBg)
                canvas.drawText(safeGear, padX + 32f, pillTop + 53f, gearPaint)
            }
        }

        else -> { // Weekly Recap
            drawLogo(centerX = null, leftX = padX, topY = 170f, targetHeight = 60f)

            val recap = weeklyRecap
            canvas.drawText("WEEKLY RECAP", padX, 410f, makeTextPaint(accentColor, 40f, bold = true).apply { letterSpacing = 0.2f })
            canvas.drawText(
                "${recap?.periodStart ?: "-"}  —  ${recap?.periodEnd ?: "-"}",
                padX, 475f, makeTextPaint(mutedColor, 36f, bold = false)
            )

            canvas.drawText(
                String.format(Locale.US, "%.1f", recap?.totalDistanceKm ?: 0.0),
                padX, 725f, makeTextPaint(whiteColor, 220f, bold = true)
            )
            canvas.drawText("TOTAL KM MINGGU INI", padX + 6f, 795f, makeTextPaint(accentColor, 36f, bold = true).apply { letterSpacing = 0.16f })

            val gridTop = 890f
            val rowH = 215f
            val midX = width / 2f + 16f

            canvas.drawLine(padX, gridTop, width - padX, gridTop, dividerPaint)
            canvas.drawLine(padX, gridTop + rowH, width - padX, gridTop + rowH, dividerPaint)
            canvas.drawLine(padX, gridTop + rowH * 2, width - padX, gridTop + rowH * 2, dividerPaint)
            canvas.drawLine(midX - 24f, gridTop + 26f, midX - 24f, gridTop + rowH * 2 - 26f, dividerPaint)

            fun drawStatCell(x: Float, y: Float, label: String, value: String) {
                canvas.drawText(label, x, y + 66f, makeTextPaint(mutedColor, 32f, bold = true).apply { letterSpacing = 0.14f })
                canvas.drawText(value, x, y + 148f, makeTextPaint(whiteColor, 72f, bold = true))
            }

            drawStatCell(padX, gridTop, "ELEVASI (+EG)", "+${recap?.totalElevationGainM ?: 0} m")
            drawStatCell(midX, gridTop, "DURASI", formatStickerDuration(recap?.totalDurationSec ?: 0))
            drawStatCell(padX, gridTop + rowH, "SESI", "${recap?.sessionCount ?: 0} sesi")
            drawStatCell(midX, gridTop + rowH, "STREAK", "${recap?.streakDays ?: 0} hari")

            // Plan Adherence Badge
            val adherenceText = "Kepatuhan Plan: ${recap?.planAdherencePct?.let { "$it%" } ?: "-"}"
            val badgePaint = makeTextPaint(whiteColor, 40f, bold = true)
            val badgeW = badgePaint.measureText(adherenceText) + 76f
            val badgeTop = 1410f
            val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isTeal) android.graphics.Color.argb(60, 255, 255, 255)
                else android.graphics.Color.argb(if (isTransparent) 150 else 58, 0, 191, 165)
            }
            canvas.drawRoundRect(RectF(padX, badgeTop, padX + badgeW, badgeTop + 88f), 44f, 44f, badgeBg)
            canvas.drawText(adherenceText, padX + 38f, badgeTop + 57f, badgePaint)
        }
    }

    // 5. Crisp, readable Footer
    val footerColor = if (isTransparent) android.graphics.Color.WHITE else mutedColor
    canvas.drawText(
        "Personal Endurance & Trail Coach",
        width / 2f,
        1775f,
        makeTextPaint(footerColor, 34f, bold = false, align = Paint.Align.CENTER)
    )

    return bmp
}

private fun ellipsizeText(text: String, paint: Paint, maxWidth: Float): String {
    val tp = TextPaint(paint)
    return TextUtils.ellipsize(text, tp, maxWidth, TextUtils.TruncateAt.END).toString()
}

private fun shareBitmap(context: Context, bitmap: Bitmap) {
    try {
        val dir = File(context.cacheDir, "stickers").apply { mkdirs() }
        val file = File(dir, "lasthopes_sticker_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan ke IG Story / Sosmed"))
    } catch (e: Exception) {
        Toast.makeText(context, "Gagal membagikan: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

private fun saveBitmapToGallery(context: Context, bitmap: Bitmap) {
    try {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "lasthopes_${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/lasthopes.coach")
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            Toast.makeText(context, "Sticker disimpan ke Galeri.", Toast.LENGTH_SHORT).show()
        }
    } catch (e: Exception) {
        Toast.makeText(context, "Gagal menyimpan: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

private fun formatStickerDuration(sec: Int): String {
    if (sec <= 0) return "-"
    val h = sec / 3600
    val m = (sec % 3600) / 60
    val s = sec % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s) else String.format(Locale.US, "%02d:%02d", m, s)
}

private fun formatStickerPace(sec: Int?): String {
    if (sec == null || sec <= 0) return "-"
    return String.format(Locale.US, "%d:%02d/km", sec / 60, sec % 60)
}
