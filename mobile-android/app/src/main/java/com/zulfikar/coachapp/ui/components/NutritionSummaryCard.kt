package com.zulfikar.coachapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfikar.coachapp.data.remote.AthleteProfileDto
import com.zulfikar.coachapp.ui.theme.AthleticLime
import com.zulfikar.coachapp.ui.theme.CoachGreenContainer
import com.zulfikar.coachapp.ui.theme.CoachOnGreenContainer
import kotlin.math.roundToInt

@Composable
fun NutritionSummaryCard(
    profile: AthleteProfileDto?,
    hasSessionToday: Boolean = false,
    onOpenProfile: () -> Unit = {}
) {
    val bmr = profile?.bmrKcal
    val weightKg = profile?.weightKg

    if (bmr == null || weightKg == null) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, AthleticLime.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenProfile)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "NUTRISI HARIAN",
                    style = MaterialTheme.typography.labelSmall,
                    color = AthleticLime,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = "Lengkapi Profil Atlet untuk menghitung target kalori & makro",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Ketuk untuk mengisi tinggi, berat, tanggal lahir, & jenis kelamin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    // Estimasi TDEE berdasarkan frekuensi latihan mingguan + bonus kecil jika ada sesi hari ini
    val days = profile.weeklyDaysAvailable
    val baseMultiplier = when {
        days >= 6 -> 1.725
        days >= 4 -> 1.55
        days >= 2 -> 1.375
        else -> 1.2
    }
    val effectiveMultiplier = if (hasSessionToday) (baseMultiplier + 0.08).coerceAtMost(1.9) else baseMultiplier
    val targetKcal = (bmr * effectiveMultiplier).roundToInt()

    // Makro harian berbasis berat badan (g/kg) untuk atlet endurance/trail
    val proteinMin = profile.proteinMinG ?: (weightKg * 1.6).roundToInt()
    val proteinMax = profile.proteinMaxG ?: (weightKg * 2.2).roundToInt()
    val proteinTarget = ((proteinMin + proteinMax) / 2.0).roundToInt()
    val fatTarget = (weightKg * 0.9).roundToInt().coerceAtLeast(35)
    val remainingKcal = (targetKcal - (proteinTarget * 4) - (fatTarget * 9)).coerceAtLeast(200)
    val carbTarget = (remainingKcal / 4.0).roundToInt()

    val proteinPct = ((proteinTarget * 4f) / targetKcal).coerceIn(0f, 1f)
    val carbPct = ((carbTarget * 4f) / targetKcal).coerceIn(0f, 1f)
    val fatPct = ((fatTarget * 9f) / targetKcal).coerceIn(0f, 1f)

    CoachCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "RINGKASAN NUTRISI HARIAN",
                        style = MaterialTheme.typography.labelSmall,
                        color = AthleticLime,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = "$targetKcal kcal",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.clickable(onClick = onOpenProfile)
                ) {
                    Text(
                        text = "BMR $bmr",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MacroStatItem(
                    label = "Protein",
                    value = "${proteinTarget}g",
                    sub = "$proteinMin–${proteinMax}g",
                    progress = proteinPct,
                    barColor = AthleticLime,
                    modifier = Modifier.weight(1f)
                )
                MacroStatItem(
                    label = "Karbo",
                    value = "${carbTarget}g",
                    sub = if (hasSessionToday) "Hari latihan" else "Hari istirahat",
                    progress = carbPct,
                    barColor = Color(0xFF4FC3F7),
                    modifier = Modifier.weight(1f)
                )
                MacroStatItem(
                    label = "Lemak",
                    value = "${fatTarget}g",
                    sub = "~0.9g/kg",
                    progress = fatPct,
                    barColor = Color(0xFFFFB74D),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MacroStatItem(
    label: String,
    value: String,
    sub: String,
    progress: Float,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            LinearProgressIndicator(
                progress = { progress },
                color = barColor,
                trackColor = MaterialTheme.colorScheme.outline,
                gapSize = 0.dp,
                drawStopIndicator = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp
            )
        }
    }
}