package com.example.fitnesstracker.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.fitnesstracker.data.local.DailyGoals
import com.example.fitnesstracker.ui.theme.CardBlack
import com.example.fitnesstracker.ui.theme.CardBorderGold
import com.example.fitnesstracker.ui.theme.FitnessTrackerTheme
import com.example.fitnesstracker.ui.theme.GoldBright
import com.example.fitnesstracker.ui.theme.GoldMuted
import com.example.fitnesstracker.ui.theme.GoldPrimary
import com.example.fitnesstracker.ui.theme.PureBlack
import java.util.Locale

@Composable
fun SettingsScreen(
    goals: DailyGoals,
    hasCustomBackground: Boolean,
    onSaveGoals: (stepGoal: Long, heartPointsGoal: Double, stretchHeartPointsGoal: Double?) -> Unit,
    onChooseBackground: () -> Unit,
    onAdjustBackground: () -> Unit,
    onClearBackground: () -> Unit,
    onExportHistory: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier
) {
    var stepGoalText by rememberSaveable(goals.stepGoal) {
        mutableStateOf(goals.stepGoal.toString())
    }
    var heartPointsGoalText by rememberSaveable(goals.heartPointsGoal) {
        mutableStateOf(formatNumber(goals.heartPointsGoal))
    }
    var stretchGoalText by rememberSaveable(goals.stretchHeartPointsGoal) {
        mutableStateOf(goals.stretchHeartPointsGoal?.let(::formatNumber).orEmpty())
    }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = GoldBright,
        unfocusedBorderColor = CardBorderGold,
        focusedTextColor = GoldBright,
        unfocusedTextColor = GoldPrimary,
        focusedLabelColor = GoldBright,
        unfocusedLabelColor = GoldMuted,
        cursorColor = GoldBright
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = GoldPrimary
        )

        Text(
            text = "Daily Goals",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = GoldPrimary
        )

        OutlinedTextField(
            value = stepGoalText,
            onValueChange = {
                stepGoalText = it.filter(Char::isDigit)
                errorMessage = null
            },
            label = { Text("Daily Step Goal") },
            singleLine = true,
            colors = fieldColors,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = heartPointsGoalText,
            onValueChange = { value ->
                heartPointsGoalText = value.filter { it.isDigit() || it == '.' }
                errorMessage = null
            },
            label = { Text("Daily Heart Points Goal (Gold)") },
            singleLine = true,
            colors = fieldColors,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = stretchGoalText,
            onValueChange = { value ->
                stretchGoalText = value.filter { it.isDigit() || it == '.' }
                errorMessage = null
            },
            label = { Text("Stretch Heart Points Goal (Silver, optional)") },
            singleLine = true,
            colors = fieldColors,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )

        errorMessage?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        Button(
            onClick = {
                val parsedSteps = stepGoalText.toLongOrNull()
                val parsedPoints = heartPointsGoalText.toDoubleOrNull()
                val parsedStretch = if (stretchGoalText.isBlank()) {
                    null
                } else {
                    stretchGoalText.toDoubleOrNull()
                }
                when {
                    parsedSteps == null || parsedSteps <= 0L ->
                        errorMessage = "Enter a step goal greater than 0."
                    parsedPoints == null || parsedPoints <= 0.0 ->
                        errorMessage = "Enter a Heart Points goal greater than 0."
                    stretchGoalText.isNotBlank() && (parsedStretch == null || parsedStretch <= 0.0) ->
                        errorMessage = "Enter a Stretch Goal greater than 0, or leave it blank."
                    else -> {
                        onSaveGoals(parsedSteps, parsedPoints, parsedStretch)
                        onSaved()
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = GoldPrimary,
                contentColor = PureBlack
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save Goals", fontWeight = FontWeight.SemiBold)
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, CardBorderGold),
            colors = CardDefaults.cardColors(containerColor = CardBlack.copy(alpha = 0.88f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Background Image",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = GoldBright
                )
                Button(
                    onClick = onChooseBackground,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = PureBlack
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (hasCustomBackground) "Change Image" else "Choose Image",
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (hasCustomBackground) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onAdjustBackground,
                            border = BorderStroke(1.dp, CardBorderGold),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Adjust Crop", color = GoldPrimary)
                        }
                        OutlinedButton(
                            onClick = onClearBackground,
                            border = BorderStroke(1.dp, CardBorderGold),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Clear", color = GoldMuted)
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, CardBorderGold),
            colors = CardDefaults.cardColors(containerColor = CardBlack.copy(alpha = 0.88f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Data",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = GoldBright
                )
                Text(
                    text = "Export daily steps, total Heart Points, and points per cadence tier as CSV.",
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldMuted
                )
                OutlinedButton(
                    onClick = onExportHistory,
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Export History (CSV)", color = GoldPrimary, fontWeight = FontWeight.Medium)
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, CardBorderGold),
            colors = CardDefaults.cardColors(containerColor = CardBlack.copy(alpha = 0.88f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Heart Points Formula",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = GoldBright
                )
                FormulaRow("Below 70 spm", "0.0 pts / min", null)
                FormulaRow("70–99 spm", "0.5 pts / min", BronzeColor)
                FormulaRow("100–129 spm", "1.0 → 2.0 pts / min", SilverPrimary)
                FormulaRow("130+ spm", "2.0 pts / min", GoldBright)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Between 100 and 130 steps/min, points scale linearly: " +
                        "1.0 + (spm − 100) / 30. Full precision is summed before rounding totals.",
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldMuted
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

private fun formatNumber(value: Double): String =
    if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        String.format(Locale.getDefault(), "%.1f", value)
    }

@Composable
private fun FormulaRow(cadence: String, points: String, dotColor: Color?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(dotColor, CircleShape)
                )
            }
            Text(
                text = cadence,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = GoldPrimary
            )
        }
        Text(
            text = points,
            style = MaterialTheme.typography.bodyMedium,
            color = GoldMuted
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun SettingsScreenPreview() {
    FitnessTrackerTheme {
        SettingsScreen(
            goals = DailyGoals(
                stepGoal = 6_000L,
                heartPointsGoal = 60.0,
                stretchHeartPointsGoal = 90.0
            ),
            hasCustomBackground = true,
            onSaveGoals = { _, _, _ -> },
            onChooseBackground = {},
            onAdjustBackground = {},
            onClearBackground = {},
            onExportHistory = {},
            onSaved = {}
        )
    }
}
