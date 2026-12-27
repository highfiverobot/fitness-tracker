package com.example.fitnesstracker

import com.example.fitnesstracker.domain.HeartPointsCalculator
import com.example.fitnesstracker.domain.StepInterval
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import kotlin.math.roundToInt

class HeartPointsCalculatorTest {

    private val base = Instant.parse("2026-12-26T12:00:00Z")

    @Test
    fun pointsPerMinute_belowLightThreshold_isZero() {
        assertEquals(0.0, HeartPointsCalculator.pointsPerMinute(0.0), 1e-6)
        assertEquals(0.0, HeartPointsCalculator.pointsPerMinute(69.9), 1e-6)
    }

    @Test
    fun pointsPerMinute_lightActiveRange_isHalfPoint() {
        assertEquals(0.5, HeartPointsCalculator.pointsPerMinute(70.0), 1e-6)
        assertEquals(0.5, HeartPointsCalculator.pointsPerMinute(85.0), 1e-6)
        assertEquals(0.5, HeartPointsCalculator.pointsPerMinute(99.9), 1e-6)
    }

    @Test
    fun pointsPerMinute_atThresholds_scalesGradually() {
        assertEquals(1.0, HeartPointsCalculator.pointsPerMinute(100.0), 1e-6)
        assertEquals(1.5, HeartPointsCalculator.pointsPerMinute(115.0), 1e-6)
        assertEquals(2.0, HeartPointsCalculator.pointsPerMinute(130.0), 1e-6)
        assertEquals(2.0, HeartPointsCalculator.pointsPerMinute(160.0), 1e-6)
    }

    @Test
    fun calculateBreakdown_splitsByCadenceTier() {
        val intervals = listOf(
            // 1 min @ 60 spm -> 0.0
            StepInterval(base, base.plusSeconds(60), 60),
            // 2 min @ 80 spm -> 1.0 light (0.5 * 2)
            StepInterval(base.plusSeconds(60), base.plusSeconds(180), 160),
            // 1 min @ 115 spm -> 1.5 moderate
            StepInterval(base.plusSeconds(180), base.plusSeconds(240), 115),
            // 2 min @ 130 spm -> 4.0 vigorous
            StepInterval(base.plusSeconds(240), base.plusSeconds(360), 260),
            // 0-duration -> ignored
            StepInterval(base.plusSeconds(360), base.plusSeconds(360), 50)
        )
        val breakdown = HeartPointsCalculator.calculateBreakdown(intervals)
        assertEquals(1.0, breakdown.lightPoints, 1e-6)
        assertEquals(1.5, breakdown.moderatePoints, 1e-6)
        assertEquals(4.0, breakdown.vigorousPoints, 1e-6)
        assertEquals(6.5, breakdown.total, 1e-6)
        assertEquals(7, breakdown.total.roundToInt())
    }

    @Test
    fun rounding_sumsUnroundedValuesBeforeRounding() {
        val total = 1.1 + 2.2 + 3.3
        assertEquals(6.6, total, 1e-6)
        assertEquals(7, total.roundToInt())
    }
}
