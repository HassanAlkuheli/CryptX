package com.cryptx.cryptx.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.cryptx.cryptx.R

/**
 * A composable that provides a dynamic background with glowing orbs and patterns.
 * Creates a visually rich dark theme with subtle lighting effects.
 */
@Composable
fun PatternBackground(
    modifier: Modifier = Modifier,
    showRandomLines: Boolean = true,
    showGlowEffects: Boolean = true,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier.fillMaxSize()
    ) {
        // 1. Solid Dark Background
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Zinc900)
        )

        // 2. Glow Effects (Canvas with Radial Gradients)
        // Using radial gradients is more performant and reliable than blur modifiers
        if (showGlowEffects) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Top-Right Glow
                val trColor = Primary
                val trCenter = Offset(x = size.width, y = 0f)
                val trRadius = size.maxDimension * 0.7f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            trColor.copy(alpha = 0.3f),
                            trColor.copy(alpha = 0.1f),
                            Color.Transparent
                        ),
                        center = trCenter,
                        radius = trRadius
                    ),
                    radius = trRadius,
                    center = trCenter
                )

                // Bottom-Left Glow
                val blColor = Primary
                val blCenter = Offset(x = 0f, y = size.height)
                val blRadius = size.maxDimension * 0.5f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            blColor.copy(alpha = 0.2f),
                            blColor.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = blCenter,
                        radius = blRadius
                    ),
                    radius = blRadius,
                    center = blCenter
                )
            }
        }

        // 3. Random direction lines pattern overlay
        if (showRandomLines) {
           // Random lines removed
        }

        // 4. Actual content (rendered on top of everything)
        content()
    }
}
