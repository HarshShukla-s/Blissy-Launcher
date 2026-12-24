package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.ActiveOverlay
import com.example.model.HomeTab
import com.example.model.LauncherUiState
import com.example.ui.components.AppActionsSheet
import com.example.ui.components.AppDrawerSurface
import com.example.ui.components.FocusBlockedSheet
import com.example.ui.components.HomeSurface
import com.example.ui.components.RenameAppDialog
import com.example.ui.components.SettingsSheet
import com.example.ui.theme.LocalBlockitPalette

@Composable
fun LauncherApp(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
    onRequestDefaultLauncher: () -> Unit,
) {
    val palette = LocalBlockitPalette.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusMessage) {
        val message = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearStatusMessage()
    }

    BackHandler(
        enabled = state.activeOverlay != ActiveOverlay.None ||
            state.isReorderMode ||
            state.isDrawerOpen ||
            state.activeTab != HomeTab.HOME
    ) {
        when {
            state.activeOverlay != ActiveOverlay.None -> viewModel.dismissOverlay()
            state.isReorderMode -> viewModel.exitReorderMode()
            state.isDrawerOpen -> viewModel.closeDrawer()
            state.activeTab != HomeTab.HOME -> viewModel.selectTab(HomeTab.HOME)
        }
    }

    Scaffold(
        containerColor = palette.canvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(16.dp),
                    containerColor = palette.heroDark,
                    contentColor = palette.heroDarkText,
                )
            }
        },
    ) { _ ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.canvas)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            val isDualPane = maxWidth >= 800.dp

            if (isDualPane) {
                Row(modifier = Modifier.fillMaxSize()) {
                    HomeSurface(
                        state = state,
                        isDualPane = true,
                        onSelectTab = viewModel::selectTab,
                        onLaunchApp = { viewModel.launchApp(it, closeDrawerAfter = false) },
                        onLongPressApp = viewModel::openAppActions,
                        onMovePinned = viewModel::movePinned,
                        onExitReorderMode = viewModel::exitReorderMode,
                        onSelectFocusDuration = viewModel::selectFocusDuration,
                        onStartFocusSession = viewModel::startFocusSession,
                        onTriggerParachute = viewModel::triggerParachuteExit,
                        onOpenDrawer = viewModel::openDrawer,
                        onOpenSettings = viewModel::openSettings,
                        onOpenClock = viewModel::openClock,
                        onOpenCalendar = viewModel::openCalendar,
                        onSeedEssentials = viewModel::seedEssentialsNow,
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight(),
                    )
                    VerticalDivider(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(1.dp),
                        color = palette.hairline,
                    )
                    AppDrawerSurface(
                        state = state,
                        isDualPane = true,
                        onCloseDrawer = viewModel::closeDrawer,
                        onSelectCategory = viewModel::selectCategory,
                        onSearchQueryChange = viewModel::updateSearchQuery,
                        onClearSearch = viewModel::clearSearch,
                        onLaunchApp = { viewModel.launchApp(it, closeDrawerAfter = false) },
                        onLongPressApp = viewModel::openAppActions,
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight(),
                    )
                }
            } else {
                AnimatedContent(
                    targetState = state.isDrawerOpen,
                    transitionSpec = {
                        if (targetState) {
                            (slideInVertically(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                                initialOffsetY = { it / 8 },
                            ) + fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)))
                                .togetherWith(fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium)))
                        } else {
                            fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                                .togetherWith(
                                    slideOutVertically(
                                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                        targetOffsetY = { it / 8 },
                                    ) + fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium))
                                )
                        }
                    },
                    label = "HomeDrawerTransition",
                    modifier = Modifier.fillMaxSize(),
                ) { drawerOpen ->
                    if (drawerOpen) {
                        AppDrawerSurface(
                            state = state,
                            isDualPane = false,
                            onCloseDrawer = viewModel::closeDrawer,
                            onSelectCategory = viewModel::selectCategory,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onClearSearch = viewModel::clearSearch,
                            onLaunchApp = { viewModel.launchApp(it, closeDrawerAfter = true) },
                            onLongPressApp = viewModel::openAppActions,
                        )
                    } else {
                        HomeSurface(
                            state = state,
                            isDualPane = false,
                            onSelectTab = viewModel::selectTab,
                            onLaunchApp = { viewModel.launchApp(it, closeDrawerAfter = false) },
                            onLongPressApp = viewModel::openAppActions,
                            onMovePinned = viewModel::movePinned,
                            onExitReorderMode = viewModel::exitReorderMode,
                            onSelectFocusDuration = viewModel::selectFocusDuration,
                            onStartFocusSession = viewModel::startFocusSession,
                            onTriggerParachute = viewModel::triggerParachuteExit,
                            onOpenDrawer = viewModel::openDrawer,
                            onOpenSettings = viewModel::openSettings,
                            onOpenClock = viewModel::openClock,
                            onOpenCalendar = viewModel::openCalendar,
                            onSeedEssentials = viewModel::seedEssentialsNow,
                        )
                    }
                }
            }
        }
    }

    when (val overlay = state.activeOverlay) {
        ActiveOverlay.None -> Unit

        ActiveOverlay.Settings -> {
            SettingsSheet(
                state = state,
                onDismiss = viewModel::dismissOverlay,
                onRequestDefaultLauncher = onRequestDefaultLauncher,
                onToggleUse24Hour = viewModel::setUse24Hour,
                onToggleShowBattery = viewModel::setShowBattery,
                onToggleShowDayProgress = viewModel::setShowDayProgress,
                onToggleAlignCenter = viewModel::setAlignCenter,
                onToggleAutoLaunchSingle = viewModel::setAutoLaunchSingle,
                onToggleSoundEffects = viewModel::setSoundEffects,
                onToggleDarkMode = viewModel::setDarkMode,
                onSelectFontScale = viewModel::setFontScale,
                onEnterReorderMode = viewModel::toggleReorderMode,
                onRefreshApps = { viewModel.refreshInstalledApps(allowSeed = false) },
                onRestoreHiddenApp = { app -> viewModel.setAppHidden(app, hidden = false) },
            )
        }

        is ActiveOverlay.AppActions -> {
            val pinnedIndex = state.pinnedApps.indexOfFirst { it.stableKey == overlay.app.stableKey }
            AppActionsSheet(
                app = overlay.app,
                canMoveUp = pinnedIndex > 0,
                canMoveDown = pinnedIndex in 0 until state.pinnedApps.lastIndex,
                onDismiss = viewModel::dismissOverlay,
                onOpen = { viewModel.launchApp(overlay.app, closeDrawerAfter = state.isDrawerOpen) },
                onTogglePin = { viewModel.togglePin(overlay.app) },
                onToggleSuitcase = { viewModel.toggleSuitcase(overlay.app) },
                onRename = { viewModel.openRenameDialog(overlay.app) },
                onMoveUp = { viewModel.movePinned(overlay.app, -1) },
                onMoveDown = { viewModel.movePinned(overlay.app, 1) },
                onToggleHidden = { viewModel.setAppHidden(overlay.app, hidden = !overlay.app.isHidden) },
                onAppInfo = { viewModel.openAppInfo(overlay.app) },
            )
        }

        is ActiveOverlay.RenameDialog -> {
            RenameAppDialog(
                app = overlay.app,
                onDismiss = viewModel::dismissOverlay,
                onSave = { newName -> viewModel.renameApp(overlay.app, newName) },
            )
        }

        is ActiveOverlay.FocusBlocked -> {
            FocusBlockedSheet(
                app = overlay.app,
                suitcaseApps = state.suitcaseApps,
                onDismiss = viewModel::dismissOverlay,
                onReturnToFocus = {
                    viewModel.dismissOverlay()
                    viewModel.closeDrawer()
                    viewModel.selectTab(HomeTab.FOCUS)
                },
                onLaunchSuitcaseApp = { allowed ->
                    viewModel.launchApp(allowed, closeDrawerAfter = true, bypassFocusCheck = true)
                },
                onTriggerParachute = viewModel::triggerParachuteExit,
            )
        }
    }
}
