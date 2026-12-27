package com.example.fitnesstracker.domain

import java.time.Duration
import java.time.Instant

data class StepInterval(
    val startTime: Instant,
    val endTime: Instant,
    val steps: Long
)

data class HeartPointsBreakdown(
    val lightPoints: Double = 0.0,     // 70–99 spm (bronze)
    val moderatePoints: Double = 0.0,  // 100–129 spm (silver)
    val vigorousPoints: Double = 0.0   // 130+ spm (gold)
) {
    val total: Double
        get() = lightPoints + moderatePoints + vigorousPoints
}

/**
 * Calculates gradual Google Fit-style Heart Points based on steps-per-minute (spm) cadence:
 * - Below 70 spm: 0.0 points / min
 * - 70 to <100 spm: 0.5 points / min (light / bronze)
 * - 100 to <130 spm: linear ramp from 1.0 to 2.0 points / min (moderate / silver)
 * - 130+ spm: 2.0 points / min (vigorous / gold)
 */
object HeartPointsCalculator {
    const val LIGHT_ACTIVE_SPM = 70.0
    const val MIN_ACTIVE_SPM = 100.0
    const val VIGOROUS_SPM = 130.0

    fun pointsPerMinute(stepsPerMinute: Double): Double = when {
        stepsPerMinute < LIGHT_ACTIVE_SPM -> 0.0
        stepsPerMinute < MIN_ACTIVE_SPM -> 0.5
        stepsPerMinute >= VIGOROUS_SPM -> 2.0
        else -> 1.0 + (stepsPerMinute - MIN_ACTIVE_SPM) / (VIGOROUS_SPM - MIN_ACTIVE_SPM)
    }

    fun calculateInterval(interval: StepInterval): Double =
        calculateIntervalBreakdown(interval).total

    fun calculateIntervalBreakdown(interval: StepInterval): HeartPointsBreakdown {
        if (interval.steps <= 0L) return HeartPointsBreakdown()
        val durationMillis = Duration.between(interval.startTime, interval.endTime).toMillis()
        if (durationMillis <= 0L) return HeartPointsBreakdown()

        val durationMinutes = durationMillis / 60_000.0
        val spm = interval.steps / durationMinutes
        val pts = pointsPerMinute(spm) * durationMinutes

        return when {
            spm < LIGHT_ACTIVE_SPM -> HeartPointsBreakdown()
            spm < MIN_ACTIVE_SPM -> HeartPointsBreakdown(lightPoints = pts)
            spm < VIGOROUS_SPM -> HeartPointsBreakdown(moderatePoints = pts)
            else -> HeartPointsBreakdown(vigorousPoints = pts)
        }
    }

    fun calculateBreakdown(intervals: List<StepInterval>): HeartPointsBreakdown {
        var light = 0.0
        var moderate = 0.0
        var vigorous = 0.0
        for (interval in intervals) {
            val b = calculateIntervalBreakdown(interval)
            light += b.lightPoints
            moderate += b.moderatePoints
            vigorous += b.vigorousPoints
        }
        return HeartPointsBreakdown(
            lightPoints = light,
            moderatePoints = moderate,
            vigorousPoints = vigorous
        )
    }

    fun calculateTotal(intervals: List<StepInterval>): Double =
        calculateBreakdown(intervals).total
}
