package com.example.fitnesstracker.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.example.fitnesstracker.domain.StepInterval
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class HealthConnectAvailability {
    AVAILABLE,
    UPDATE_REQUIRED,
    UNAVAILABLE
}

class HealthConnectManager(private val context: Context) {

    val requiredPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class)
    )

    fun availability(): HealthConnectAvailability =
        when (HealthConnectClient.getSdkStatus(context)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                HealthConnectAvailability.UPDATE_REQUIRED
            else -> HealthConnectAvailability.UNAVAILABLE
        }

    private fun getClient(): HealthConnectClient? =
        if (availability() == HealthConnectAvailability.AVAILABLE) {
            HealthConnectClient.getOrCreate(context)
        } else {
            null
        }

    suspend fun hasPermissions(): Boolean {
        val client = getClient() ?: return false
        return client.permissionController.getGrantedPermissions()
            .containsAll(requiredPermissions)
    }

    suspend fun readDailySteps(
        date: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val client = getClient() ?: return 0L
        val (start, end) = date.toInstantRange(zoneId)
        val response = client.aggregate(
            AggregateRequest(
                metrics = setOf(StepsRecord.COUNT_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(start, end)
            )
        )
        return response[StepsRecord.COUNT_TOTAL] ?: 0L
    }

    suspend fun readStepIntervals(
        date: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
        preferredOriginPackage: String? = null
    ): List<StepInterval> {
        val client = getClient() ?: return emptyList()
        val (start, end) = date.toInstantRange(zoneId)
        val records = mutableListOf<StepsRecord>()
        var pageToken: String? = null

        do {
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = StepsRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(start, end),
                    pageToken = pageToken
                )
            )
            records += response.records
            pageToken = response.pageToken
        } while (pageToken != null)

        if (records.isEmpty()) return emptyList()

        // Avoid double-counting overlapping intervals from multiple apps/devices.
        val chosenOrigin = preferredOriginPackage
            ?: records.groupingBy { it.metadata.dataOrigin.packageName }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key

        return records
            .filter { chosenOrigin == null || it.metadata.dataOrigin.packageName == chosenOrigin }
            .map { StepInterval(it.startTime, it.endTime, it.count) }
    }

    private fun LocalDate.toInstantRange(zoneId: ZoneId): Pair<Instant, Instant> =
        atStartOfDay(zoneId).toInstant() to plusDays(1).atStartOfDay(zoneId).toInstant()
}
