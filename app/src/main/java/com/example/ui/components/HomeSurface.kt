package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.LocalSoundEngine
import com.example.model.AppEntry
import com.example.model.FontScalePreset
import com.example.model.HomeTab
import com.example.model.LauncherUiState
import com.example.ui.theme.BrandWordmarkStyle
import com.example.ui.theme.LocalBlockitPalette
import com.example.ui.theme.StackedClockCompactStyle
import com.example.ui.theme.StackedClockStyle
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeSurface(
    state: LauncherUiState,
    isDualPane: Boolean,
    onSelectTab: (HomeTab) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onMovePinned: (AppEntry, Int) -> Unit,
    onExitReorderMode: () -> Unit,
    onSelectFocusDuration: (Int) -> Unit,
    onStartFocusSession: () -> Unit,
    onTriggerParachute: () -> Unit,
    onOpenDrawer: (focusSearch: Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenClock: () -> Unit,
    onOpenCalendar: () -> Unit,
    onSeedEssentials: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBlockitPalette.current
    val soundEngine = LocalSoundEngine.current
    val haptics = LocalHapticFeedback.current

    var selectedSlot by remember { mutableIntStateOf(0) }
    val safeSelectedSlot = if (state.pinnedApps.isEmpty()) 0 else selectedSlot.coerceIn(0, state.pinnedApps.lastIndex)

    val textAlign = if (state.settings.alignCenter) TextAlign.Center else TextAlign.Start
    val blockHeight = when (state.settings.fontScalePreset) {
        FontScalePreset.COMPACT -> 82.dp
        FontScalePreset.STANDARD -> 94.dp
        FontScalePreset.SPACIOUS -> 108.dp
    }
    val blockTitleSize = when (state.settings.fontScalePreset) {
        FontScalePreset.COMPACT -> 15.sp
        FontScalePreset.STANDARD -> 17.sp
        FontScalePreset.SPACIOUS -> 19.sp
    }

    var dragAccumY by remember { mutableFloatStateOf(0f) }
    var dragAccumX by remember { mutableFloatStateOf(0f) }
    var gestureFired by remember { mutableFloatStateOf(0f) }

    val gestureModifier = if (!isDualPane && !state.isReorderMode && state.activeTab == HomeTab.HOME) {
        Modifier.pointerInput(Unit) {
            detectDragGestures(
                onDragStart = {
                    dragAccumY = 0f
                    dragAccumX = 0f
                    gestureFired = 0f
                },
                onDrag = { _, dragAmount ->
                    if (gestureFired > 0f) return@detectDragGestures
                    dragAccumY += dragAmount.y
                    dragAccumX += dragAmount.x
                    if (dragAccumY < -110f && abs(dragAccumY) > abs(dragAccumX)) {
                        gestureFired = 1f
                        soundEngine?.playOpen()
                        onOpenDrawer(false)
                    } else if (dragAccumX > 120f && abs(dragAccumX) > abs(dragAccumY)) {
                        gestureFired = 1f
                        soundEngine?.playOpen()
                        onOpenDrawer(true)
                    }
                },
            )
        }
    } else {
        Modifier
    }

    val batteryCd = stringResource(R.string.cd_battery_status, state.batteryPercent)

    // Stacked display digits switch seamlessly between Clock (HH/MM) and live Focus Countdown
    val focus = state.focusSession
    val showCountdown = focus.isActive && state.activeTab != HomeTab.HOME
    val topDigits = remember(showCountdown, focus.remainingSeconds, state.hourText) {
        if (showCountdown) {
            val hrs = focus.remainingSeconds / 3600
            val mins = (focus.remainingSeconds % 3600) / 60
            (if (hrs > 0) hrs else mins).toString().padStart(2, '0')
        } else {
            state.hourText
        }
    }
    val bottomDigits = remember(showCountdown, focus.remainingSeconds, state.minuteText) {
        if (showCountdown) {
            val hrs = focus.remainingSeconds / 3600
            val mins = (focus.remainingSeconds % 3600) / 60
            val secs = focus.remainingSeconds % 60
            (if (hrs > 0) mins else secs).toString().padStart(2, '0')
        } else {
            state.minuteText
        }
    }
    val rulerProgress = if (showCountdown) focus.progress else state.dayProgress
    val badgeText = when {
        focus.isActive -> stringResource(R.string.focus_active_badge)
        state.activeTab == HomeTab.FOCUS -> "${state.selectedFocusDuration}m"
        else -> "${(state.dayProgress * 100f).roundToInt()}%"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
            .then(gestureModifier)
            .combinedClickable(
                onClick = {},
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    soundEngine?.playClick()
                    onOpenSettings()
                },
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
            )
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Top classic wordmark bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text(
                text = "still",
                style = BrandWordmarkStyle,
                color = palette.inkPrimary,
                modifier = Modifier.align(Alignment.Center),
            )

            SoftBlockButton(
                onClick = onOpenSettings,
                backgroundColor = palette.cardWhite,
                pressedColor = palette.blockLight,
                borderColor = palette.hairline,
                cornerRadius = 18.dp,
                sound = BlockSound.CLICK,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .height(36.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(palette.accent),
                    )
                    if (state.settings.showBattery) {
                        Text(
                            text = "${state.batteryPercent}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.inkPrimary,
                            modifier = Modifier
                                .semantics { contentDescription = batteryCd }
                                .testTag("home_battery"),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Pure-White Display Card (smooth Outfit Bold stacked coral-orange clock / countdown)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(palette.cardWhite)
                .border(1.dp, palette.hairline, RoundedCornerShape(26.dp))
                .padding(start = 24.dp, end = 20.dp, top = 16.dp, bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            soundEngine?.playOpen()
                            if (focus.isActive) onSelectTab(HomeTab.FOCUS) else onOpenClock()
                        }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("home_clock"),
                    horizontalAlignment = Alignment.Start,
                ) {
                    Text(
                        text = topDigits,
                        style = if (isDualPane) StackedClockCompactStyle else StackedClockStyle,
                        color = palette.accent,
                        maxLines = 1,
                    )
                    Text(
                        text = bottomDigits,
                        style = if (isDualPane) StackedClockCompactStyle else StackedClockStyle,
                        color = palette.accent,
                        maxLines = 1,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OrangePointedBadge(
                            modifier = Modifier.clickable {
                                soundEngine?.playClick()
                                onSelectTab(if (state.activeTab == HomeTab.FOCUS) HomeTab.HOME else HomeTab.FOCUS)
                            },
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = palette.onAccent,
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    soundEngine?.playOpen()
                                    onOpenCalendar()
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("home_date"),
                        ) {
                            Text(
                                text = state.dateText.substringBefore(","),
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.inkPrimary,
                            )
                            Text(
                                text = state.dateText.substringAfter(", ", state.dateText),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.inkSecondary,
                            )
                        }
                    }

                    if (state.settings.showDayProgress || showCountdown) {
                        VerticalProgressRuler(
                            progress = rulerProgress,
                            modifier = Modifier
                                .width(20.dp)
                                .height(132.dp)
                                .testTag("day_progress_bar"),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Main smooth animated deck body: HOME (Pinned Deck), FOCUS (Free Blockit Timer), TOWER (Streak)
        AnimatedContent(
            targetState = state.activeTab,
            transitionSpec = {
                fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                    .togetherWith(fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium)))
            },
            label = "HomeDeckTabTransition",
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { tab ->
            when (tab) {
                HomeTab.HOME -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (state.isReorderMode) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(palette.cardWhite)
                                    .border(1.dp, palette.hairline, RoundedCornerShape(16.dp))
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_reorder_mode),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.inkPrimary,
                                )
                                SoftBlockButton(
                                    onClick = onExitReorderMode,
                                    backgroundColor = palette.accent,
                                    pressedColor = palette.accentBright,
                                    cornerRadius = 12.dp,
                                    sound = BlockSound.BACK,
                                    modifier = Modifier
                                        .height(36.dp)
                                        .testTag("reorder_done_button"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = palette.onAccent,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Done",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.onAccent,
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(0.73f)
                                    .fillMaxHeight(),
                            ) {
                                if (state.pinnedApps.isEmpty() && !state.isLoading) {
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(palette.blockLight)
                                            .padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.home_empty_pinned_title),
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = palette.inkPrimary,
                                            textAlign = TextAlign.Center,
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = stringResource(R.string.home_empty_pinned_subtitle),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.inkSecondary,
                                            textAlign = TextAlign.Center,
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        SoftBlockButton(
                                            onClick = onSeedEssentials,
                                            backgroundColor = palette.heroDark,
                                            pressedColor = palette.heroDarkPressed,
                                            cornerRadius = 14.dp,
                                            sound = BlockSound.OPEN,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("seed_essentials_button"),
                                        ) {
                                            Text(
                                                text = stringResource(R.string.home_empty_pin_essentials),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = palette.heroDarkText,
                                            )
                                        }
                                    }
                                } else {
                                    val pinnedRows = remember(state.pinnedApps) { state.pinnedApps.chunked(2) }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState())
                                            .testTag("pinned_apps_list"),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        pinnedRows.forEachIndexed { rowIndex, rowApps ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                rowApps.forEachIndexed { colIndex, app ->
                                                    val globalIndex = rowIndex * 2 + colIndex
                                                    val isSelected = globalIndex == safeSelectedSlot
                                                    val targetBg by animateColorAsState(
                                                        targetValue = if (isSelected) palette.heroDark else palette.blockLight,
                                                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                                        label = "blockHighlightBg",
                                                    )
                                                    val targetPressed = if (isSelected) palette.heroDarkPressed else palette.blockPressed
                                                    val targetText = if (isSelected) palette.heroDarkText else palette.inkPrimary
                                                    val targetSub = if (isSelected) {
                                                        palette.heroDarkText.copy(alpha = 0.68f)
                                                    } else {
                                                        palette.inkSecondary
                                                    }

                                                    SoftBlockButton(
                                                        onClick = {
                                                            selectedSlot = globalIndex
                                                            if (!state.isReorderMode) onLaunchApp(app)
                                                        },
                                                        onLongClick = {
                                                            selectedSlot = globalIndex
                                                            onLongPressApp(app)
                                                        },
                                                        backgroundColor = targetBg,
                                                        pressedColor = targetPressed,
                                                        cornerRadius = 22.dp,
                                                        sound = if (state.isReorderMode) BlockSound.CLICK else BlockSound.OPEN,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(if (state.isReorderMode) 114.dp else blockHeight)
                                                            .testTag("pinned_app_$globalIndex"),
                                                    ) {
                                                        Column(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .padding(horizontal = 12.dp, vertical = 12.dp),
                                                            verticalArrangement = Arrangement.SpaceBetween,
                                                            horizontalAlignment = if (state.settings.alignCenter) {
                                                                Alignment.CenterHorizontally
                                                            } else {
                                                                Alignment.Start
                                                            },
                                                        ) {
                                                            Spacer(modifier = Modifier.height(1.dp))
                                                            Text(
                                                                text = app.displayLabel,
                                                                fontSize = blockTitleSize,
                                                                lineHeight = (blockTitleSize.value + 3f).sp,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = targetText,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                textAlign = textAlign,
                                                            )

                                                            if (state.isReorderMode) {
                                                                Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                ) {
                                                                    SoftBlockButton(
                                                                        onClick = { onMovePinned(app, -1) },
                                                                        enabled = globalIndex > 0,
                                                                        backgroundColor = palette.cardWhite.copy(alpha = if (isSelected) 0.16f else 0.7f),
                                                                        cornerRadius = 10.dp,
                                                                        modifier = Modifier
                                                                            .size(48.dp)
                                                                            .testTag("move_up_$globalIndex"),
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = Icons.Rounded.ArrowUpward,
                                                                            contentDescription = stringResource(R.string.action_move_up),
                                                                            tint = if (globalIndex > 0) targetText else targetSub,
                                                                            modifier = Modifier.size(16.dp),
                                                                        )
                                                                    }
                                                                    SoftBlockButton(
                                                                        onClick = { onMovePinned(app, 1) },
                                                                        enabled = globalIndex < state.pinnedApps.lastIndex,
                                                                        backgroundColor = palette.cardWhite.copy(alpha = if (isSelected) 0.16f else 0.7f),
                                                                        cornerRadius = 10.dp,
                                                                        modifier = Modifier
                                                                            .size(48.dp)
                                                                            .testTag("move_down_$globalIndex"),
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = Icons.Rounded.ArrowDownward,
                                                                            contentDescription = stringResource(R.string.action_move_down),
                                                                            tint = if (globalIndex < state.pinnedApps.lastIndex) targetText else targetSub,
                                                                            modifier = Modifier.size(16.dp),
                                                                        )
                                                                    }
                                                                }
                                                            } else {
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                                ) {
                                                                    if (isSelected) {
                                                                        Box(
                                                                            modifier = Modifier
                                                                                .size(6.dp)
                                                                                .clip(CircleShape)
                                                                                .background(palette.accent),
                                                                        )
                                                                    }
                                                                    Text(
                                                                        text = app.category.label,
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = targetSub,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                if (rowApps.size == 1) Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                }
                            }

                            // Tactile Braun scroll wheel + ^ / v chevron rocker
                            Column(
                                modifier = Modifier
                                    .weight(0.27f)
                                    .fillMaxHeight()
                                    .padding(bottom = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                BraunScrollWheel(
                                    selectedIndex = safeSelectedSlot,
                                    itemCount = state.pinnedApps.size,
                                    onStepChange = { selectedSlot = it },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .testTag("home_scroll_wheel"),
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
                                        onClick = {
                                            if (state.pinnedApps.isNotEmpty()) {
                                                selectedSlot = (safeSelectedSlot - 1).coerceAtLeast(0)
                                            }
                                        },
                                        backgroundColor = palette.cardWhite,
                                        pressedColor = palette.blockLight,
                                        cornerRadius = 18.dp,
                                        sound = BlockSound.CLICK,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("wheel_up_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowUp,
                                            contentDescription = stringResource(R.string.action_move_up),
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
                                        onClick = {
                                            if (state.pinnedApps.isNotEmpty()) {
                                                selectedSlot = (safeSelectedSlot + 1).coerceAtMost(state.pinnedApps.lastIndex)
                                            }
                                        },
                                        backgroundColor = palette.cardWhite,
                                        pressedColor = palette.blockLight,
                                        cornerRadius = 18.dp,
                                        sound = BlockSound.CLICK,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("wheel_down_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = stringResource(R.string.action_move_down),
                                            tint = palette.inkPrimary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HomeTab.FOCUS -> {
                    FocusDeckContent(
                        state = state,
                        onSelectDuration = onSelectFocusDuration,
                        onLaunchSuitcaseApp = onLaunchApp,
                        onTriggerParachute = onTriggerParachute,
                    )
                }

                HomeTab.TOWER -> {
                    TowerDeckContent(state = state)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Classic Floating Pill Navigation Dock (Home | Focus Timer | Tower | Settings) + Black Trigger Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(28.dp))
                    .background(palette.cardWhite)
                    .border(1.dp, palette.hairline, RoundedCornerShape(28.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                DockTabIcon(
                    icon = Icons.Outlined.Home,
                    contentDescription = stringResource(R.string.cd_tab_home),
                    selected = state.activeTab == HomeTab.HOME,
                    onClick = { onSelectTab(HomeTab.HOME) },
                    testTag = "dock_tab_home",
                )
                DockTabIcon(
                    icon = Icons.Outlined.Timer,
                    contentDescription = stringResource(R.string.cd_tab_focus),
                    selected = state.activeTab == HomeTab.FOCUS,
                    showDot = state.focusSession.isActive,
                    onClick = { onSelectTab(HomeTab.FOCUS) },
                    testTag = "dock_tab_focus",
                )
                DockTabIcon(
                    icon = Icons.Outlined.ShowChart,
                    contentDescription = stringResource(R.string.cd_tab_tower),
                    selected = state.activeTab == HomeTab.TOWER,
                    onClick = { onSelectTab(HomeTab.TOWER) },
                    testTag = "dock_tab_tower",
                )
                DockTabIcon(
                    icon = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.cd_open_settings),
                    selected = false,
                    onClick = onOpenSettings,
                    testTag = "dock_settings_button",
                )
            }

            if (!isDualPane || (state.activeTab == HomeTab.FOCUS && !state.focusSession.isActive)) {
                val isFocusStart = state.activeTab == HomeTab.FOCUS && !state.focusSession.isActive
                SoftBlockButton(
                    onClick = {
                        if (isFocusStart) {
                            onStartFocusSession()
                        } else {
                            onOpenDrawer(false)
                        }
                    },
                    onLongClick = {
                        if (!isFocusStart) onOpenDrawer(true)
                    },
                    backgroundColor = if (isFocusStart) palette.accent else palette.dockLaunchBg,
                    pressedColor = if (isFocusStart) palette.accentBright else palette.heroDark,
                    cornerRadius = 18.dp,
                    sound = BlockSound.OPEN,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag(if (isFocusStart) "focus_start_button" else "open_drawer_button"),
                ) {
                    Icon(
                        imageVector = if (isFocusStart) Icons.Rounded.PlayArrow else Icons.Rounded.GridView,
                        contentDescription = stringResource(
                            if (isFocusStart) R.string.focus_start else R.string.cd_open_drawer
                        ),
                        tint = palette.dockLaunchIcon,
                        modifier = Modifier.size(if (isFocusStart) 28.dp else 24.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DockTabIcon(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    showDot: Boolean = false,
    onClick: () -> Unit,
    testTag: String,
) {
    val palette = LocalBlockitPalette.current
    SoftBlockButton(
        onClick = onClick,
        backgroundColor = if (selected) palette.blockLight else palette.cardWhite,
        pressedColor = palette.blockLight,
        cornerRadius = 24.dp,
        sound = BlockSound.CLICK,
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (selected) palette.inkPrimary else palette.inkSecondary,
                modifier = Modifier.size(21.dp),
            )
            if (showDot) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(palette.accent),
                )
            }
        }
    }
}
