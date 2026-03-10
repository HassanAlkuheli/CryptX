package com.cryptx.cryptx.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Primary Colors - Emerald green
val Primary = Color(0xFF10B981)        // Emerald-500
val PrimaryVariant = Color(0xFF059669) // Emerald-600 darker
val PrimaryLight = Color(0xFF34D399)   // Emerald-400 lighter
val PrimaryDark = Color(0xFF047857)    // Emerald-700

// Secondary (accent / highlights)
val Secondary = Color(0xFFFFD93D)      // Gold/Yellow accent
val Accent = Color(0xFF00D9FF)         // Cyan accent for highlights

// Background - Zinc gray
val Zinc900 = Color(0xFF18181B)        // Zinc-900 background (darkest)
val Zinc850 = Color(0xFF1F1F23)        // Between 900 and 800
val Zinc800 = Color(0xFF27272A)        // Zinc-800
val Zinc700 = Color(0xFF3F3F46)        // Zinc-700 for surfaces
val Background = Zinc900               // Background (dark 900)
val Surface = Zinc800                  // Card surface - zinc 800 (slightly lighter)
val SurfaceVariant = Color(0xFF52525B) // Alternative surface zinc
val SurfaceCard = Zinc850              // Card background (subtle lift from bg)

// Glow colors for background effects
val GlowPrimary = Primary

// Text Colors
val OnPrimary = Color.White
val OnBackground = Color.White
val OnSurface = Color.White
val TextPrimary = Color.White          // Primary text color
val TextSecondary = Color(0xFFA1A1AA)  // Zinc-400 — muted text
val TextMuted = Color(0xFF71717A)      // Zinc-500 — more muted

// Status Colors
val Error = Color(0xFFEF4444)          // Red for errors
val Success = Color(0xFF22C55E)        // Green-500 — distinct from primary
val Warning = Color(0xFFF59E0B)        // Orange warning
val Positive = Success                 // Alias for price up
val Negative = Error                   // Alias for price down

// Balance Card gradient
val BalanceCardGradientStart = Color(0xFF064E3B) // Emerald-900
val BalanceCardGradientEnd = Color(0xFF18181B)   // Zinc-900

val BalanceCardBackground = SurfaceCard
val BalanceCardGradient = Brush.linearGradient(
    colors = listOf(BalanceCardGradientStart, BalanceCardGradientEnd)
)

// Crypto brand colors
val BitcoinColor = Color(0xFFF7931A)
val EthereumColor = Color(0xFF627EEA)
val SolanaColor = Color(0xFF9945FF)
val PolygonColor = Color(0xFF8247E5)
val BnbColor = Color(0xFFF3BA2F)
val UsdtColor = Color(0xFF26A17B)
val UsdcColor = Color(0xFF2775CA)
val DaiColor = Color(0xFFF5AC37)

// Glassmorphism
val GlassSurface = Color.White.copy(alpha = 0.06f)
val GlassBorder = Color.White.copy(alpha = 0.12f)
val GlassBorderLight = Color.White.copy(alpha = 0.08f)
val GlassHighlight = Color.White.copy(alpha = 0.15f)
val BackgroundDeep = Color(0xFF0A0A0F)         // Deeper dark for richer glass contrast

// Nav bar
val NavBackground = Background
val NavItemSelected = Primary
val NavItemUnselected = Color(0xFF71717A)