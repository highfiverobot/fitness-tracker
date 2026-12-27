package com.example.fitnesstracker.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.fitnesstracker.ui.theme.GoldBright
import com.example.fitnesstracker.ui.theme.GoldMuted
import com.example.fitnesstracker.ui.theme.GoldPrimary
import com.example.fitnesstracker.ui.theme.PureBlack

@Composable
fun BackgroundCropScreen(
    imagePath: String,
    initialScale: Float = 1f,
    initialOffsetXFraction: Float = 0f,
    initialOffsetYFraction: Float = 0f,
    onSave: (scale: Float, offsetXFraction: Float, offsetYFraction: Float) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val imageBitmap = remember(imagePath) { loadSampledImageBitmap(imagePath) }
    var scale by remember(imagePath) { mutableFloatStateOf(initialScale.coerceIn(1f, 5f)) }
    var offsetXFraction by remember(imagePath) { mutableFloatStateOf(initialOffsetXFraction) }
    var offsetYFraction by remember(imagePath) { mutableFloatStateOf(initialOffsetYFraction) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(PureBlack)
            .clipToBounds()
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        val transformState = rememberTransformableState { zoomChange, panChange, _ ->
            val newScale = (scale * zoomChange).coerceIn(1f, 5f)
            scale = newScale
            val maxOffsetX = (newScale - 1f) / 2f
            val maxOffsetY = (newScale - 1f) / 2f
            offsetXFraction = (offsetXFraction + panChange.x / widthPx)
                .coerceIn(-maxOffsetX, maxOffsetX)
            offsetYFraction = (offsetYFraction + panChange.y / heightPx)
                .coerceIn(-maxOffsetY, maxOffsetY)
        }

        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = "Pinch and drag to crop background",
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .transformable(state = transformState)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offsetXFraction * widthPx
                        translationY = offsetYFraction * heightPx
                    }
            )
            // Preview the same scrim opacity used behind the app UI.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
            )
        } else {
            Text(
                text = "Unable to load image",
                color = GoldPrimary,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(Color.Black.copy(alpha = 0.72f))
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Pinch to zoom · Drag to position",
                style = MaterialTheme.typography.bodyMedium,
                color = GoldBright
            )
            Text(
                text = String.format("Zoom %.1f×", scale),
                style = MaterialTheme.typography.labelSmall,
                color = GoldMuted
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel", color = GoldPrimary)
                }
                Button(
                    onClick = { onSave(scale, offsetXFraction, offsetYFraction) },
                    enabled = imageBitmap != null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = PureBlack
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
