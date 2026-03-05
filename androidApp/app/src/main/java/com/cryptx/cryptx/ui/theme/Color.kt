package com.cryptx.cryptx.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Primary Colors - Emerald green
val Primary = Color(0xFF10B981)        // Emerald-500
val PrimaryVariant = Color(0xFF059669) // Emerald-600 darker
val PrimaryLight = Color(0xFF34D399)   // Emerald-400 lighter

// Secondary (accent / highlights)
val Secondary = Color(0xFFFFD93D)      // Gold/Yellow accent
val Accent = Color(0xFF00D9FF)         // Cyan accent for highlights
val AccentPink = Color(0xFF34D399)     // Emerald accent for glows (lighter)
val AccentPurple = Color(0xFF059669)   // Emerald accent (darker)

// Background - Zinc gray
val Zinc900 = Color(0xFF18181B)        // Zinc-900 background (darkest)
val Zinc700 = Color(0xFF3F3F46)        // Zinc-700 for surfaces
val Background = Zinc900               // Background (dark 900)
val Surface = Zinc700                  // Card surface - zinc 700
val SurfaceVariant = Color(0xFF52525B) // Alternative surface zinc
val SurfaceCard = Zinc700              // Card background zinc 700

// Glow colors for background effects
val GlowPrimary = Primary

// Text Colors
val OnPrimary = Color.White
val OnBackground = Color.White
val OnSurface = Color.White
val TextPrimary = Color.White          // Primary text color
val TextSecondary = Color(0xFFB0B0B0)  // Muted text
val TextMuted = Color(0xFF6B7280)      // More muted

// Status Colors
val Error = Color(0xFFEF4444)          // Red for errors
val Success = Color(0xFF10B981)        // Green for success/positive
val Warning = Color(0xFFF59E0B)        // Orange warning

// Balance Card - Dark gradient matching design
val BalanceCardBackground = SurfaceCard
val BalanceCardGradient = Brush.verticalGradient(
    colors = listOf(
        SurfaceCard,
        Color(0xFF0F0F13)
    )
)

// Crypto card gradients
val BitcoinCardGradient = Brush.linearGradient(
    colors = listOf(SurfaceCard, Color(0xFF2A2A30))
)
val EthereumCardGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF2A2A30), SurfaceCard)
)

// Nav bar
val NavBackground = Background
val NavItemSelected = Primary
val NavItemUnselected = Color(0xFF6B7280)