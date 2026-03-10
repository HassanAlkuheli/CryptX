package com.cryptx.cryptx.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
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
        // 1. Deep gradient background for richer glass contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            BackgroundDeep,
                            MaterialTheme.colorScheme.background,
                            BackgroundDeep
                        )
                    )
                )
        )

        // 2. Glow Effects only in dark mode
        val isDark = MaterialTheme.colorScheme.background == Zinc900
        if (showGlowEffects && isDark) {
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

                // Center-left subtle cyan accent
                val clColor = Accent
                val clCenter = Offset(x = size.width * 0.15f, y = size.height * 0.5f)
                val clRadius = size.maxDimension * 0.35f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            clColor.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        center = clCenter,
                        radius = clRadius
                    ),
                    radius = clRadius,
                    center = clCenter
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
