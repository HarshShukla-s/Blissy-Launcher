package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AppIconCache
import com.example.model.AppEntry
import com.example.ui.theme.LocalBlockitPalette

private val MonochromeColorFilter = ColorFilter.colorMatrix(
    ColorMatrix().apply { setToSaturation(0.18f) }
)

private val AccentTintedColorFilter = ColorFilter.colorMatrix(
    ColorMatrix().apply { setToSaturation(0.45f) }
)

/**
 * Clean circular themed app icon matching the soft Blockit palette.
 * Decodes real app icons lazily off the main thread into a bounded LRU cache.
 */
@Composable
fun RoundThemedAppIcon(
    app: AppEntry,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBlockitPalette.current
    val context = LocalContext.current
    var bitmap by remember(app.packageName) {
        mutableStateOf(AppIconCache.getCached(app.packageName))
    }

    LaunchedEffect(app.packageName) {
        if (bitmap == null) {
            bitmap = AppIconCache.loadIcon(context, app.packageName)
        }
    }

    val discColor = when {
        app.isPinned -> palette.heroDark
        app.isInSuitcase -> palette.accentSoft
        else -> palette.cardWhite
    }
    val borderColor = when {
        app.isPinned -> palette.accent
        app.isInSuitcase -> palette.accent.copy(alpha = 0.55f)
        else -> palette.hairline
    }
    val letterColor = if (app.isPinned) palette.heroDarkText else palette.inkPrimary

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(discColor)
            .border(
                width = if (app.isPinned) 2.dp else 1.dp,
                color = borderColor,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = app.displayLabel,
                contentScale = ContentScale.Crop,
                colorFilter = if (app.isPinned) AccentTintedColorFilter else MonochromeColorFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (app.isPinned) 4.dp else 3.dp)
                    .clip(CircleShape),
            )
        } else {
            Text(
                text = app.firstLetter.toString(),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                ),
                color = letterColor,
            )
        }
    }
}
