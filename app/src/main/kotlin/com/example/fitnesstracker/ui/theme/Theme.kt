package com.example.fitnesstracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val PureBlack = Color(0xFF000000)
val SurfaceBlack = Color(0xFF0D0D0D)
val CardBlack = Color(0xFF141414)
val CardBorderGold = Color(0xFF33290F)
val GoldDeep = Color(0xFFB8860B)
val GoldPrimary = Color(0xFFD4AF37)
val GoldBright = Color(0xFFFFE082)
val GoldShine = Color(0xFFFFF6D1)
val GoldMuted = Color(0xFF9E8646)
val GoldError = Color(0xFFFFAB40)

private val BlackGoldColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = PureBlack,
    primaryContainer = Color(0xFF2B220A),
    onPrimaryContainer = GoldBright,
    secondary = GoldDeep,
    onSecondary = PureBlack,
    secondaryContainer = Color(0xFF1F1908),
    onSecondaryContainer = GoldPrimary,
    tertiary = GoldBright,
    onTertiary = PureBlack,
    background = PureBlack,
    onBackground = GoldPrimary,
    surface = SurfaceBlack,
    onSurface = GoldPrimary,
    surfaceVariant = CardBlack,
    onSurfaceVariant = GoldMuted,
    outline = CardBorderGold,
    outlineVariant = Color(0xFF221C0A),
    error = GoldError,
    onError = PureBlack
)

@Composable
fun FitnessTrackerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BlackGoldColorScheme,
        typography = Typography,
        content = content
    )
}
