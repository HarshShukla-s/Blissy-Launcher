package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.LocalSoundEngine
import com.example.model.AppCategory
import com.example.model.AppEntry
import com.example.model.FontScalePreset
import com.example.model.LauncherUiState
import com.example.ui.theme.LocalBlockitPalette
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerSurface(
    state: LauncherUiState,
    isDualPane: Boolean,
    onCloseDrawer: () -> Unit,
    onSelectCategory: (AppCategory?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBlockitPalette.current
    val soundEngine = LocalSoundEngine.current
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(state.autoFocusSearch, state.isDrawerOpen) {
        if (!isDualPane && state.isDrawerOpen && state.autoFocusSearch) {
            delay(120L)
            runCatching { focusRequester.requestFocus() }
        }
    }

    val columns = when (state.settings.fontScalePreset) {
        FontScalePreset.COMPACT -> 4
        FontScalePreset.STANDARD -> 4
        FontScalePreset.SPACIOUS -> 3
    }
    val iconSize = when (state.settings.fontScalePreset) {
        FontScalePreset.COMPACT -> 52.dp
        FontScalePreset.STANDARD -> 56.dp
        FontScalePreset.SPACIOUS -> 64.dp
    }

    val firstSearchMatch = remember(state.categorySections) {
        state.categorySections.firstOrNull()?.apps?.firstOrNull()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas),
    ) {
        // Header + Search Bar + Category Filter Pills
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (!isDualPane) {
                        SoftBlockButton(
                            onClick = {
                                focusManager.clearFocus()
                                onCloseDrawer()
                            },
                            backgroundColor = palette.cardWhite,
                            pressedColor = palette.blockLight,
                            borderColor = palette.hairline,
                            cornerRadius = 14.dp,
                            sound = BlockSound.BACK,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("drawer_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_close_drawer),
                                tint = palette.inkPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.drawer_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.inkPrimary,
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.blockLight)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = stringResource(R.string.drawer_apps_count, state.totalInstalledCount),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Smooth white search pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.cardWhite)
                    .border(1.dp, palette.hairline, RoundedCornerShape(18.dp))
                    .padding(start = 16.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (state.searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.drawer_search_placeholder),
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.inkTertiary,
                        )
                    }
                    BasicTextField(
                        value = state.searchQuery,
                        onValueChange = {
                            if (it.length != state.searchQuery.length) {
                                soundEngine?.playWheelTick()
                            }
                            onSearchQueryChange(it)
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.inkPrimary),
                        cursorBrush = SolidColor(palette.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(
                            onGo = {
                                if (firstSearchMatch != null) {
                                    focusManager.clearFocus()
                                    soundEngine?.playOpen()
                                    onLaunchApp(firstSearchMatch)
                                }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .testTag("drawer_search_input"),
                    )
                }

                if (state.searchQuery.isNotEmpty()) {
                    SoftBlockButton(
                        onClick = onClearSearch,
                        backgroundColor = palette.blockLight,
                        cornerRadius = 12.dp,
                        sound = BlockSound.BACK,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("drawer_clear_search_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Smooth horizontal category pills
            if (state.availableCategories.size > 1) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CategoryFilterChip(
                        label = stringResource(R.string.drawer_all_categories),
                        selected = state.selectedCategory == null,
                        onClick = { onSelectCategory(null) },
                        testTag = "category_chip_all",
                    )
                    for (cat in state.availableCategories) {
                        CategoryFilterChip(
                            label = cat.label,
                            selected = state.selectedCategory == cat,
                            onClick = { onSelectCategory(cat) },
                            testTag = "category_chip_${cat.name.lowercase()}",
                        )
                    }
                }
            }
        }

        // Clean categorized open grid of round themed app icons (Zero big boxes!)
        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.drawer_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkSecondary,
                    )
                }
            }

            state.categorySections.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.drawer_no_matches_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.inkPrimary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.drawer_no_matches_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkSecondary,
                        textAlign = TextAlign.Center,
                    )
                    if (state.searchQuery.isNotEmpty() || state.selectedCategory != null) {
                        Spacer(modifier = Modifier.height(18.dp))
                        SoftBlockButton(
                            onClick = {
                                onClearSearch()
                                onSelectCategory(null)
                            },
                            backgroundColor = palette.accent,
                            pressedColor = palette.accentBright,
                            cornerRadius = 14.dp,
                            sound = BlockSound.BACK,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("empty_search_clear_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.drawer_clear_filter),
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.onAccent,
                                modifier = Modifier.padding(horizontal = 22.dp),
                            )
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("drawer_apps_list"),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 6.dp,
                        bottom = 36.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    items(
                        items = state.categorySections,
                        key = { it.category.name },
                    ) { section ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            // Airy category header (like File Manager screenshot!)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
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
                                        text = section.category.label,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = palette.inkPrimary,
                                    )
                                }
                                Text(
                                    text = "${section.apps.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.inkTertiary,
                                )
                            }

                            // Open round-icon grid inside each category
                            val rows = section.apps.chunked(columns)
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                for (rowApps in rows) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        for (app in rowApps) {
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .combinedClickable(
                                                        onClick = {
                                                            focusManager.clearFocus()
                                                            soundEngine?.playOpen()
                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onLaunchApp(app)
                                                        },
                                                        onLongClick = {
                                                            soundEngine?.playClick()
                                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            onLongPressApp(app)
                                                        },
                                                    )
                                                    .padding(vertical = 6.dp, horizontal = 2.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                            ) {
                                                Box(contentAlignment = Alignment.TopEnd) {
                                                    RoundThemedAppIcon(
                                                        app = app,
                                                        size = iconSize,
                                                    )
                                                    if (app.isInSuitcase) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(11.dp)
                                                                .clip(CircleShape)
                                                                .background(palette.canvas)
                                                                .padding(2.dp)
                                                                .clip(CircleShape)
                                                                .background(palette.accent),
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(7.dp))
                                                Text(
                                                    text = app.displayLabel,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontSize = 11.5.sp,
                                                        lineHeight = 14.sp,
                                                        fontWeight = if (app.isPinned) FontWeight.SemiBold else FontWeight.Medium,
                                                    ),
                                                    color = palette.inkPrimary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center,
                                                )
                                            }
                                        }
                                        repeat(columns - rowApps.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(
                                color = palette.hairline,
                                thickness = 1.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val palette = LocalBlockitPalette.current
    SoftBlockButton(
        onClick = onClick,
        backgroundColor = if (selected) palette.heroDark else palette.cardWhite,
        pressedColor = if (selected) palette.heroDarkPressed else palette.blockLight,
        borderColor = if (selected) null else palette.hairline,
        cornerRadius = 20.dp,
        sound = BlockSound.CLICK,
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) palette.heroDarkText else palette.inkSecondary,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}
