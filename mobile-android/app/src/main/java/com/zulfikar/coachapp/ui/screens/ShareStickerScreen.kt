package com.zulfikar.coachapp.ui.screens

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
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

private val STICKER_TEMPLATES = listOf("Badge", "Splits", "Ringkasan", "Mingguan")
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
    val wF = width.toFloat()
    val hF = height.toFloat()
    val shadowColor = android.graphics.Color.argb(if (isTransparent) 220 else 90, 0, 0, 0)
    val shadowRadius = if (isTransparent) 18f else 6f
    val shadowDy = if (isTransparent) 5f else 2f

    // Palette
    val whiteColor = android.graphics.Color.WHITE
    val limeColor = android.graphics.Color.parseColor("#A3E635")
    val mutedColor = if (isTeal) android.graphics.Color.parseColor("#D5F2ED") else android.graphics.Color.parseColor("#C7D5D2")
    val accentColor = if (isTeal) android.graphics.Color.parseColor("#A7F3D0") else android.graphics.Color.parseColor("#2DD4BF")
    val dividerColor = if (isTransparent) android.graphics.Color.argb(150, 255, 255, 255) else android.graphics.Color.argb(58, 255, 255, 255)

    // 1. Rich Background with Ambient Glow + Topographic Contours + Editorial Frame
    when (bgIdx) {
        1 -> { // Dark editorial (#070D0C -> #101C1A)
            val basePaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, wF * 0.4f, hF,
                    android.graphics.Color.parseColor("#070D0C"),
                    android.graphics.Color.parseColor("#101D1A"),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, wF, hF, basePaint)

            val glowTop = Paint().apply {
                shader = RadialGradient(
                    wF * 0.85f, hF * 0.14f, wF * 0.78f,
                    android.graphics.Color.argb(68, 45, 212, 191),
                    android.graphics.Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, wF, hF, glowTop)

            val glowBottom = Paint().apply {
                shader = RadialGradient(
                    wF * 0.18f, hF * 0.86f, wF * 0.72f,
                    android.graphics.Color.argb(46, 163, 230, 53),
                    android.graphics.Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, wF, hF, glowBottom)
        }
        2 -> { // Deep Teal editorial (#00796B -> #002F29)
            val bgPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, wF * 0.55f, hF,
                    android.graphics.Color.parseColor("#00796B"),
                    android.graphics.Color.parseColor("#002F29"),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, wF, hF, bgPaint)

            val glowTeal = Paint().apply {
                shader = RadialGradient(
                    wF * 0.82f, hF * 0.18f, wF * 0.75f,
                    android.graphics.Color.argb(65, 163, 230, 53),
                    android.graphics.Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, wF, hF, glowTeal)
        }
        else -> {
            canvas.drawColor(android.graphics.Color.TRANSPARENT)
        }
    }

    // Subtle topographic arcs & hairline poster frame (non-transparent modes)
    if (!isTransparent) {
        val contourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = android.graphics.Color.argb(if (isTeal) 26 else 22, 255, 255, 255)
        }
        for (i in 1..4) {
            canvas.drawCircle(wF * 0.92f, hF * 0.12f, 180f + i * 115f, contourPaint)
        }
        for (i in 1..3) {
            canvas.drawCircle(wF * 0.08f, hF * 0.88f, 160f + i * 105f, contourPaint)
        }
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = android.graphics.Color.argb(42, 255, 255, 255)
        }
        canvas.drawRoundRect(RectF(42f, 42f, wF - 42f, hF - 42f), 44f, 44f, framePaint)
    }

    // 2. Typography helpers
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

    val padX = 92f
    val contentW = wF - padX * 2f

    // 3. Brand logo helper
    fun drawLogo(centerX: Float?, leftX: Float?, topY: Float, targetHeight: Float) {
        if (logoBitmap != null && logoBitmap.height > 0) {
            val scale = targetHeight / logoBitmap.height.toFloat()
            val targetW = logoBitmap.width * scale
            val x = centerX?.minus(targetW / 2f) ?: leftX ?: padX
            val dest = RectF(x, topY, x + targetW, topY + targetHeight)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = PorterDuffColorFilter(whiteColor, PorterDuff.Mode.SRC_IN)
                if (isTransparent) setShadowLayer(shadowRadius, 0f, shadowDy, shadowColor)
            }
            canvas.drawBitmap(logoBitmap, Rect(0, 0, logoBitmap.width, logoBitmap.height), dest, paint)
        } else {
            val p = makeTextPaint(whiteColor, 48f, bold = true, align = if (centerX != null) Paint.Align.CENTER else Paint.Align.LEFT)
            canvas.drawText("lasthopes.coach", centerX ?: leftX ?: padX, topY + targetHeight * 0.78f, p)
        }
    }

    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = dividerColor
        strokeWidth = 2f
    }

    // Small helper for subtle pill badges
    fun drawPill(x: Float, y: Float, text: String, bgColor: Int, textColor: Int, textSize: Float = 30f): Float {
        val p = makeTextPaint(textColor, textSize, bold = true)
        val tw = p.measureText(text)
        val h = textSize * 2.1f
        val rect = RectF(x, y, x + tw + 48f, y + h)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            if (isTransparent) setShadowLayer(8f, 0f, 3f, android.graphics.Color.argb(120, 0, 0, 0))
        }
        canvas.drawRoundRect(rect, h / 2f, h / 2f, bg)
        canvas.drawText(text, x + 24f, y + h * 0.67f, p)
        return rect.width()
    }

    // 4. Template contents
    when (templateIdx) {
        0 -> { // Badge (Premium Medal + Glow + Mini Elevation)
            val cx = wF / 2f
            val isPr = activity?.isPr == true
            val badgeAccent = if (isPr) android.graphics.Color.parseColor("#F59E0B") else limeColor

            // Soft halo behind medal
            val medalCy = 460f
            val medalR = 92f
            if (!isTransparent) {
                val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        cx, medalCy, medalR * 2.4f,
                        android.graphics.Color.argb(65, android.graphics.Color.red(badgeAccent), android.graphics.Color.green(badgeAccent), android.graphics.Color.blue(badgeAccent)),
                        android.graphics.Color.TRANSPARENT,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(cx, medalCy, medalR * 2.4f, halo)
            }

            // Outer dashed/ray sunburst
            val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = badgeAccent
                strokeWidth = 5f
                strokeCap = Paint.Cap.ROUND
                if (isTransparent) setShadowLayer(8f, 0f, 2f, shadowColor)
            }
            for (i in 0 until 12) {
                val angle = Math.toRadians((i * 30).toDouble())
                val r1 = medalR + 24f
                val r2 = medalR + 54f
                canvas.drawLine(
                    cx + (cos(angle) * r1).toFloat(),
                    medalCy + (sin(angle) * r1).toFloat(),
                    cx + (cos(angle) * r2).toFloat(),
                    medalCy + (sin(angle) * r2).toFloat(),
                    rayPaint
                )
            }
            val circleFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(if (isTransparent) 130 else 36, android.graphics.Color.red(badgeAccent), android.graphics.Color.green(badgeAccent), android.graphics.Color.blue(badgeAccent))
            }
            canvas.drawCircle(cx, medalCy, medalR, circleFill)

            val circleStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isPr) badgeAccent else whiteColor
                style = Paint.Style.STROKE
                strokeWidth = 6f
                if (isTransparent) setShadowLayer(shadowRadius, 0f, shadowDy, shadowColor)
            }
            canvas.drawCircle(cx, medalCy, medalR, circleStroke)

            val centerIconText = if (isPr) "★" else "lh"
            val centerIconSize = if (isPr) 86f else 72f
            canvas.drawText(
                centerIconText,
                cx,
                medalCy + (if (isPr) 30f else 24f),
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

            val sportTag = when (activity?.sportType?.lowercase(Locale.getDefault())) {
                "trail_run" -> "TRAIL RUN"
                "cycling" -> "CYCLING"
                "hike" -> "HIKE"
                "walk" -> "WALK"
                "swim" -> "SWIM"
                "strength" -> "STRENGTH"
                "run" -> "RUN"
                else -> "SESSION"
            }
            val badgeLabel = if (isPr) "PR · PERSONAL RECORD" else "$distHero · $sportTag"
            canvas.drawText(
                badgeLabel,
                cx,
                675f,
                makeTextPaint(badgeAccent, 36f, bold = true, align = Paint.Align.CENTER).apply { letterSpacing = 0.22f }
            )

            canvas.drawText(distHero, cx, 830f, makeTextPaint(whiteColor, 114f, bold = true, align = Paint.Align.CENTER))

            val durStr = formatStickerDuration(activity?.durationSec ?: 0)
            canvas.drawText(durStr, cx, 1060f, makeTextPaint(whiteColor, 206f, bold = true, align = Paint.Align.CENTER))
            canvas.drawText("TOTAL WAKTU", cx, 1126f, makeTextPaint(mutedColor, 34f, bold = true, align = Paint.Align.CENTER).apply { letterSpacing = 0.18f })

            val paceStr = formatStickerPace(activity?.avgPaceSecPerKm)
            val elevStr = activity?.elevationGainM?.let { String.format(Locale.US, "+%.0f m EG", it) } ?: ""
            val subLine = if (elevStr.isNotBlank()) "$paceStr   ·   $elevStr" else paceStr
            canvas.drawText(subLine, cx, 1255f, makeTextPaint(whiteColor, 54f, bold = true, align = Paint.Align.CENTER))

            val seed = activity?.title ?: distHero
            drawElevationSparkline(
                canvas,
                RectF(padX + 40f, 1320f, wF - padX - 40f, 1465f),
                badgeAccent,
                android.graphics.Color.argb(38, android.graphics.Color.red(badgeAccent), android.graphics.Color.green(badgeAccent), android.graphics.Color.blue(badgeAccent)),
                seed, activity?.routePoints.orEmpty())

            drawLogo(centerX = cx, leftX = null, topY = 1545f, targetHeight = 66f)
        }

        1 -> { // Splits / Pemisahan KM (Gradient Bars + Highlight Tercepat)
            drawLogo(centerX = null, leftX = padX, topY = 145f, targetHeight = 56f)

            val cleanTitle = toTitleCaseSticker(activity?.title ?: "Splits Pace / km")
            val title = ellipsizeText(cleanTitle, makeTextPaint(whiteColor, 64f), contentW)
            canvas.drawText(title, padX, 325f, makeTextPaint(whiteColor, 64f, bold = true))
            val subMeta = listOfNotNull(
                activity?.activityDate?.take(10),
                activity?.distanceKm?.let { String.format(Locale.US, "%.2f km", it) },
                activity?.avgPaceSecPerKm?.let { "Avg ${formatStickerPace(it)}" }
            ).joinToString("  ·  ")
            canvas.drawText(subMeta, padX, 392f, makeTextPaint(mutedColor, 36f, bold = false))
            canvas.drawLine(padX, 442f, wF - padX, 442f, dividerPaint)

            val splits = activity?.splitsJson.orEmpty().take(12)
            if (splits.isEmpty()) {
                canvas.drawText("Belum ada data splits per km.", padX, 600f, makeTextPaint(mutedColor, 42f, bold = false))
            } else {
                canvas.drawText("KM", padX, 515f, makeTextPaint(mutedColor, 30f, bold = true).apply { letterSpacing = 0.14f })
                canvas.drawText("PACE", wF - padX, 515f, makeTextPaint(mutedColor, 30f, bold = true, align = Paint.Align.RIGHT).apply { letterSpacing = 0.14f })

                val durations = splits.map { (it.durationSec ?: it.paceSec ?: 300).coerceAtLeast(1) }
                val fastest = durations.minOrNull() ?: 240
                val slowest = durations.maxOrNull() ?: fastest
                val spread = (slowest - fastest).coerceAtLeast(1)

                val kmColW = 104f
                val paceColW = 220f
                val barStartX = padX + kmColW
                val barMaxW = (wF - padX - paceColW) - barStartX

                val barTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isTransparent) android.graphics.Color.argb(95, 0, 0, 0) else android.graphics.Color.argb(38, 255, 255, 255)
                }

                val rowStep = if (splits.size > 10) 86f else 102f
                val barH = 48f
                val startY = 562f

                splits.forEachIndexed { idx, split ->
                    val y = startY + idx * rowStep
                    val dur = durations[idx]
                    val isFastest = dur == fastest && splits.size > 1
                    val normalizedFastest = if (slowest == fastest) 1f else {
                        1f - ((dur - fastest).toFloat() / spread.toFloat())
                    }
                    val barFraction = 0.25f + (0.75f * normalizedFastest.coerceIn(0f, 1f))
                    val barW = barMaxW * barFraction

                    // KM label
                    canvas.drawText(
                        "${split.km ?: (idx + 1)}",
                        padX,
                        y + 36f,
                        makeTextPaint(if (isFastest) limeColor else whiteColor, 40f, bold = true)
                    )

                    // Track + gradient bar
                    canvas.drawRoundRect(RectF(barStartX, y, barStartX + barMaxW, y + barH), 24f, 24f, barTrackPaint)
                    val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            barStartX, y, barStartX + barW, y,
                            if (isFastest) android.graphics.Color.parseColor("#65A30D") else if (isTeal) android.graphics.Color.parseColor("#5EEAD4") else android.graphics.Color.parseColor("#0D9488"),
                            if (isFastest) limeColor else whiteColor,
                            Shader.TileMode.CLAMP
                        )
                        if (isTransparent) setShadowLayer(8f, 0f, 2f, shadowColor)
                    }
                    canvas.drawRoundRect(RectF(barStartX, y, barStartX + barW, y + barH), 24f, 24f, barPaint)

                    // Pace label
                    canvas.drawText(
                        formatStickerPace(dur),
                        wF - padX,
                        y + 36f,
                        makeTextPaint(if (isFastest) limeColor else whiteColor, 38f, bold = true, align = Paint.Align.RIGHT)
                    )
                }

                // Footer note for fastest split
                if (splits.size > 1) {
                    val fastIdx = durations.indexOf(fastest)
                    drawPill(
                        padX,
                        1560f,
                        "Tercepat: KM ${splits[fastIdx].km ?: (fastIdx + 1)} (${formatStickerPace(fastest)})",
                        android.graphics.Color.argb(if (isTransparent) 190 else 55, 163, 230, 53),
                        whiteColor,
                        30f
                    )
                }
            }
        }

        2 -> { // Ringkasan Aktivitas (Editorial Poster + Elevation Silhouette)
            drawLogo(centerX = null, leftX = padX, topY = 148f, targetHeight = 58f)

            val sportBadge = when (activity?.sportType?.lowercase(Locale.getDefault())) {
                "trail_run" -> "TRAIL RUN"
                "cycling" -> "CYCLING"
                "hike" -> "HIKE"
                "walk" -> "WALK"
                "swim" -> "SWIM"
                "strength" -> "STRENGTH"
                else -> "RUN"
            }
            val pillRightPaint = makeTextPaint(limeColor, 26f, bold = true)
            val pillW = pillRightPaint.measureText(sportBadge) + 44f
            drawPill(
                wF - padX - pillW,
                148f,
                sportBadge,
                android.graphics.Color.argb(if (isTransparent) 180 else 44, 163, 230, 53),
                if (isTransparent) whiteColor else limeColor,
                26f
            )

            val cleanTitle = toTitleCaseSticker(activity?.title ?: "Aktivitas")
            val title = ellipsizeText(cleanTitle, makeTextPaint(whiteColor, 68f), contentW)
            canvas.drawText(title, padX, 375f, makeTextPaint(whiteColor, 68f, bold = true))
            canvas.drawText(
                activity?.activityDate?.take(10) ?: "",
                padX, 442f, makeTextPaint(mutedColor, 38f, bold = false)
            )

            // Hero Distance
            canvas.drawText(
                String.format(Locale.US, "%.2f", activity?.distanceKm ?: 0.0),
                padX, 710f, makeTextPaint(whiteColor, 230f, bold = true)
            )
            canvas.drawText("KILOMETER", padX + 6f, 778f, makeTextPaint(limeColor, 38f, bold = true).apply { letterSpacing = 0.22f })

            // Editorial 2x2 Grid
            val gridTop = 875f
            val rowH = 215f
            val midX = wF / 2f + 16f

            canvas.drawLine(padX, gridTop, wF - padX, gridTop, dividerPaint)
            canvas.drawLine(padX, gridTop + rowH, wF - padX, gridTop + rowH, dividerPaint)
            canvas.drawLine(padX, gridTop + rowH * 2, wF - padX, gridTop + rowH * 2, dividerPaint)
            canvas.drawLine(midX - 24f, gridTop + 26f, midX - 24f, gridTop + rowH * 2 - 26f, dividerPaint)

            fun drawStatCell(x: Float, y: Float, label: String, value: String) {
                canvas.drawText(label, x, y + 66f, makeTextPaint(mutedColor, 30f, bold = true).apply { letterSpacing = 0.16f })
                canvas.drawText(value, x, y + 148f, makeTextPaint(whiteColor, 72f, bold = true))
            }

            drawStatCell(padX, gridTop, "DURASI", formatStickerDuration(activity?.durationSec ?: 0))
            drawStatCell(midX, gridTop, "PACE", formatStickerPace(activity?.avgPaceSecPerKm))
            drawStatCell(padX, gridTop + rowH, "ELEVASI", activity?.elevationGainM?.let { String.format(Locale.US, "+%.0f m", it) } ?: "-")
            drawStatCell(midX, gridTop + rowH, "AVG HR", activity?.avgHr?.let { "$it bpm" } ?: "-")

            // Gear Pill
            activity?.gear?.name?.takeIf { it.isNotBlank() }?.let { gearName ->
                val gearText = ellipsizeText("Gear: $gearName", makeTextPaint(whiteColor, 34f), contentW - 80f)
                drawPill(
                    padX,
                    1365f,
                    gearText,
                    if (isTeal) android.graphics.Color.argb(56, 255, 255, 255)
                    else android.graphics.Color.argb(if (isTransparent) 165 else 46, 45, 212, 191),
                    whiteColor,
                    34f
                )
            }

            // Elevation silhouette filling empty space above footer
            drawElevationSparkline(
                canvas,
                RectF(padX, 1495f, wF - padX, 1675f),
                limeColor,
                android.graphics.Color.argb(40, 163, 230, 53),
                cleanTitle, activity?.routePoints.orEmpty())
        }

        else -> { // Mingguan / Weekly Recap (Progress Bar + Silhouette)
            drawLogo(centerX = null, leftX = padX, topY = 148f, targetHeight = 58f)

            val recap = weeklyRecap
            drawPill(
                padX,
                290f,
                "REKAP MINGGUAN",
                android.graphics.Color.argb(if (isTransparent) 180 else 44, 163, 230, 53),
                if (isTransparent) whiteColor else limeColor,
                28f
            )
            canvas.drawText(
                "${recap?.periodStart ?: "-"}  —  ${recap?.periodEnd ?: "-"}",
                padX, 412f, makeTextPaint(mutedColor, 36f, bold = false)
            )

            canvas.drawText(
                String.format(Locale.US, "%.1f", recap?.totalDistanceKm ?: 0.0),
                padX, 685f, makeTextPaint(whiteColor, 230f, bold = true)
            )
            canvas.drawText("TOTAL KM MINGGU INI", padX + 6f, 755f, makeTextPaint(limeColor, 36f, bold = true).apply { letterSpacing = 0.18f })

            val gridTop = 845f
            val rowH = 215f
            val midX = wF / 2f + 16f

            canvas.drawLine(padX, gridTop, wF - padX, gridTop, dividerPaint)
            canvas.drawLine(padX, gridTop + rowH, wF - padX, gridTop + rowH, dividerPaint)
            canvas.drawLine(padX, gridTop + rowH * 2, wF - padX, gridTop + rowH * 2, dividerPaint)
            canvas.drawLine(midX - 24f, gridTop + 26f, midX - 24f, gridTop + rowH * 2 - 26f, dividerPaint)

            fun drawStatCell(x: Float, y: Float, label: String, value: String) {
                canvas.drawText(label, x, y + 66f, makeTextPaint(mutedColor, 30f, bold = true).apply { letterSpacing = 0.16f })
                canvas.drawText(value, x, y + 148f, makeTextPaint(whiteColor, 72f, bold = true))
            }

            drawStatCell(padX, gridTop, "ELEVASI (+EG)", "+${recap?.totalElevationGainM ?: 0} m")
            drawStatCell(midX, gridTop, "DURASI", formatStickerDuration(recap?.totalDurationSec ?: 0))
            drawStatCell(padX, gridTop + rowH, "SESI", "${recap?.sessionCount ?: 0} sesi")
            drawStatCell(midX, gridTop + rowH, "STREAK", "${recap?.streakDays ?: 0} hari")

            // Adherence card with visual progress bar
            val adherencePct = (recap?.planAdherencePct ?: 0).coerceIn(0, 100)
            val cardTop = 1350f
            val cardRect = RectF(padX, cardTop, wF - padX, cardTop + 128f)
            val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isTransparent) android.graphics.Color.argb(150, 0, 0, 0) else android.graphics.Color.argb(38, 255, 255, 255)
            }
            canvas.drawRoundRect(cardRect, 28f, 28f, cardBg)
            canvas.drawText("KEPATUHAN PLAN", padX + 34f, cardTop + 52f, makeTextPaint(mutedColor, 28f, bold = true).apply { letterSpacing = 0.14f })
            canvas.drawText("${recap?.planAdherencePct?.let { "$it%" } ?: "-"}", wF - padX - 34f, cardTop + 54f, makeTextPaint(limeColor, 38f, bold = true, align = Paint.Align.RIGHT))

            val barLeft = padX + 34f
            val barRight = wF - padX - 34f
            val barTopY = cardTop + 78f
            val barTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.argb(55, 255, 255, 255) }
            val barFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = limeColor }
            canvas.drawRoundRect(RectF(barLeft, barTopY, barRight, barTopY + 22f), 11f, 11f, barTrack)
            val fillRight = barLeft + (barRight - barLeft) * (adherencePct / 100f)
            if (fillRight > barLeft + 4f) {
                canvas.drawRoundRect(RectF(barLeft, barTopY, fillRight, barTopY + 22f), 11f, 11f, barFill)
            }

            // Silhouette accent below card
            drawElevationSparkline(
                canvas,
                RectF(padX, 1525f, wF - padX, 1680f),
                accentColor,
                android.graphics.Color.argb(36, android.graphics.Color.red(accentColor), android.graphics.Color.green(accentColor), android.graphics.Color.blue(accentColor)),
                "${recap?.periodStart}_${recap?.totalDistanceKm}", activity?.routePoints.orEmpty())
        }
    }

    // 5. Crisp Footer
    val footerColor = if (isTransparent) android.graphics.Color.WHITE else mutedColor
    canvas.drawText(
        "Personal Endurance & Trail Coach",
        wF / 2f,
        1775f,
        makeTextPaint(footerColor, 32f, bold = false, align = Paint.Align.CENTER).apply { letterSpacing = 0.08f }
    )

    return bmp
}
private fun toTitleCaseSticker(raw: String): String {
    return raw.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .joinToString(" ") { word ->
            if (word.length <= 3 && word.all { it.isLetter() && it.lowercase() in setOf("3x", "2x", "km", "hr") }) word
            else word.lowercase().replaceFirstChar { it.uppercase() }
        }
}

private fun drawElevationSparkline(
    canvas: Canvas,
    rect: RectF,
    strokeColor: Int,
    fillColor: Int,
    seed: String,
    routePoints: List<com.zulfikar.coachapp.data.remote.RoutePointDto> = emptyList()
) {
    if (routePoints.size < 2) return

    val hasElevation = routePoints.count { it.ele != null } >= 2
    val gap = 24f
    val mapRect = if (hasElevation) {
        RectF(rect.left, rect.top, rect.left + (rect.width() * 0.42f), rect.bottom)
    } else {
        rect
    }
    val elevRect = if (hasElevation) {
        RectF(mapRect.right + gap, rect.top, rect.right, rect.bottom)
    } else {
        null
    }

    // 1. Siluet rute peta GPX asli (dengan koreksi rasio cos(lat))
    val avgLatRad = Math.toRadians(routePoints.map { it.lat }.average())
    val lonScale = kotlin.math.cos(avgLatRad).coerceAtLeast(0.1)
    val minX = routePoints.minOf { it.lon * lonScale }
    val maxX = routePoints.maxOf { it.lon * lonScale }
    val minY = routePoints.minOf { it.lat }
    val maxY = routePoints.maxOf { it.lat }
    val spanX = (maxX - minX).coerceAtLeast(1e-6)
    val spanY = (maxY - minY).coerceAtLeast(1e-6)
    val pad = 6f
    val availW = (mapRect.width() - pad * 2f).coerceAtLeast(1f)
    val availH = (mapRect.height() - pad * 2f).coerceAtLeast(1f)
    val scale = minOf(availW / spanX, availH / spanY)
    val drawW = (spanX * scale).toFloat()
    val drawH = (spanY * scale).toFloat()
    val offsetX = mapRect.left + (mapRect.width() - drawW) / 2f
    val offsetY = mapRect.top + (mapRect.height() - drawH) / 2f

    val mapPath = android.graphics.Path()
    var startX = 0f; var startY = 0f
    var endX = 0f; var endY = 0f
    routePoints.forEachIndexed { idx, pt ->
        val x = offsetX + (((pt.lon * lonScale) - minX) * scale).toFloat()
        val y = offsetY + drawH - ((pt.lat - minY) * scale).toFloat()
        if (idx == 0) {
            mapPath.moveTo(x, y)
            startX = x; startY = y
        } else {
            mapPath.lineTo(x, y)
            endX = x; endY = y
        }
    }
    val mapStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = strokeColor
        style = Paint.Style.STROKE
        strokeWidth = 5.5f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    canvas.drawPath(mapPath, mapStroke)

    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    dotPaint.color = android.graphics.Color.WHITE
    canvas.drawCircle(startX, startY, 6f, dotPaint)
    dotPaint.color = strokeColor
    canvas.drawCircle(endX, endY, 6.5f, dotPaint)

    // 2. Profil elevasi asli dari GPX
    if (elevRect != null) {
        val eles = routePoints.mapNotNull { it.ele }
        val minEle = eles.minOrNull() ?: 0.0
        val maxEle = eles.maxOrNull() ?: minEle
        val eleRange = (maxEle - minEle).coerceAtLeast(1.0)
        val ePadY = 10f
        val eUsableH = (elevRect.height() - ePadY * 2f).coerceAtLeast(1f)

        val linePath = android.graphics.Path()
        val fillPath = android.graphics.Path()
        eles.forEachIndexed { idx, ele ->
            val plotLeft = elevRect.left + 62f; val plotW = (elevRect.right - plotLeft).coerceAtLeast(1f); val x = plotLeft + (idx.toFloat() / (eles.size - 1).coerceAtLeast(1)) * plotW
            val y = elevRect.bottom - ePadY - (((ele - minEle) / eleRange).toFloat() * eUsableH)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(plotLeft, elevRect.bottom)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(elevRect.right, elevRect.bottom)
        fillPath.close()

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        }
        val elevStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = strokeColor
            style = Paint.Style.STROKE
            strokeWidth = 4.5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        canvas.drawPath(fillPath, fillPaint)
        canvas.drawPath(linePath, elevStroke)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(185, 255, 255, 255)
            textSize = 22f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("${maxEle.toInt()}m", elevRect.left + 52f, elevRect.top + 22f, labelPaint)
        canvas.drawText("${minEle.toInt()}m", elevRect.left + 52f, elevRect.bottom - 4f, labelPaint)
    }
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
