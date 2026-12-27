package com.example.fitnesstracker.data.repository

import com.example.fitnesstracker.data.health.HealthConnectAvailability
import com.example.fitnesstracker.data.health.HealthConnectManager
import com.example.fitnesstracker.data.local.DailyStatsDao
import com.example.fitnesstracker.data.local.DailyStatsEntity
import com.example.fitnesstracker.domain.HeartPointsCalculator
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.Locale

sealed interface SyncResult {
    data class Success(val stats: DailyStatsEntity) : SyncResult
    data object PermissionRequired : SyncResult
    data class Unavailable(val availability: HealthConnectAvailability) : SyncResult
    data class Error(val message: String) : SyncResult
}

class FitnessRepository(
    private val dao: DailyStatsDao,
    val healthConnect: HealthConnectManager,
    private val onSynced: () -> Unit = {}
) {
    fun observeToday(): Flow<DailyStatsEntity?> = dao.observeDay(LocalDate.now().toString())

    fun observeHistory(): Flow<List<DailyStatsEntity>> = dao.observeHistory()

    suspend fun getAllHistory(): List<DailyStatsEntity> = dao.getAllHistory()

    suspend fun buildHistoryCsv(): Pair<Int, String> {
        val rows = dao.getAllHistory()
        val sb = StringBuilder()
        sb.appendLine(
            "date,steps,heart_points_total,heart_points_70_99_spm,heart_points_100_129_spm,heart_points_130_plus_spm"
        )
        for (row in rows) {
            sb.append(row.date).append(',')
            sb.append(row.steps).append(',')
            sb.append(formatCsvDouble(row.heartPoints)).append(',')
            sb.append(formatCsvDouble(row.lightHeartPoints)).append(',')
            sb.append(formatCsvDouble(row.moderateHeartPoints)).append(',')
            sb.appendLine(formatCsvDouble(row.vigorousHeartPoints))
        }
        return rows.size to sb.toString()
    }

    suspend fun syncDate(date: LocalDate = LocalDate.now()): SyncResult {
        val availability = healthConnect.availability()
        if (availability != HealthConnectAvailability.AVAILABLE) {
            return SyncResult.Unavailable(availability)
        }
        return try {
            if (!healthConnect.hasPermissions()) {
                return SyncResult.PermissionRequired
            }

            val steps = healthConnect.readDailySteps(date)
            val intervals = healthConnect.readStepIntervals(date)
            val breakdown = HeartPointsCalculator.calculateBreakdown(intervals)

            val entity = DailyStatsEntity(
                date = date.toString(),
                steps = steps,
                heartPoints = breakdown.total,
                lastSyncedAt = System.currentTimeMillis(),
                lightHeartPoints = breakdown.lightPoints,
                moderateHeartPoints = breakdown.moderatePoints,
                vigorousHeartPoints = breakdown.vigorousPoints
            )
            dao.upsert(entity)
            onSynced()
            SyncResult.Success(entity)
        } catch (e: Exception) {
            SyncResult.Error(e.message ?: "Failed to sync step data")
        }
    }

    private fun formatCsvDouble(value: Double): String =
        String.format(Locale.US, "%.2f", value)
}
