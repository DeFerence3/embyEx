/*
 * Copyright (c) 2026 Abhishek Krishnan T R aka Deference. All rights reserved.
 */

package app.deference.embycl.ui.screens.settings.home.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.foundation.style.graphicsLayer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import app.deference.embycl.domain.model.home.HomeCardSize
import app.deference.embycl.domain.model.home.HomeLayoutSync
import app.deference.embycl.domain.model.home.HomeTop
import app.deference.embycl.ui.core.LocalKoasty
import app.deference.embycl.ui.core.components.DetailTopBar
import app.deference.embycl.ui.core.components.ExpressiveLoading
import app.deference.embycl.ui.core.components.InfoHeader
import app.deference.embycl.ui.core.components.ItemPosition
import app.deference.embycl.ui.core.focusRing
import app.deference.embycl.ui.screens.settings.components.SettingsChoiceGroup
import app.deference.embycl.ui.screens.settings.home.HomeLayoutSettingsAction
import app.deference.embycl.ui.screens.settings.home.HomeLayoutSettingsState
import embyex.shared.generated.resources.Res
import embyex.shared.generated.resources.home_edit
import embyex.shared.generated.resources.home_edit_card_comfortable
import embyex.shared.generated.resources.home_edit_card_large
import embyex.shared.generated.resources.home_edit_card_size
import embyex.shared.generated.resources.home_edit_device_only
import embyex.shared.generated.resources.home_edit_hint
import embyex.shared.generated.resources.home_edit_local_only
import embyex.shared.generated.resources.home_edit_reset
import embyex.shared.generated.resources.home_edit_saved
import embyex.shared.generated.resources.home_edit_saving
import embyex.shared.generated.resources.home_edit_sections
import embyex.shared.generated.resources.home_edit_top
import embyex.shared.generated.resources.home_edit_top_continue
import embyex.shared.generated.resources.home_edit_top_off
import embyex.shared.generated.resources.home_notice_layout_reset
import embyex.shared.generated.resources.home_notice_undo_hint
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * Edit Home as a Settings page: one centred column (max 680 dp) at every window size, like the rest of Settings.
 * A small preview of Home sits on top and follows every change, which applies at once; "Reset to default" offers Undo
 * in a toast.
 */
@Composable
internal fun HomeLayoutSettingsContent(
    state: HomeLayoutSettingsState,
    onAction: (HomeLayoutSettingsAction) -> Unit,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val koasty = LocalKoasty.current
    val currentOnAction by rememberUpdatedState(newValue = onAction)
    LaunchedEffect(key1 = state.resetNotice) {
        if (!state.resetNotice) return@LaunchedEffect
        val title = getString(resource = Res.string.home_notice_layout_reset)
        val hint = getString(resource = Res.string.home_notice_undo_hint)
        koasty.show(
            title = title,
            message = hint,
            onClick = {
                koasty.dismiss()
                currentOnAction(HomeLayoutSettingsAction.UndoReset)
            },
        )
        // Acknowledged last: it changes this effect's key, which cancels the effect.
        currentOnAction(HomeLayoutSettingsAction.ResetNoticeShown)
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            DetailTopBar(
                title = stringResource(resource = Res.string.home_edit),
                onBack = onBack,
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues = padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (state.isLoading) {
                ExpressiveLoading(modifier = Modifier.align(alignment = Alignment.Center))
            } else {
                LayoutList(
                    state = state,
                    onAction = onAction,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationStyleApi::class)
@Composable
private fun LayoutList(
    state: HomeLayoutSettingsState,
    onAction: (HomeLayoutSettingsAction) -> Unit,
) {
    val hapticFeedback = LocalHapticFeedback.current
    val lazyListState = rememberLazyListState()
    var list by remember{ mutableStateOf(state.rows) }
    val reorderableLazyListState = rememberReorderableLazyListState(lazyListState) { from, to ->
        list = list.toMutableList().apply {
            val itemsBeforeSections = 6
            val fromIndex = (from.index - itemsBeforeSections).coerceIn(0,list.size-1)
            val toIndex = (to.index - itemsBeforeSections).coerceIn(0,list.size-1)
            val element = removeAt(fromIndex)
            add(toIndex, element)
            val up = fromIndex > toIndex
            onAction(
                HomeLayoutSettingsAction.MoveSection(
                    key = element.key,
                    up = up,
                ),
            )
        }
        hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 680.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(all = 20.dp),
        verticalArrangement = Arrangement.spacedBy(space = 3.dp),
        state = lazyListState
    ) {
        item(key = "preview") {
            HomeLayoutPreview(
                top = state.top,
                cardSize = state.cardSize,
                rows = state.rows,
                modifier = Modifier.padding(bottom = 20.dp),
            )
        }

        item(key = "intro") {
            Column(verticalArrangement = Arrangement.spacedBy(space = 12.dp)) {
                Text(
                    text = stringResource(resource = Res.string.home_edit_hint),
                    style = MaterialTheme.typography.bodyLarge,
                )
                //SyncLine(sync = state.sync)
            }
        }
        item(key = "carousal") {
            CarouselSettings()
        }
        item(key = "top") {
            SettingsChoiceGroup(
                title = stringResource(resource = Res.string.home_edit_top),
                options = listOf(
                    HomeTop.ContinueWatching to stringResource(Res.string.home_edit_top_continue),
                    HomeTop.Off to stringResource(Res.string.home_edit_top_off),
                ),
                selected = state.top,
                onSelect = { onAction(HomeLayoutSettingsAction.SetTop(top = it)) },
                modifier = Modifier.padding(top = 28.dp),
            )
        }
        item(key = "card-size") {
            SettingsChoiceGroup(
                title = stringResource(resource = Res.string.home_edit_card_size),
                options = listOf(
                    HomeCardSize.Comfortable to stringResource(resource = Res.string.home_edit_card_comfortable),
                    HomeCardSize.Large to stringResource(resource = Res.string.home_edit_card_large),
                ),
                selected = state.cardSize,
                onSelect = { onAction(HomeLayoutSettingsAction.SetCardSize(size = it)) },
                modifier = Modifier.padding(top = 28.dp),
            )
        }
        item(key = "sections-title") {
            InfoHeader(
                title = stringResource(resource = Res.string.home_edit_sections),
                onRefresh = null,
                modifier = Modifier.padding(
                    top = 28.dp,
                    bottom = 8.dp,
                ),
            )
        }

        itemsIndexed(
            items = list,
            key = { _, row -> row.key },
        ) { index, row ->
            ReorderableItem(reorderableLazyListState,row.key){ isDragging ->
                val scale by animateFloatAsState(
                    targetValue = if (isDragging) 1.08f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "dragScale"
                )
                HomeLayoutSectionRow(
                    row = row,
                    shape = ItemPosition.of(
                        index = index,
                        lastIndex = list.lastIndex,
                    ).shape,
                    onToggle = { onAction(HomeLayoutSettingsAction.ToggleSection(key = row.key)) },
                    modifier = Modifier
                        .zIndex(if (isDragging) 100f else 0f) // draw above all
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        },
                    onDragStarted = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                    },
                    onDragStopped = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureEnd)
                    },
                )
            }
        }
        item(key = "reset") {
            OutlinedButton(
                onClick = { onAction(HomeLayoutSettingsAction.Reset) },
                modifier = Modifier
                    .padding(top = 28.dp)
                    .heightIn(min = 48.dp)
                    .focusRing(shape = CircleShape),
            ) {
                Icon(
                    imageVector = Icons.Outlined.RestartAlt,
                    contentDescription = null,
                )
                Text(
                    text = stringResource(resource = Res.string.home_edit_reset),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun SyncLine(sync: HomeLayoutSync) {
    val (icon, text) = when (sync) {
        HomeLayoutSync.Saved -> Icons.Outlined.CloudDone to stringResource(resource = Res.string.home_edit_saved)
        HomeLayoutSync.Saving -> Icons.Outlined.Sync to stringResource(resource = Res.string.home_edit_saving)
        HomeLayoutSync.LocalOnly -> Icons.Outlined.Smartphone to stringResource(resource = Res.string.home_edit_local_only)
        HomeLayoutSync.DeviceOnly -> Icons.Outlined.Smartphone to stringResource(resource = Res.string.home_edit_device_only)
    }
    Row(
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(size = 18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
