package com.cryptx.cryptx.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cryptx.cryptx.ui.theme.*

/**
 * A glassmorphism card with translucent fill and gradient border.
 *
 * @param modifier Modifier for the card.
 * @param shape Corner shape (default 20dp rounded).
 * @param borderWidth Border thickness.
 * @param fillColor Translucent fill behind content.
 * @param borderColors Gradient stops for the border stroke.
 * @param content Composable content drawn inside the card.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    borderWidth: Dp = 1.dp,
    fillColor: Color = GlassSurface,
    borderColors: List<Color> = listOf(GlassBorder, GlassBorderLight),
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(fillColor)
            .border(
                width = borderWidth,
                brush = Brush.linearGradient(borderColors),
                shape = shape
            ),
        content = content
    )
}

/** Glass card with an emerald accent glow on the border. */
@Composable
fun GlassCardAccent(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    content: @Composable BoxScope.() -> Unit
) {
    GlassCard(
        modifier = modifier,
        shape = shape,
        borderWidth = 1.5.dp,
        borderColors = listOf(
            Primary.copy(alpha = 0.5f),
            GlassBorder,
            Primary.copy(alpha = 0.15f)
        ),
        content = content
    )
}
