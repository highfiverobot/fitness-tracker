package com.example.fitnesstracker.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.fitnesstracker.data.local.DailyGoals
import com.example.fitnesstracker.ui.theme.GoldBright
import com.example.fitnesstracker.ui.theme.GoldDeep
import com.example.fitnesstracker.ui.theme.GoldPrimary
import com.example.fitnesstracker.ui.theme.GoldShine

val BronzeColor = Color(0xFFCD7F32)
val SilverDeep = Color(0xFF8E969E)
val SilverPrimary = Color(0xFFC8CED4)
val SilverBright = Color(0xFFE6ECF2)
val SilverShine = Color(0xFFFFFFFF)

private val RingTrackOuter = Color(0x66302916)
private val RingTrackInner = Color(0x66241E0F)

enum class GoalTier {
    NONE,
    BASE,
    STRETCH
}

fun resolveHeartPointsTier(heartPoints: Double, goals: DailyGoals): GoalTier {
    val stretch = goals.stretchHeartPointsGoal
    return when {
        stretch != null && stretch > 0.0 && heartPoints >= stretch -> GoalTier.STRETCH
        heartPoints >= goals.heartPointsGoal -> GoalTier.BASE
        else -> GoalTier.NONE
    }
}

@Composable
fun rememberShimmerShift(): Float {
    val transition = rememberInfiniteTransition(label = "metallic_shimmer")
    val shift by transition.animateFloat(
        initialValue = -220f,
        targetValue = 520f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_shift"
    )
    return shift
}

fun goldShimmerBrush(shimmerShift: Float): Brush = Brush.linearGradient(
    colors = listOf(GoldDeep, GoldPrimary, GoldShine, GoldBright, GoldDeep),
    start = Offset(shimmerShift, 0f),
    end = Offset(shimmerShift + 260f, 120f)
)

fun silverShimmerBrush(shimmerShift: Float): Brush = Brush.linearGradient(
    colors = listOf(SilverDeep, SilverPrimary, SilverShine, SilverBright, SilverDeep),
    start = Offset(shimmerShift, 0f),
    end = Offset(shimmerShift + 260f, 120f)
)

@Composable
fun ConcentricActivityRings(
    steps: Long,
    goals: DailyGoals,
    lightHp: Double,
    moderateHp: Double,
    vigorousHp: Double,
    totalHp: Double,
    shimmerShift: Float,
    modifier: Modifier = Modifier
) {
    val safeHpGoal = goals.heartPointsGoal.coerceAtLeast(1.0)
    val safeStepGoal = goals.stepGoal.coerceAtLeast(1L).toFloat()
    val hpTier = resolveHeartPointsTier(totalHp, goals)

    // Fallback: if legacy row has totalHp > 0 with empty breakdown, show it in gold.
    val hasBreakdown = (lightHp + moderateHp + vigorousHp) > 0.0
    val effLight = if (hasBreakdown) lightHp else 0.0
    val effModerate = if (hasBreakdown) moderateHp else 0.0
    val effVigorous = if (hasBreakdown) vigorousHp else totalHp

    Canvas(modifier = modifier) {
        val strokePx = 22.dp.toPx()
        val gapPx = 8.dp.toPx()

        val outerDiameter = size.minDimension - strokePx
        val outerTopLeft = Offset(
            (size.width - outerDiameter) / 2f,
            (size.height - outerDiameter) / 2f
        )
        val outerSize = Size(outerDiameter, outerDiameter)
        val strokeStyle = Stroke(width = strokePx, cap = StrokeCap.Butt)

        // Outer track (Heart Points)
        drawArc(
            color = RingTrackOuter,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = outerTopLeft,
            size = outerSize,
            style = strokeStyle
        )

        when (hpTier) {
            GoalTier.STRETCH -> {
                drawArc(
                    brush = silverShimmerBrush(shimmerShift),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = outerTopLeft,
                    size = outerSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
            GoalTier.BASE -> {
                drawArc(
                    brush = goldShimmerBrush(shimmerShift),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = outerTopLeft,
                    size = outerSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
            GoalTier.NONE -> {
                var startAngle = -90f
                var remainingSweep = 360f
                val segments = listOf(
                    effLight to BronzeColor,
                    effModerate to SilverPrimary,
                    effVigorous to GoldBright
                )
                for ((points, color) in segments) {
                    if (points <= 0.0 || remainingSweep <= 0f) continue
                    val rawSweep = ((points / safeHpGoal) * 360.0).toFloat()
                    val sweep = rawSweep.coerceAtMost(remainingSweep)
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = outerTopLeft,
                        size = outerSize,
                        style = strokeStyle
                    )
                    startAngle += sweep
                    remainingSweep -= sweep
                }
            }
        }

        // Inner track & ring (Steps)
        val innerDiameter = outerDiameter - (strokePx * 2f) - (gapPx * 2f)
        if (innerDiameter > 0f) {
            val innerTopLeft = Offset(
                (size.width - innerDiameter) / 2f,
                (size.height - innerDiameter) / 2f
            )
            val innerSize = Size(innerDiameter, innerDiameter)
            val innerStroke = Stroke(width = strokePx, cap = StrokeCap.Round)

            drawArc(
                color = RingTrackInner,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = innerTopLeft,
                size = innerSize,
                style = innerStroke
            )

            val stepSweep = ((steps.toFloat() / safeStepGoal) * 360f).coerceIn(0f, 360f)
            if (stepSweep > 0f) {
                if (steps >= goals.stepGoal) {
                    drawArc(
                        brush = goldShimmerBrush(shimmerShift),
                        startAngle = -90f,
                        sweepAngle = stepSweep,
                        useCenter = false,
                        topLeft = innerTopLeft,
                        size = innerSize,
                        style = innerStroke
                    )
                } else {
                    drawArc(
                        color = GoldPrimary,
                        startAngle = -90f,
                        sweepAngle = stepSweep,
                        useCenter = false,
                        topLeft = innerTopLeft,
                        size = innerSize,
                        style = innerStroke
                    )
                }
            }
        }
    }
}

@Composable
fun MiniHeartPointsRing(
    heartPoints: Double,
    goals: DailyGoals,
    strokeWidth: Dp = 4.dp,
    shimmerShift: Float = 0f,
    modifier: Modifier = Modifier
) {
    val tier = resolveHeartPointsTier(heartPoints, goals)
    val safeGoal = goals.heartPointsGoal.coerceAtLeast(1.0)
    val sweep = ((heartPoints / safeGoal) * 360.0).toFloat().coerceIn(0f, 360f)

    Canvas(modifier = modifier) {
        val strokePx = strokeWidth.toPx()
        val diameter = size.minDimension - strokePx
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        val arcSize = Size(diameter, diameter)
        val style = Stroke(width = strokePx, cap = StrokeCap.Round)

        drawArc(
            color = RingTrackOuter,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = style
        )

        if (sweep > 0f) {
            when (tier) {
                GoalTier.STRETCH -> drawArc(
                    brush = silverShimmerBrush(shimmerShift),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = style
                )
                GoalTier.BASE -> drawArc(
                    brush = goldShimmerBrush(shimmerShift),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = style
                )
                GoalTier.NONE -> drawArc(
                    color = GoldPrimary,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = style
                )
            }
        }
    }
}
