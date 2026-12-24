package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.LocalSoundEngine
import com.example.model.AppEntry
import com.example.model.LauncherUiState
import com.example.ui.theme.LocalBlockitPalette
import kotlinx.coroutines.delay

private val FOCUS_PRESETS = listOf(15, 30, 60, 120, 180)

/**
 * Exact classic Blockit Focus Session deck: 15m, 30m, 1h, 2h, 3h blocks + dark hero selection +
 * draggable Braun scroll wheel + free Suitcase apps + Hold-for-Parachute emergency exit.
 */
@Composable
fun FocusDeckContent(
    state: LauncherUiState,
    onSelectDuration: (Int) -> Unit,
    onLaunchSuitcaseApp: (AppEntry) -> Unit,
    onTriggerParachute: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBlockitPalette.current
    val session = state.focusSession

    if (session.isActive) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Calm active status card with Suitcase quick launch row
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(palette.cardWhite)
                    .border(1.dp, palette.hairline, RoundedCornerShape(24.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(palette.accent),
                    )
                    Text(
                        text = stringResource(R.string.focus_suitcase_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.inkPrimary,
                    )
                }

                Text(
                    text = stringResource(R.string.focus_running_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkSecondary,
                )

                if (state.suitcaseApps.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        for (app in state.suitcaseApps) {
                            Column(
                                modifier = Modifier
                                    .width(64.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                SoftBlockButton(
                                    onClick = { onLaunchSuitcaseApp(app) },
                                    backgroundColor = palette.canvas,
                                    cornerRadius = 32.dp,
                                    sound = BlockSound.OPEN,
                                ) {
                                    RoundThemedAppIcon(app = app, size = 54.dp)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = app.displayLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }

            // Iconic Free Blockit Parachute hold-to-exit button
            ParachuteHoldButton(
                label = stringResource(R.string.focus_parachute_label),
                onConfirmedExit = onTriggerParachute,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("parachute_exit_button"),
            )
        }
    } else {
        val selectedDuration = state.selectedFocusDuration
        val wheelIndex = remember(selectedDuration) {
            FOCUS_PRESETS.indexOf(selectedDuration).takeIf { it >= 0 }
                ?: FOCUS_PRESETS.indices.minByOrNull { kotlin.math.abs(FOCUS_PRESETS[it] - selectedDuration) }
                ?: 1
        }

        Row(
            modifier = modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Left: Iconic asymmetric duration blocks (15, 30, 1h, 2h, 3h)
            Column(
                modifier = Modifier
                    .weight(0.73f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.95f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DurationPresetBlock(
                        number = "15",
                        unit = "Minutes",
                        selected = selectedDuration == 15,
                        onClick = { onSelectDuration(15) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("duration_15"),
                    )
                    DurationPresetBlock(
                        number = "30",
                        unit = "Minutes",
                        selected = selectedDuration == 30,
                        onClick = { onSelectDuration(30) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("duration_30"),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.45f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.85f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DurationPresetBlock(
                            number = "1",
                            unit = "Hour",
                            selected = selectedDuration == 60,
                            onClick = { onSelectDuration(60) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("duration_60"),
                        )
                        DurationPresetBlock(
                            number = "2",
                            unit = "Hours",
                            selected = selectedDuration == 120,
                            onClick = { onSelectDuration(120) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("duration_120"),
                        )
                    }

                    // Tall hero block (exact screenshot silhouette!)
                    val isCustom = selectedDuration !in FOCUS_PRESETS
                    DurationPresetBlock(
                        number = if (isCustom) "$selectedDuration" else "3",
                        unit = if (isCustom) "Minutes" else "Hours",
                        selected = selectedDuration == 180 || isCustom,
                        forceDarkHero = true,
                        onClick = { onSelectDuration(180) },
                        modifier = Modifier
                            .weight(1.15f)
                            .fillMaxHeight()
                            .testTag("duration_180"),
                    )
                }
            }

            // Right: Tactile Braun vertical dial wheel + ^ / v steppers
            Column(
                modifier = Modifier
                    .weight(0.27f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BraunScrollWheel(
                    selectedIndex = wheelIndex,
                    itemCount = FOCUS_PRESETS.size,
                    onStepChange = { nextIdx ->
                        onSelectDuration(FOCUS_PRESETS[nextIdx])
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("focus_scroll_wheel"),
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.cardWhite)
                        .border(1.dp, palette.hairline, RoundedCornerShape(20.dp)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    SoftBlockButton(
                        onClick = { onSelectDuration((selectedDuration + 5).coerceAtMost(360)) },
                        backgroundColor = palette.cardWhite,
                        pressedColor = palette.blockLight,
                        cornerRadius = 18.dp,
                        sound = BlockSound.CLICK,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("focus_up_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Increase minutes",
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        color = palette.hairline,
                        thickness = 1.dp,
                    )
                    SoftBlockButton(
                        onClick = { onSelectDuration((selectedDuration - 5).coerceAtLeast(5)) },
                        backgroundColor = palette.cardWhite,
                        pressedColor = palette.blockLight,
                        cornerRadius = 18.dp,
                        sound = BlockSound.CLICK,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("focus_down_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Decrease minutes",
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DurationPresetBlock(
    number: String,
    unit: String,
    selected: Boolean,
    forceDarkHero: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBlockitPalette.current
    val useDark = selected || forceDarkHero
    val bg = when {
        selected -> palette.accent
        useDark -> palette.heroDark
        else -> palette.blockLight
    }
    val pressed = when {
        selected -> palette.accentBright
        useDark -> palette.heroDarkPressed
        else -> palette.blockPressed
    }
    val textColor = when {
        selected -> palette.onAccent
        useDark -> palette.heroDarkText
        else -> palette.inkPrimary
    }

    SoftBlockButton(
        onClick = onClick,
        backgroundColor = bg,
        pressedColor = pressed,
        cornerRadius = 22.dp,
        sound = BlockSound.CLICK,
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(8.dp),
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = if (forceDarkHero) 40.sp else 32.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = textColor,
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelMedium,
                color = textColor.copy(alpha = 0.78f),
            )
        }
    }
}

/**
 * Calm hold-to-release Parachute exit button (completely free, zero paywalls).
 */
@Composable
private fun ParachuteHoldButton(
    label: String,
    onConfirmedExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBlockitPalette.current
    val soundEngine = LocalSoundEngine.current
    val haptics = LocalHapticFeedback.current

    var isHolding by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isHolding) {
        if (isHolding) {
            val steps = 30
            val stepMs = 70L
            for (i in 1..steps) {
                delay(stepMs)
                progress = i / steps.toFloat()
                if (i % 6 == 0) {
                    soundEngine?.playWheelTick()
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }
            soundEngine?.playBack()
            onConfirmedExit()
            isHolding = false
            progress = 0f
        } else {
            progress = 0f
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(),
        label = "parachuteFill",
    )

    Box(
        modifier = modifier
            .height(58.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(palette.blockLight)
            .border(1.dp, palette.hairlineStrong, RoundedCornerShape(18.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isHolding = true
                        soundEngine?.playClick()
                        tryAwaitRelease()
                        isHolding = false
                    }
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        // Fill progress bar gliding across the Parachute button
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .fillMaxWidth(animatedProgress)
                .background(palette.accent),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = if (animatedProgress > 0.5f) palette.onAccent else palette.inkPrimary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (animatedProgress > 0.5f) palette.onAccent else palette.inkPrimary,
            )
        }
    }
}

/**
 * Free Blockit Tower streak & focus history visualizer (7-day stacked floor bars).
 */
@Composable
fun TowerDeckContent(
    state: LauncherUiState,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBlockitPalette.current
    val stats = state.towerStats
    val maxMins = remember(stats.recentDays) {
        (stats.recentDays.maxOfOrNull { it.minutes } ?: 0).coerceAtLeast(30)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Three compact stat blocks
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TowerStatTile(
                value = "${stats.totalFocusMinutes}",
                label = stringResource(R.string.tower_total_mins),
                highlighted = false,
                modifier = Modifier.weight(1f),
            )
            TowerStatTile(
                value = "${stats.sessionsCompleted}",
                label = stringResource(R.string.tower_sessions),
                highlighted = false,
                modifier = Modifier.weight(1f),
            )
            TowerStatTile(
                value = "${stats.currentStreakDays}",
                label = stringResource(R.string.tower_streak),
                highlighted = stats.currentStreakDays > 0,
                modifier = Modifier.weight(1f),
            )
        }

        // Canvas-drawn Stacked Floor Tower card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(palette.cardWhite)
                .border(1.dp, palette.hairline, RoundedCornerShape(24.dp))
                .padding(20.dp),
        ) {
            Text(
                text = stringResource(R.string.tower_title),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.inkPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.tower_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkSecondary,
            )

            Spacer(modifier = Modifier.height(20.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .testTag("tower_canvas"),
            ) {
                val days = stats.recentDays
                if (days.isEmpty()) return@Canvas
                val colW = size.width / days.size
                val barW = (colW * 0.56f).coerceAtMost(38.dp.toPx())
                val floorGap = 4.dp.toPx()
                val floorH = 12.dp.toPx()
                val maxFloors = ((size.height) / (floorH + floorGap)).toInt().coerceAtLeast(1)

                days.forEachIndexed { idx, day ->
                    val centerX = colW * idx + colW / 2f
                    val startX = centerX - barW / 2f

                    // Base resting floor slot
                    val baseY = size.height - floorH
                    drawRoundRect(
                        color = palette.blockLight,
                        topLeft = Offset(startX, baseY),
                        size = Size(barW, floorH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    )

                    if (day.minutes > 0) {
                        val floors = ((day.minutes.toFloat() / maxMins) * maxFloors)
                            .toInt()
                            .coerceIn(1, maxFloors)
                        for (f in 0 until floors) {
                            val topY = size.height - (f + 1) * floorH - f * floorGap
                            drawRoundRect(
                                color = if (day.isToday) palette.accent else palette.heroDark,
                                topLeft = Offset(startX, topY),
                                size = Size(barW, floorH),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                for (day in stats.recentDays) {
                    Text(
                        text = day.dayLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (day.isToday) palette.accent else palette.inkSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (stats.sessionsCompleted == 0) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.tower_empty_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun TowerStatTile(
    value: String,
    label: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBlockitPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (highlighted) palette.accent else palette.blockLight)
            .padding(vertical = 16.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = if (highlighted) palette.onAccent else palette.inkPrimary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlighted) palette.onAccent.copy(alpha = 0.85f) else palette.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
