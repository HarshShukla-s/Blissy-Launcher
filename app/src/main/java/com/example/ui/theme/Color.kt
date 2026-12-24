package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Exact colors sampled from the classic Blockit hardware UI
val BlockitOrange = Color(0xFFF85A3E)
val BlockitOrangeBright = Color(0xFFFF7733)
val BlockitOrangeDeep = Color(0xFFE15634)
val BlockitRedOrange = Color(0xFFE63B2E)

@Immutable
data class BlockitPalette(
    val isDark: Boolean,
    val canvas: Color,
    val cardWhite: Color,
    val blockLight: Color,
    val blockPressed: Color,
    val heroDark: Color,
    val heroDarkPressed: Color,
    val heroDarkText: Color,
    val dockLaunchBg: Color,
    val dockLaunchIcon: Color,
    val hairline: Color,
    val hairlineStrong: Color,
    val tickInactive: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkTertiary: Color,
    val accent: Color,
    val accentBright: Color,
    val accentSoft: Color,
    val onAccent: Color,
)

val LightBlockitPalette = BlockitPalette(
    isDark = false,
    canvas = Color(0xFFF3F3F0),          // Crisp soft Braun off-white body
    cardWhite = Color(0xFFFFFFFF),       // Clean elevated display module
    blockLight = Color(0xFFE1E4E0),      // Signature E1E6E1 matte soft-grey blocks
    blockPressed = Color(0xFFD2D5D0),
    heroDark = Color(0xFF3A3637),        // Warm deep espresso-charcoal featured block
    heroDarkPressed = Color(0xFF282526),
    heroDarkText = Color(0xFFFFFFFF),
    dockLaunchBg = Color(0xFF1A191A),    // Iconic chunky black rounded-square trigger
    dockLaunchIcon = Color(0xFFFFFFFF),
    hairline = Color(0xFFD8DAD6),
    hairlineStrong = Color(0xFFC4C7C2),
    tickInactive = Color(0xFFCDD0CC),
    inkPrimary = Color(0xFF1E1D1E),
    inkSecondary = Color(0xFF6B6968),
    inkTertiary = Color(0xFF9E9C9A),
    accent = BlockitOrange,
    accentBright = BlockitOrangeBright,
    accentSoft = Color(0xFFFDECE8),
    onAccent = Color(0xFFFFFFFF),
)

val DarkBlockitPalette = BlockitPalette(
    isDark = true,
    canvas = Color(0xFF101012),
    cardWhite = Color(0xFF19191C),
    blockLight = Color(0xFF232327),
    blockPressed = Color(0xFF2E2E34),
    heroDark = Color(0xFF3A3637),
    heroDarkPressed = Color(0xFF474244),
    heroDarkText = Color(0xFFFFFFFF),
    dockLaunchBg = BlockitOrange,
    dockLaunchIcon = Color(0xFFFFFFFF),
    hairline = Color(0xFF2D2D32),
    hairlineStrong = Color(0xFF3F3F46),
    tickInactive = Color(0xFF3A3A40),
    inkPrimary = Color(0xFFF4F4F1),
    inkSecondary = Color(0xFF9E9C9A),
    inkTertiary = Color(0xFF666564),
    accent = BlockitOrange,
    accentBright = BlockitOrangeBright,
    accentSoft = Color(0xFF2F1712),
    onAccent = Color(0xFFFFFFFF),
)

val LocalBlockitPalette = staticCompositionLocalOf { LightBlockitPalette }
