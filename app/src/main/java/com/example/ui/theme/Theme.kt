package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

private fun BlockitPalette.toMaterialColorScheme() = if (isDark) {
    darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accentSoft,
        onPrimaryContainer = accentBright,
        secondary = inkPrimary,
        onSecondary = canvas,
        background = canvas,
        onBackground = inkPrimary,
        surface = cardWhite,
        onSurface = inkPrimary,
        surfaceVariant = blockLight,
        onSurfaceVariant = inkSecondary,
        outline = hairlineStrong,
        outlineVariant = hairline,
    )
} else {
    lightColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accentSoft,
        onPrimaryContainer = accent,
        secondary = heroDark,
        onSecondary = heroDarkText,
        background = canvas,
        onBackground = inkPrimary,
        surface = cardWhite,
        onSurface = inkPrimary,
        surfaceVariant = blockLight,
        onSurfaceVariant = inkSecondary,
        outline = hairlineStrong,
        outlineVariant = hairline,
    )
}

private val StillClassicShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun StillTheme(
    darkMode: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = if (darkMode) DarkBlockitPalette else LightBlockitPalette
    CompositionLocalProvider(LocalBlockitPalette provides palette) {
        MaterialTheme(
            colorScheme = palette.toMaterialColorScheme(),
            typography = StillTypography,
            shapes = StillClassicShapes,
            content = content,
        )
    }
}
