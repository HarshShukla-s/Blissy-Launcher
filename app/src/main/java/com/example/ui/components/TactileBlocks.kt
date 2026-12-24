package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.audio.LocalSoundEngine
import com.example.ui.theme.LocalBlockitPalette
import kotlin.math.abs
import kotlin.math.roundToInt

enum class BlockSound {
    CLICK,
    OPEN,
    BACK,
    NONE,
}

/**
 * Silky-smooth classic Blockit soft rounded tactile block with spring scale press,
 * subtle color shift, haptic detent, and zero-latency mechanical PCM click sound.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SoftBlockButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    backgroundColor: Color? = null,
    pressedColor: Color? = null,
    borderColor: Color? = null,
    cornerRadius: Dp = 20.dp,
    sound: BlockSound = BlockSound.CLICK,
    enabled: Boolean = true,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalBlockitPalette.current
    val soundEngine = LocalSoundEngine.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "softBlockScale",
    )

    val baseBg = backgroundColor ?: palette.blockLight
    val activeBg = pressedColor ?: palette.blockPressed
    val fill by animateColorAsState(
        targetValue = if (isPressed && enabled) activeBg else baseBg,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "softBlockFill",
    )

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(fill)
            .then(
                if (borderColor != null) {
                    Modifier.border(1.dp, borderColor, shape)
                } else {
                    Modifier
                }
            )
            .combinedClickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    when (sound) {
                        BlockSound.CLICK -> soundEngine?.playClick()
                        BlockSound.OPEN -> soundEngine?.playOpen()
                        BlockSound.BACK -> soundEngine?.playBack()
                        BlockSound.NONE -> Unit
                    }
                    onClick()
                },
                onLongClick = if (onLongClick != null) {
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        soundEngine?.playClick()
                        onLongClick()
                    }
                } else null,
            ),
        contentAlignment = contentAlignment,
        content = content,
    )
}

/**
 * Iconic pointed coral-orange tag badge from the Blockit clock display card.
 */
@Composable
fun OrangePointedBadge(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalBlockitPalette.current
    Box(
        modifier = modifier.height(30.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val tip = 11.dp.toPx()
            val r = 6.dp.toPx()
            val w = size.width
            val h = size.height
            val path = Path().apply {
                moveTo(r, 0f)
                lineTo(w - tip, 0f)
                lineTo(w, h / 2f)
                lineTo(w - tip, h)
                lineTo(r, h)
                quadraticTo(0f, h, 0f, h - r)
                lineTo(0f, r)
                quadraticTo(0f, 0f, r, 0f)
                close()
            }
            drawPath(path = path, color = palette.accent)
        }
        Box(
            modifier = Modifier.padding(start = 12.dp, end = 18.dp),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

/**
 * Clean vertical ruler scale beside the stacked clock showing exact day progress.
 */
@Composable
fun VerticalProgressRuler(
    progress: Float,
    modifier: Modifier = Modifier,
    tickCount: Int = 11,
) {
    val palette = LocalBlockitPalette.current
    val clamped = progress.coerceIn(0f, 1f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val step = if (tickCount > 1) h / (tickCount - 1) else h

        for (i in 0 until tickCount) {
            val y = i * step
            val isMajor = i % 5 == 0
            val tickW = if (isMajor) w * 0.65f else w * 0.38f
            drawLine(
                color = palette.tickInactive,
                start = Offset(w - tickW, y),
                end = Offset(w, y),
                strokeWidth = if (isMajor) 2.dp.toPx() else 1.2.dp.toPx(),
            )
        }

        // Active orange marker gliding to current day progress
        val markerY = (1f - clamped) * h
        drawLine(
            color = palette.accent,
            start = Offset(0f, markerY),
            end = Offset(w, markerY),
            strokeWidth = 3.dp.toPx(),
        )
    }
}

/**
 * Signature Braun / Blockit vertical tactile jog wheel with real tick sounds & haptics.
 * Dragging up/down smoothly spins the tick marks and steps the selected block index.
 */
@Composable
fun BraunScrollWheel(
    selectedIndex: Int,
    itemCount: Int,
    onStepChange: (newIndex: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBlockitPalette.current
    val soundEngine = LocalSoundEngine.current
    val haptics = LocalHapticFeedback.current

    var wheelOffsetPx by remember { mutableFloatStateOf(0f) }
    var lastTickBucket by remember { mutableIntStateOf(0) }
    val tickSpacingDp = 11.dp

    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(palette.cardWhite)
            .border(1.dp, palette.hairline, shape)
            .pointerInput(itemCount, selectedIndex) {
                val stepPx = tickSpacingDp.toPx()
                val notchPx = stepPx * 2.2f
                detectVerticalDragGestures(
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        wheelOffsetPx += dragAmount
                        val bucket = (wheelOffsetPx / notchPx).roundToInt()
                        if (bucket != lastTickBucket) {
                            val delta = if (bucket > lastTickBucket) -1 else 1
                            lastTickBucket = bucket
                            soundEngine?.playWheelTick()
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (itemCount > 0) {
                                val next = (selectedIndex + delta).coerceIn(0, itemCount - 1)
                                if (next != selectedIndex) {
                                    onStepChange(next)
                                }
                            }
                        }
                    },
                )
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 14.dp)) {
            val spacing = tickSpacingDp.toPx()
            val centerY = size.height / 2f
            val scrollShift = ((wheelOffsetPx % spacing) + spacing) % spacing
            val visibleCount = (size.height / spacing).toInt() + 2

            for (i in -1..visibleCount) {
                val y = i * spacing + scrollShift
                if (y < 0f || y > size.height) continue
                val distNorm = (abs(y - centerY) / (size.height / 2f)).coerceIn(0f, 1f)
                val alpha = (1f - distNorm * 0.72f).coerceIn(0.18f, 0.9f)
                val barW = size.width * (1f - distNorm * 0.25f)
                val startX = (size.width - barW) / 2f

                drawLine(
                    color = palette.tickInactive.copy(alpha = alpha),
                    start = Offset(startX, y),
                    end = Offset(startX + barW, y),
                    strokeWidth = 1.6.dp.toPx(),
                )
            }

            // Crisp central coral-orange tactile indicator pill
            val pillW = size.width * 0.72f
            val pillH = 6.dp.toPx()
            drawRoundRect(
                color = palette.accent,
                topLeft = Offset((size.width - pillW) / 2f, centerY - pillH / 2f),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillH / 2f, pillH / 2f),
            )
        }
    }
}

/**
 * Silky classic rounded toggle switch with mechanical snap sound effect.
 */
@Composable
fun ClassicToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBlockitPalette.current
    val soundEngine = LocalSoundEngine.current
    val haptics = LocalHapticFeedback.current

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "classicToggleThumb",
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) palette.accent else palette.blockLight,
        label = "classicToggleTrack",
    )

    Box(
        modifier = modifier
            .width(54.dp)
            .height(32.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(
                role = Role.Switch,
                onClick = {
                    val next = !checked
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    soundEngine?.playToggle(next)
                    onCheckedChange(next)
                },
            )
            .padding(4.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .clip(CircleShape)
                .background(if (checked) palette.onAccent else palette.cardWhite),
        )
    }
}
