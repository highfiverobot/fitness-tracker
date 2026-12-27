package com.example.fitnesstracker.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.fitnesstracker.R
import com.example.fitnesstracker.data.local.DailyGoals
import com.example.fitnesstracker.data.local.DailyStatsEntity
import com.example.fitnesstracker.ui.theme.CardBlack
import com.example.fitnesstracker.ui.theme.CardBorderGold
import com.example.fitnesstracker.ui.theme.FitnessTrackerTheme
import com.example.fitnesstracker.ui.theme.GoldBright
import com.example.fitnesstracker.ui.theme.GoldMuted
import com.example.fitnesstracker.ui.theme.GoldPrimary
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val WeekdayLabels = listOf("S", "M", "T", "W", "T", "F", "S")

@Composable
fun CalendarScreen(
    history: List<DailyStatsEntity>,
    goals: DailyGoals,
    modifier: Modifier = Modifier
) {
    val today = remember { LocalDate.now() }
    var displayedMonthKey by rememberSaveable { mutableStateOf(YearMonth.from(today).toString()) }
    val displayedMonth = remember(displayedMonthKey) { YearMonth.parse(displayedMonthKey) }
    val shimmerShift = rememberShimmerShift()

    val statsByDate = remember(history) {
        history.associateBy { runCatching { LocalDate.parse(it.date) }.getOrNull() }
    }

    val monthStats = remember(history, displayedMonth) {
        history.filter {
            runCatching { YearMonth.from(LocalDate.parse(it.date)) == displayedMonth }
                .getOrDefault(false)
        }
    }
    val monthHeartPoints = monthStats.sumOf { it.heartPoints }.roundToInt()
    val monthSteps = monthStats.sumOf { it.steps }
    val numberFormat = NumberFormat.getIntegerInstance()

    val firstOfMonth = displayedMonth.atDay(1)
    val leadingBlanks = firstOfMonth.dayOfWeek.value % 7
    val daysInMonth = displayedMonth.lengthOfMonth()
    val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7
    val rowCount = totalCells / 7

    val monthTitle = displayedMonth.format(
        DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            IconButton(
                onClick = { displayedMonthKey = displayedMonth.minusMonths(1).toString() }
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_chevron_left),
                    contentDescription = "Previous month",
                    tint = GoldPrimary
                )
            }
            Text(
                text = monthTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = GoldBright,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            IconButton(
                onClick = { displayedMonthKey = displayedMonth.plusMonths(1).toString() }
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_chevron_right),
                    contentDescription = "Next month",
                    tint = GoldPrimary
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            for (label in WeekdayLabels) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (row in 0 until rowCount) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (col in 0 until 7) {
                        val cellIndex = row * 7 + col
                        val dayNumber = cellIndex - leadingBlanks + 1
                        if (dayNumber in 1..daysInMonth) {
                            val date = displayedMonth.atDay(dayNumber)
                            val stats = statsByDate[date]
                            CalendarDayCell(
                                dayNumber = dayNumber,
                                stats = stats,
                                goals = goals,
                                isToday = date == today,
                                shimmerShift = shimmerShift,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, CardBorderGold),
            colors = CardDefaults.cardColors(containerColor = CardBlack.copy(alpha = 0.88f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Month Heart Points",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldMuted
                    )
                    Text(
                        text = "$monthHeartPoints",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = GoldBright
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Month Steps",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldMuted
                    )
                    Text(
                        text = numberFormat.format(monthSteps),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = GoldPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    dayNumber: Int,
    stats: DailyStatsEntity?,
    goals: DailyGoals,
    isToday: Boolean,
    shimmerShift: Float,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    val heartPoints = stats?.heartPoints ?: 0.0
    val roundedHp = stats?.heartPoints?.roundToInt()
    val tier = if (stats != null) resolveHeartPointsTier(heartPoints, goals) else GoalTier.NONE

    val bgColor = when (tier) {
        GoalTier.STRETCH -> SilverPrimary.copy(alpha = 0.14f)
        GoalTier.BASE -> GoldPrimary.copy(alpha = 0.14f)
        GoalTier.NONE -> if (stats != null) CardBlack.copy(alpha = 0.72f) else Color(0x33101010)
    }
    val borderColor = when {
        isToday -> GoldBright
        tier == GoalTier.STRETCH -> SilverPrimary.copy(alpha = 0.55f)
        tier == GoalTier.BASE -> GoldPrimary.copy(alpha = 0.55f)
        else -> Color.Transparent
    }

    Column(
        modifier = modifier
            .aspectRatio(0.78f)
            .clip(shape)
            .background(bgColor)
            .border(
                width = if (isToday || tier != GoalTier.NONE) 1.dp else 0.dp,
                color = borderColor,
                shape = shape
            )
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Text(
            text = dayNumber.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = if (isToday) GoldBright else GoldMuted
        )

        Box(
            modifier = Modifier.size(30.dp),
            contentAlignment = Alignment.Center
        ) {
            MiniHeartPointsRing(
                heartPoints = heartPoints,
                goals = goals,
                strokeWidth = 3.dp,
                shimmerShift = shimmerShift,
                modifier = Modifier.fillMaxSize()
            )
            if (roundedHp != null) {
                Text(
                    text = roundedHp.toString(),
                    style = when (tier) {
                        GoalTier.STRETCH -> MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            brush = silverShimmerBrush(shimmerShift)
                        )
                        GoalTier.BASE -> MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            brush = goldShimmerBrush(shimmerShift)
                        )
                        GoalTier.NONE -> MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = GoldPrimary
                        )
                    }
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun CalendarScreenPreview() {
    FitnessTrackerTheme {
        CalendarScreen(
            history = listOf(
                DailyStatsEntity("2026-12-27", 8350, 68.4, 0L),
                DailyStatsEntity("2026-12-26", 11200, 94.2, 0L),
                DailyStatsEntity("2026-12-24", 4200, 28.5, 0L)
            ),
            goals = DailyGoals(
                stepGoal = 6_000L,
                heartPointsGoal = 60.0,
                stretchHeartPointsGoal = 90.0
            )
        )
    }
}
