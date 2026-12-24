package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.audio.LocalSoundEngine
import com.example.model.AppEntry
import com.example.model.FontScalePreset
import com.example.model.LauncherUiState
import com.example.ui.theme.LocalBlockitPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppActionsSheet(
    app: AppEntry,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleSuitcase: () -> Unit,
    onRename: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleHidden: () -> Unit,
    onAppInfo: () -> Unit,
) {
    val palette = LocalBlockitPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.canvas,
        contentColor = palette.inkPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { ClassicDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RoundThemedAppIcon(app = app, size = 46.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.displayLabel,
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = app.category.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkSecondary,
                        maxLines = 1,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            SoftBlockButton(
                onClick = {
                    onDismiss()
                    onOpen()
                },
                backgroundColor = palette.heroDark,
                pressedColor = palette.heroDarkPressed,
                cornerRadius = 18.dp,
                sound = BlockSound.OPEN,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("action_open_app"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.OpenInNew,
                        contentDescription = null,
                        tint = palette.heroDarkText,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_open),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.heroDarkText,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (app.isPinned) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SoftBlockButton(
                        onClick = onMoveUp,
                        enabled = canMoveUp,
                        backgroundColor = palette.cardWhite,
                        borderColor = palette.hairline,
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("sheet_move_up"),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = null,
                                tint = if (canMoveUp) palette.accent else palette.inkTertiary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_move_up),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (canMoveUp) palette.inkPrimary else palette.inkTertiary,
                            )
                        }
                    }
                    SoftBlockButton(
                        onClick = onMoveDown,
                        enabled = canMoveDown,
                        backgroundColor = palette.cardWhite,
                        borderColor = palette.hairline,
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("sheet_move_down"),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = null,
                                tint = if (canMoveDown) palette.accent else palette.inkTertiary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_move_down),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (canMoveDown) palette.inkPrimary else palette.inkTertiary,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(palette.cardWhite)
                    .border(1.dp, palette.hairline, RoundedCornerShape(20.dp)),
            ) {
                ClassicSheetActionRow(
                    icon = Icons.Outlined.PushPin,
                    label = stringResource(if (app.isPinned) R.string.action_unpin else R.string.action_pin),
                    onClick = onTogglePin,
                    testTag = "action_toggle_pin",
                )
                if (!app.isPinned) {
                    HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                    ClassicSheetActionRow(
                        icon = Icons.Outlined.WorkOutline,
                        label = stringResource(if (app.isInSuitcase) R.string.action_suitcase_remove else R.string.action_suitcase_add),
                        onClick = onToggleSuitcase,
                        testTag = "action_toggle_suitcase",
                    )
                }
                HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                ClassicSheetActionRow(
                    icon = Icons.Outlined.Edit,
                    label = stringResource(R.string.action_rename),
                    onClick = onRename,
                    testTag = "action_rename_app",
                )
                HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                ClassicSheetActionRow(
                    icon = Icons.Outlined.VisibilityOff,
                    label = stringResource(if (app.isHidden) R.string.action_unhide else R.string.action_hide),
                    onClick = onToggleHidden,
                    testTag = "action_hide_app",
                )
                HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                ClassicSheetActionRow(
                    icon = Icons.Outlined.Info,
                    label = stringResource(R.string.action_app_info),
                    onClick = onAppInfo,
                    testTag = "action_app_info",
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusBlockedSheet(
    app: AppEntry,
    suitcaseApps: List<AppEntry>,
    onDismiss: () -> Unit,
    onReturnToFocus: () -> Unit,
    onLaunchSuitcaseApp: (AppEntry) -> Unit,
    onTriggerParachute: () -> Unit,
) {
    val palette = LocalBlockitPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.canvas,
        contentColor = palette.inkPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { ClassicDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            RoundThemedAppIcon(app = app, size = 60.dp)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.focus_blocked_title),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.inkPrimary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.focus_blocked_body, app.displayLabel),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )

            if (suitcaseApps.isNotEmpty()) {
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                ) {
                    for (allowed in suitcaseApps) {
                        Column(
                            modifier = Modifier.width(60.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            SoftBlockButton(
                                onClick = {
                                    onDismiss()
                                    onLaunchSuitcaseApp(allowed)
                                },
                                backgroundColor = palette.cardWhite,
                                cornerRadius = 30.dp,
                                sound = BlockSound.OPEN,
                            ) {
                                RoundThemedAppIcon(app = allowed, size = 50.dp)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = allowed.displayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            SoftBlockButton(
                onClick = onReturnToFocus,
                backgroundColor = palette.accent,
                pressedColor = palette.accentBright,
                cornerRadius = 18.dp,
                sound = BlockSound.BACK,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("focus_blocked_return_button"),
            ) {
                Text(
                    text = stringResource(R.string.focus_return_button),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.onAccent,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            SoftBlockButton(
                onClick = {
                    onDismiss()
                    onTriggerParachute()
                },
                backgroundColor = palette.blockLight,
                cornerRadius = 16.dp,
                sound = BlockSound.BACK,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("focus_blocked_parachute_button"),
            ) {
                Text(
                    text = stringResource(R.string.focus_parachute_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.inkSecondary,
                )
            }
        }
    }
}

@Composable
fun RenameAppDialog(
    app: AppEntry,
    onDismiss: () -> Unit,
    onSave: (String?) -> Unit,
) {
    val palette = LocalBlockitPalette.current
    var text by remember(app.stableKey) { mutableStateOf(app.displayLabel) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(palette.cardWhite)
                .border(1.dp, palette.hairline, RoundedCornerShape(24.dp))
                .padding(22.dp),
        ) {
            Text(
                text = stringResource(R.string.rename_dialog_title),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.inkPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.rename_dialog_original, app.originalLabel),
                style = MaterialTheme.typography.labelMedium,
                color = palette.inkSecondary,
            )

            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.rename_dialog_hint)) },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.hairlineStrong,
                    focusedTextColor = palette.inkPrimary,
                    unfocusedTextColor = palette.inkPrimary,
                    cursorColor = palette.accent,
                    focusedContainerColor = palette.canvas,
                    unfocusedContainerColor = palette.canvas,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rename_text_input"),
            )

            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SoftBlockButton(
                    onClick = { onSave(null) },
                    backgroundColor = palette.blockLight,
                    cornerRadius = 14.dp,
                    sound = BlockSound.BACK,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("rename_reset_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_reset),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.inkSecondary,
                    )
                }
                SoftBlockButton(
                    onClick = onDismiss,
                    backgroundColor = palette.blockLight,
                    cornerRadius = 14.dp,
                    sound = BlockSound.BACK,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("rename_cancel_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.inkPrimary,
                    )
                }
                SoftBlockButton(
                    onClick = { onSave(text.trim().ifEmpty { null }) },
                    backgroundColor = palette.accent,
                    pressedColor = palette.accentBright,
                    cornerRadius = 14.dp,
                    sound = BlockSound.OPEN,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("rename_save_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_save),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.onAccent,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    state: LauncherUiState,
    onDismiss: () -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onToggleUse24Hour: (Boolean) -> Unit,
    onToggleShowBattery: (Boolean) -> Unit,
    onToggleShowDayProgress: (Boolean) -> Unit,
    onToggleAlignCenter: (Boolean) -> Unit,
    onToggleAutoLaunchSingle: (Boolean) -> Unit,
    onToggleSoundEffects: (Boolean) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onSelectFontScale: (FontScalePreset) -> Unit,
    onEnterReorderMode: () -> Unit,
    onRefreshApps: () -> Unit,
    onRestoreHiddenApp: (AppEntry) -> Unit,
) {
    val palette = LocalBlockitPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.canvas,
        contentColor = palette.inkPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { ClassicDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.inkPrimary,
                )
                SoftBlockButton(
                    onClick = onDismiss,
                    backgroundColor = palette.cardWhite,
                    borderColor = palette.hairline,
                    cornerRadius = 14.dp,
                    sound = BlockSound.BACK,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("settings_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_close_settings),
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Default Launcher card
            SoftBlockButton(
                onClick = onRequestDefaultLauncher,
                backgroundColor = if (state.isDefaultLauncher) palette.accentSoft else palette.accent,
                pressedColor = if (state.isDefaultLauncher) palette.blockLight else palette.accentBright,
                borderColor = if (state.isDefaultLauncher) palette.accent.copy(alpha = 0.4f) else null,
                cornerRadius = 20.dp,
                sound = BlockSound.OPEN,
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(70.dp)
                    .testTag("settings_default_launcher_button"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                if (state.isDefaultLauncher) R.string.settings_default_launcher_active
                                else R.string.settings_default_launcher
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (state.isDefaultLauncher) palette.accent else palette.onAccent,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.settings_default_launcher_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (state.isDefaultLauncher) palette.inkSecondary else palette.onAccent.copy(alpha = 0.85f),
                        )
                    }
                    if (state.isDefaultLauncher) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SoftBlockButton(
                    onClick = onEnterReorderMode,
                    backgroundColor = palette.cardWhite,
                    borderColor = palette.hairline,
                    cornerRadius = 16.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("settings_reorder_button"),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.SwapVert,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Reorder",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.inkPrimary,
                        )
                    }
                }

                SoftBlockButton(
                    onClick = {
                        onRefreshApps()
                        onDismiss()
                    },
                    backgroundColor = palette.cardWhite,
                    borderColor = palette.hairline,
                    cornerRadius = 16.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("settings_refresh_button"),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Rescan",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.inkPrimary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            ClassicSectionLabel(stringResource(R.string.settings_section_display))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.cardWhite)
                    .border(1.dp, palette.hairline, RoundedCornerShape(22.dp)),
            ) {
                ClassicToggleRow(
                    title = stringResource(R.string.settings_sound_effects),
                    subtitle = stringResource(R.string.settings_sound_effects_desc),
                    checked = state.settings.soundEffectsEnabled,
                    onCheckedChange = onToggleSoundEffects,
                    testTag = "toggle_sound_effects",
                )
                HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                ClassicToggleRow(
                    title = stringResource(R.string.settings_dark_mode),
                    subtitle = stringResource(R.string.settings_dark_mode_desc),
                    checked = state.settings.darkMode,
                    onCheckedChange = onToggleDarkMode,
                    testTag = "toggle_dark_mode",
                )
                HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                ClassicToggleRow(
                    title = stringResource(R.string.settings_time_24h),
                    subtitle = stringResource(R.string.settings_time_24h_desc),
                    checked = state.settings.use24HourFormat,
                    onCheckedChange = onToggleUse24Hour,
                    testTag = "toggle_24h",
                )
                HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                ClassicToggleRow(
                    title = stringResource(R.string.settings_show_battery),
                    subtitle = stringResource(R.string.settings_show_battery_desc),
                    checked = state.settings.showBattery,
                    onCheckedChange = onToggleShowBattery,
                    testTag = "toggle_battery",
                )
                HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                ClassicToggleRow(
                    title = stringResource(R.string.settings_show_day_bar),
                    subtitle = stringResource(R.string.settings_show_day_bar_desc),
                    checked = state.settings.showDayProgress,
                    onCheckedChange = onToggleShowDayProgress,
                    testTag = "toggle_day_bar",
                )
                HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                ClassicToggleRow(
                    title = stringResource(R.string.settings_align_center),
                    subtitle = stringResource(R.string.settings_align_center_desc),
                    checked = state.settings.alignCenter,
                    onCheckedChange = onToggleAlignCenter,
                    testTag = "toggle_align_center",
                )
                HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                ClassicToggleRow(
                    title = stringResource(R.string.settings_auto_launch),
                    subtitle = stringResource(R.string.settings_auto_launch_desc),
                    checked = state.settings.autoLaunchSingleMatch,
                    onCheckedChange = onToggleAutoLaunchSingle,
                    testTag = "toggle_auto_launch",
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            ClassicSectionLabel(stringResource(R.string.settings_font_scale))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (preset in FontScalePreset.entries) {
                    val selected = state.settings.fontScalePreset == preset
                    SoftBlockButton(
                        onClick = { onSelectFontScale(preset) },
                        backgroundColor = if (selected) palette.heroDark else palette.cardWhite,
                        pressedColor = if (selected) palette.heroDarkPressed else palette.blockLight,
                        borderColor = if (selected) null else palette.hairline,
                        cornerRadius = 14.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("font_preset_${preset.name.lowercase()}"),
                    ) {
                        Text(
                            text = stringResource(preset.labelRes),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) palette.heroDarkText else palette.inkSecondary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            ClassicSectionLabel(stringResource(R.string.settings_section_hidden))
            if (state.hiddenApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.cardWhite)
                        .border(1.dp, palette.hairline, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_hidden_none),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkSecondary,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (hiddenApp in state.hiddenApps) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.cardWhite)
                                .border(1.dp, palette.hairline, RoundedCornerShape(16.dp))
                                .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = hiddenApp.displayLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            SoftBlockButton(
                                onClick = { onRestoreHiddenApp(hiddenApp) },
                                backgroundColor = palette.accent,
                                cornerRadius = 12.dp,
                                sound = BlockSound.OPEN,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("restore_hidden_${hiddenApp.packageName}"),
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_hidden_restore),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.onAccent,
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassicDragHandle() {
    val palette = LocalBlockitPalette.current
    Box(
        modifier = Modifier
            .padding(top = 12.dp, bottom = 8.dp)
            .width(42.dp)
            .height(5.dp)
            .clip(CircleShape)
            .background(palette.hairlineStrong),
    )
}

@Composable
private fun ClassicSectionLabel(title: String) {
    val palette = LocalBlockitPalette.current
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = palette.inkSecondary,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
    )
}

@Composable
private fun ClassicSheetActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val palette = LocalBlockitPalette.current
    val soundEngine = LocalSoundEngine.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clickable {
                soundEngine?.playClick()
                onClick()
            }
            .padding(horizontal = 16.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.inkSecondary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = palette.inkPrimary,
        )
    }
}

@Composable
private fun ClassicToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    val palette = LocalBlockitPalette.current
    val soundEngine = LocalSoundEngine.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                val next = !checked
                soundEngine?.playToggle(next)
                onCheckedChange(next)
            }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.inkPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkSecondary,
            )
        }
        ClassicToggleSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
