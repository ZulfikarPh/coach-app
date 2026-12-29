package com.zulfikar.coachapp.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToLong

data class HealthSummary(
    val syncDate: String,
    val steps: Int?,
    val sleepHours: Double?,
    val restingHr: Int?,
    val errors: List<String> = emptyList()
)

sealed interface HealthConnectAvailability {
    data object Available : HealthConnectAvailability
    data class Unavailable(val message: String) : HealthConnectAvailability
}

class HealthConnectManager(private val context: Context) {

    val readStepsPermission: String = HealthPermission.getReadPermission(StepsRecord::class)
    val readSleepPermission: String = HealthPermission.getReadPermission(SleepSessionRecord::class)
    val readRhrPermission: String = HealthPermission.getReadPermission(RestingHeartRateRecord::class)

    val requiredPermissions: Set<String> = setOf(
        readStepsPermission,
        readSleepPermission,
        readRhrPermission
    )

    fun checkAvailability(): HealthConnectAvailability {
        return when (HealthConnectClient.getSdkStatus(context)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.Available
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> {
                HealthConnectAvailability.Unavailable(
                    "Health Connect perlu diperbarui melalui Google Play Store."
                )
            }
            else -> {
                HealthConnectAvailability.Unavailable(
                    "Health Connect tidak tersedia di perangkat ini."
                )
            }
        }
    }

    private fun getClient(): HealthConnectClient = HealthConnectClient.getOrCreate(context)

    suspend fun getGrantedPermissions(): Set<String> {
        if (checkAvailability() !is HealthConnectAvailability.Available) return emptySet()
        return getClient().permissionController.getGrantedPermissions()
    }

    suspend fun hasAnyPermission(): Boolean {
        val granted = getGrantedPermissions()
        return requiredPermissions.any { it in granted }
    }

    suspend fun hasAllPermissions(): Boolean {
        return getGrantedPermissions().containsAll(requiredPermissions)
    }

    suspend fun readTodaySummary(date: LocalDate = LocalDate.now()): HealthSummary {
        val client = getClient()
        val granted = client.permissionController.getGrantedPermissions()
        val zone = ZoneId.systemDefault()
        val startOfDay = date.atStartOfDay(zone).toInstant()
        val now = Instant.now()
        val endTime = if (now.isAfter(startOfDay)) now else startOfDay.plusSeconds(1)
        val errors = mutableListOf<String>()

        // 1. Steps today (00:00 local -> Instant.now())
        val stepsTotal = if (readStepsPermission in granted) {
            try {
                val response = client.aggregate(
                    AggregateRequest(
                        metrics = setOf(StepsRecord.COUNT_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(startOfDay, endTime)
                    )
                )
                response[StepsRecord.COUNT_TOTAL]?.toInt()
            } catch (e: Exception) {
                errors.add("Steps: ${e.message ?: e.javaClass.simpleName}")
                null
            }
        } else {
            errors.add("Izin READ_STEPS belum diberikan")
            null
        }

        // 2. Sleep sessions (previous day 18:00 local -> Instant.now())
        val sleepWindowStart = date.minusDays(1).atTime(18, 0).atZone(zone).toInstant()
        val sleepHours = if (readSleepPermission in granted) {
            try {
                val sleepResp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = SleepSessionRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(sleepWindowStart, endTime)
                    )
                )
                val totalMinutes = sleepResp.records.sumOf { session ->
                    Duration.between(session.startTime, session.endTime).toMinutes().coerceAtLeast(0L)
                }
                if (totalMinutes > 0L) {
                    ((totalMinutes / 60.0) * 10.0).roundToLong() / 10.0
                } else {
                    null
                }
            } catch (e: Exception) {
                errors.add("Sleep: ${e.message ?: e.javaClass.simpleName}")
                null
            }
        } else {
            errors.add("Izin READ_SLEEP belum diberikan")
            null
        }

        // 3. Latest resting heart rate today (00:00 local -> Instant.now())
        val restingHr = if (readRhrPermission in granted) {
            try {
                val rhrResp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = RestingHeartRateRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(startOfDay, endTime)
                    )
                )
                rhrResp.records.maxByOrNull { it.time }?.beatsPerMinute?.toInt()
            } catch (e: Exception) {
                errors.add("Resting HR: ${e.message ?: e.javaClass.simpleName}")
                null
            }
        } else {
            errors.add("Izin READ_RESTING_HEART_RATE belum diberikan")
            null
        }

        return HealthSummary(
            syncDate = date.toString(),
            steps = stepsTotal,
            sleepHours = sleepHours,
            restingHr = restingHr,
            errors = errors
        )
    }
}
