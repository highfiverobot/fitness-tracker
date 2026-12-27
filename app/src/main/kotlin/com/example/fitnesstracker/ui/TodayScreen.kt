package com.example.fitnesstracker.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.fitnesstracker.data.local.DailyGoals
import com.example.fitnesstracker.data.local.DailyStatsEntity
import com.example.fitnesstracker.ui.theme.CardBlack
import com.example.fitnesstracker.ui.theme.CardBorderGold
import com.example.fitnesstracker.ui.theme.FitnessTrackerTheme
import com.example.fitnesstracker.ui.theme.GoldBright
import com.example.fitnesstracker.ui.theme.GoldMuted
import com.example.fitnesstracker.ui.theme.GoldPrimary
import com.example.fitnesstracker.ui.theme.PureBlack
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    uiState: FitnessUiState,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val numberFormat = NumberFormat.getIntegerInstance()
    val today = uiState.today
    val steps = today?.steps ?: 0L
    val heartPoints = today?.heartPoints ?: 0.0
    val roundedHp = heartPoints.roundToInt()
    val stepsComplete = steps >= uiState.goals.stepGoal
    val hpTier = resolveHeartPointsTier(heartPoints, uiState.goals)
    val shimmerShift = rememberShimmerShift()

    val recentHistory = uiState.history.take(7)
    val pullState = rememberPullToRefreshState()

    PullToRefreshBox(
        isRefreshing = uiState.isSyncing,
        onRefresh = onRefresh,
        state = pullState,
        modifier = modifier.fillMaxSize(),
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullState,
                isRefreshing = uiState.isSyncing,
                modifier = Modifier.align(Alignment.TopCenter),
                containerColor = CardBlack,
                color = GoldPrimary
            )
        }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    ConcentricActivityRings(
                        steps = steps,
                        goals = uiState.goals,
                        lightHp = today?.lightHeartPoints ?: 0.0,
                        moderateHp = today?.moderateHeartPoints ?: 0.0,
                        vigorousHp = today?.vigorousHeartPoints ?: 0.0,
                        totalHp = heartPoints,
                        shimmerShift = shimmerShift,
                        modifier = Modifier.size(230.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = numberFormat.format(steps),
                            style = if (stepsComplete) {
                                MaterialTheme.typography.displaySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    brush = goldShimmerBrush(shimmerShift)
                                )
                            } else {
                                MaterialTheme.typography.displaySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = GoldPrimary
                                )
                            },
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = roundedHp.toString(),
                            style = when (hpTier) {
                                GoalTier.STRETCH -> MaterialTheme.typography.displaySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    brush = silverShimmerBrush(shimmerShift)
                                )
                                GoalTier.BASE -> MaterialTheme.typography.displaySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    brush = goldShimmerBrush(shimmerShift)
                                )
                                GoalTier.NONE -> MaterialTheme.typography.displaySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = GoldPrimary
                                )
                            },
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            items(recentHistory, key = { it.date }) { item ->
                HistoryRowCard(
                    item = item,
                    goals = uiState.goals,
                    numberFormat = numberFormat,
                    shimmerShift = shimmerShift,
                    onClick = {
                        val copyText = "${item.heartPoints.roundToInt()}, ${item.steps}"
                        copyToClipboard(context, copyText)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        Toast.makeText(context, "Copied: $copyText", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }
}

@Composable
private fun HistoryRowCard(
    item: DailyStatsEntity,
    goals: DailyGoals,
    numberFormat: NumberFormat,
    shimmerShift: Float,
    onClick: () -> Unit
) {
    val tier = resolveHeartPointsTier(item.heartPoints, goals)
    val roundedHp = item.heartPoints.roundToInt()

    val borderColor = when (tier) {
        GoalTier.STRETCH -> SilverPrimary.copy(alpha = 0.75f)
        GoalTier.BASE -> GoldPrimary.copy(alpha = 0.65f)
        GoalTier.NONE -> CardBorderGold
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(width = 1.dp, color = borderColor),
        colors = CardDefaults.cardColors(containerColor = CardBlack.copy(alpha = 0.85f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MiniHeartPointsRing(
                heartPoints = item.heartPoints,
                goals = goals,
                strokeWidth = 4.dp,
                shimmerShift = shimmerShift,
                modifier = Modifier.size(34.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = formatFriendlyDate(item.date),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = when (tier) {
                        GoalTier.STRETCH -> SilverBright
                        GoalTier.BASE -> GoldBright
                        GoalTier.NONE -> GoldPrimary
                    }
                )
                Text(
                    text = "${numberFormat.format(item.steps)} steps",
                    style = MaterialTheme.typography.bodyMedium,
                    color = GoldMuted
                )
            }

            Text(
                text = "$roundedHp HP",
                style = when (tier) {
                    GoalTier.STRETCH -> MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        brush = silverShimmerBrush(shimmerShift)
                    )
                    GoalTier.BASE -> MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        brush = goldShimmerBrush(shimmerShift)
                    )
                    GoalTier.NONE -> MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = GoldPrimary
                    )
                }
            )
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Daily fitness stats", text))
}

private fun formatFriendlyDate(isoDate: String): String = runCatching {
    val date = LocalDate.parse(isoDate)
    val today = LocalDate.now()
    when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> {
            val pattern = if (date.year == today.year) "EEE, MMM d" else "MMM d, yyyy"
            date.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
        }
    }
}.getOrDefault(isoDate)

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun TodayScreenPreview() {
    FitnessTrackerTheme {
        TodayScreen(
            uiState = FitnessUiState(
                today = DailyStatsEntity(
                    date = "2026-12-27",
                    steps = 8350,
                    heartPoints = 68.4,
                    lastSyncedAt = 0L,
                    lightHeartPoints = 14.2,
                    moderateHeartPoints = 24.1,
                    vigorousHeartPoints = 30.1
                ),
                history = listOf(
                    DailyStatsEntity("2026-12-27", 8350, 68.4, 0L),
                    DailyStatsEntity("2026-12-26", 11200, 92.6, 0L),
                    DailyStatsEntity("2026-12-25", 4200, 28.5, 0L)
                ),
                goals = DailyGoals(
                    stepGoal = 6_000L,
                    heartPointsGoal = 60.0,
                    stretchHeartPointsGoal = 90.0
                ),
                hasPermissions = true
            ),
            onRefresh = {}
        )
    }
}
