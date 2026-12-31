package com.zulfikar.coachapp.data.gpx

import android.content.Context
import android.content.Intent
import com.zulfikar.coachapp.data.remote.ActiveGoalDto
import java.util.Locale

object RaceStrategyShare {

    fun buildStrategyText(
        goal: ActiveGoalDto?,
        route: GpxRouteData?
    ): String {
        val title = goal?.title ?: route?.name ?: "Rencana Race"
        val distKm = route?.totalDistanceKm ?: goal?.targetDistanceKm
        val gainM = route?.elevationGainM ?: goal?.targetElevationM
        val lossM = route?.elevationLossM ?: goal?.elevationLossM
        val maxEleM = route?.maxElevationM ?: goal?.maxElevationM
        val maxGrad = route?.maxGradientPct ?: goal?.maxGradientPct

        val sb = StringBuilder()
        sb.appendLine("🏁 STRATEGI RACE — $title")
        sb.appendLine("────────────────────────")
        goal?.eventDate?.takeIf { it.isNotBlank() }?.let {
            sb.appendLine("📅 Tanggal Target: $it")
        }
        goal?.location?.takeIf { it.isNotBlank() }?.let {
            sb.appendLine("📍 Lokasi: $it")
        }
        distKm?.let { sb.appendLine("📏 Jarak: ${String.format(Locale.US, "%.1f", it)} km") }
        gainM?.let {
            val lossPart = lossM?.let { l -> " / -${l} m EL" } ?: ""
            sb.appendLine("⛰️ Elevasi: +${it} m EG$lossPart")
        }
        maxEleM?.let { sb.appendLine("🔝 Puncak: $it mdpl") }
        maxGrad?.let { sb.appendLine("📈 Gradien Maks: ${String.format(Locale.US, "%.1f", it)}%") }
        goal?.targetDurationMin?.let { sb.appendLine("⏱️ Target Finish: ${formatMin(it)}") }
        goal?.cutOffTimeMin?.let { sb.appendLine("🚨 Cut-Off Time: ${formatMin(it)}") }
        goal?.targetPace?.takeIf { it.isNotBlank() }?.let { sb.appendLine("🏃 Target Pace: $it") }
        goal?.checkpointsNotes?.takeIf { it.isNotBlank() }?.let {
            sb.appendLine()
            sb.appendLine("💧 Checkpoint / Water Station:")
            sb.appendLine(it)
        }
        goal?.nutritionNotes?.takeIf { it.isNotBlank() }?.let {
            sb.appendLine()
            sb.appendLine("🍌 Nutrisi & Hidrasi:")
            sb.appendLine(it)
        }
        goal?.notes?.takeIf { it.isNotBlank() }?.let {
            sb.appendLine()
            sb.appendLine("📝 Catatan:")
            sb.appendLine(it)
        }
        sb.appendLine()
        sb.append("Dibuat dengan lasthopes.coach")
        return sb.toString().trim()
    }

    fun shareText(context: Context, title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Strategi Race: $title")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan Strategi Race"))
    }

    private fun formatMin(totalMin: Int): String {
        val h = totalMin / 60
        val m = totalMin % 60
        return if (h > 0) "${h}j ${m}m" else "${m}m"
    }
}
