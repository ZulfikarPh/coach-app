package com.zulfikar.coachapp.data.gpx

import android.content.Context
import android.net.Uri
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class GpxPoint(
    val lat: Double,
    val lon: Double,
    val elevM: Double,
    val distKm: Double,
    val gradientPct: Double = 0.0
)

data class GpxRouteData(
    val name: String,
    val fileName: String? = null,
    val sourceUri: Uri? = null,
    val totalDistanceKm: Double,
    val elevationGainM: Int,
    val elevationLossM: Int,
    val minElevationM: Int,
    val maxElevationM: Int,
    val maxGradientPct: Double,
    val points: List<GpxPoint>
) {
    fun toCoachSummaryPrompt(): String {
        val distStr = String.format(java.util.Locale.US, "%.1f", totalDistanceKm)
        val gradStr = String.format(java.util.Locale.US, "%.1f", maxGradientPct)
        return "Tolong buatkan strategi pacing, prediksi waktu finish, dan panduan nutrisi/hidrasi untuk rute GPX \"$name\" dengan jarak $distStr km, elevasi gain +${elevationGainM} m, loss -${elevationLossM} m, puncak ${maxElevationM} mdpl, dan gradien maks $gradStr%."
    }
}

object GpxParser {

    fun parseFromUri(context: Context, uri: Uri, displayName: String? = null): Result<GpxRouteData> {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                parseStream(stream, displayName ?: "Rute GPX", uri)
            } ?: Result.failure(IllegalStateException("Tidak dapat membuka file GPX."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseStream(stream: InputStream, fallbackName: String, uri: Uri?): Result<GpxRouteData> {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(stream, null)

        var routeName: String? = null
        val rawLat = ArrayList<Double>()
        val rawLon = ArrayList<Double>()
        val rawEle = ArrayList<Double>()

        var inTrackPoint = false
        var inName = false
        var inEle = false
        var curLat: Double? = null
        var curLon: Double? = null
        var curEle = 0.0

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> when (parser.name.lowercase()) {
                    "trkpt", "rtept" -> {
                        inTrackPoint = true
                        curLat = parser.getAttributeValue(null, "lat")?.toDoubleOrNull()
                        curLon = parser.getAttributeValue(null, "lon")?.toDoubleOrNull()
                        curEle = 0.0
                    }
                    "name" -> if (routeName == null) inName = true
                    "ele" -> if (inTrackPoint) inEle = true
                }
                XmlPullParser.TEXT -> {
                    val txt = parser.text?.trim().orEmpty()
                    if (inName && txt.isNotEmpty() && routeName == null) {
                        routeName = txt
                    } else if (inEle && txt.isNotEmpty()) {
                        curEle = txt.toDoubleOrNull() ?: curEle
                    }
                }
                XmlPullParser.END_TAG -> when (parser.name.lowercase()) {
                    "trkpt", "rtept" -> {
                        if (curLat != null && curLon != null) {
                            rawLat.add(curLat)
                            rawLon.add(curLon)
                            rawEle.add(curEle)
                        }
                        inTrackPoint = false
                        inEle = false
                    }
                    "name" -> inName = false
                    "ele" -> inEle = false
                }
            }
            eventType = parser.next()
        }

        if (rawLat.size < 2) {
            return Result.failure(IllegalArgumentException("File GPX tidak memiliki cukup titik rute."))
        }

        var cumDistKm = 0.0
        var totalGain = 0.0
        var totalLoss = 0.0
        var minEle = rawEle[0]
        var maxEle = rawEle[0]
        var maxGrad = 0.0

        val allPoints = ArrayList<GpxPoint>(rawLat.size)
        allPoints.add(GpxPoint(rawLat[0], rawLon[0], rawEle[0], 0.0, 0.0))

        for (i in 1 until rawLat.size) {
            val segM = haversineMeters(rawLat[i - 1], rawLon[i - 1], rawLat[i], rawLon[i])
            cumDistKm += segM / 1000.0
            val dEle = rawEle[i] - rawEle[i - 1]
            // Threshold kecil 0.8m untuk meredam noise GPS elevasi
            if (dEle > 0.8) totalGain += dEle
            else if (dEle < -0.8) totalLoss += -dEle

            if (rawEle[i] < minEle) minEle = rawEle[i]
            if (rawEle[i] > maxEle) maxEle = rawEle[i]

            val grad = if (segM >= 5.0) ((dEle / segM) * 100.0).coerceIn(-60.0, 60.0) else 0.0
            if (kotlin.math.abs(grad) > kotlin.math.abs(maxGrad)) maxGrad = grad

            allPoints.add(GpxPoint(rawLat[i], rawLon[i], rawEle[i], cumDistKm, grad))
        }

        // Downsample aman untuk performa peta & grafik elevasi (maks ~350 titik)
        val maxRenderPoints = 350
        val step = (allPoints.size / maxRenderPoints).coerceAtLeast(1)
        val sampled = ArrayList<GpxPoint>()
        for (i in allPoints.indices step step) {
            sampled.add(allPoints[i])
        }
        if (sampled.last() != allPoints.last()) sampled.add(allPoints.last())

        val cleanName = (routeName ?: fallbackName).removeSuffix(".gpx").trim()
        return Result.success(
            GpxRouteData(
                name = cleanName.ifBlank { "Rute GPX" },
                fileName = fallbackName,
                sourceUri = uri,
                totalDistanceKm = cumDistKm,
                elevationGainM = totalGain.roundToInt(),
                elevationLossM = totalLoss.roundToInt(),
                minElevationM = minEle.roundToInt(),
                maxElevationM = maxEle.roundToInt(),
                maxGradientPct = kotlin.math.abs(maxGrad),
                points = sampled
            )
        )
    }

    private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
        return r * c
    }
}
