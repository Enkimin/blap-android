/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2024, 2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.home.impl.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.tokens.generated.CompoundIcons
import io.element.android.features.home.impl.R
import io.element.android.features.home.impl.contentType
import io.element.android.features.home.impl.filters.RoomListFilter
import io.element.android.features.home.impl.filters.RoomListFiltersEmptyStateResources
import io.element.android.features.home.impl.filters.RoomListFiltersState
import io.element.android.features.home.impl.filters.aRoomListFiltersState
import io.element.android.features.home.impl.filters.selection.FilterSelectionState
import io.element.android.features.home.impl.model.RoomListRoomSummary
import io.element.android.features.home.impl.model.RoomSummaryDisplayType
import io.element.android.features.home.impl.roomlist.BlapGroup
import io.element.android.features.home.impl.roomlist.BlapSection
import io.element.android.features.home.impl.roomlist.RoomListBanner
import io.element.android.features.home.impl.roomlist.RoomListContentState
import io.element.android.features.home.impl.roomlist.RoomListContentStatePreviewParam
import io.element.android.features.home.impl.roomlist.RoomListEvent
import io.element.android.features.home.impl.roomlist.SecurityBannerState
import io.element.android.features.home.impl.roomlist.blapDraggableRoomSections
import io.element.android.features.home.impl.roomlist.buildBlapSections
import io.element.android.features.home.impl.roomlist.moveBlapRoom
import io.element.android.features.home.impl.roomlist.toRoomListBanner
import io.element.android.features.home.impl.spacefilters.SpaceFiltersState
import io.element.android.features.home.impl.spacefilters.anUnselectedSpaceFiltersState
import io.element.android.libraries.designsystem.components.dialogs.TextFieldDialog
import io.element.android.libraries.designsystem.preview.ElementPreview
import io.element.android.libraries.designsystem.preview.PreviewsDayNight
import io.element.android.libraries.designsystem.theme.components.Button
import io.element.android.libraries.designsystem.theme.components.ButtonSize
import io.element.android.libraries.designsystem.theme.components.HorizontalDivider
import io.element.android.libraries.designsystem.theme.components.Icon
import io.element.android.libraries.designsystem.theme.components.IconSource
import io.element.android.libraries.designsystem.theme.components.Text
import io.element.android.libraries.designsystem.utils.OnVisibleRangeChangeEffect
import io.element.android.libraries.fullscreenintent.api.FullScreenIntentPermissionsEvent
import io.element.android.libraries.matrix.api.core.RoomId
import io.element.android.libraries.push.api.battery.BatteryOptimizationEvent
import io.element.android.libraries.ui.strings.CommonStrings
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun RoomListContentView(
    contentState: RoomListContentState,
    filtersState: RoomListFiltersState,
    spaceFiltersState: SpaceFiltersState,
    lazyListState: LazyListState,
    hideInvitesAvatars: Boolean,
    eventSink: (RoomListEvent) -> Unit,
    onSetUpRecoveryClick: () -> Unit,
    onConfirmRecoveryKeyClick: () -> Unit,
    onRoomClick: (RoomListRoomSummary) -> Unit,
    onCreateRoomClick: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    when (contentState) {
        is RoomListContentState.Skeleton -> {
            SkeletonView(
                modifier = modifier,
                count = contentState.count,
                contentPadding = contentPadding,
            )
        }
        is RoomListContentState.Empty -> {
            EmptyView(
                modifier = modifier.padding(contentPadding),
                state = contentState,
                eventSink = eventSink,
                onSetUpRecoveryClick = onSetUpRecoveryClick,
                onConfirmRecoveryKeyClick = onConfirmRecoveryKeyClick,
                onCreateRoomClick = onCreateRoomClick,
            )
        }
        is RoomListContentState.Rooms -> {
            RoomsView(
                modifier = modifier,
                state = contentState,
                hideInvitesAvatars = hideInvitesAvatars,
                filtersState = filtersState,
                spaceFiltersState = spaceFiltersState,
                eventSink = eventSink,
                onSetUpRecoveryClick = onSetUpRecoveryClick,
                onConfirmRecoveryKeyClick = onConfirmRecoveryKeyClick,
                onRoomClick = onRoomClick,
                lazyListState = lazyListState,
                contentPadding = contentPadding,
            )
        }
    }
}

@Composable
private fun SkeletonView(
    count: Int,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
    ) {
        repeat(count) { index ->
            item {
                RoomSummaryPlaceholderRow()
                if (index != count - 1) {
                    HorizontalDivider()
                }
            }
        }
    }
}

/**
 * Ref: https://www.figma.com/design/pDlJZGBsri47FNTXMnEdXB/Compound-Android-Templates?node-id=8-4656
 */
@Composable
private fun EmptyView(
    state: RoomListContentState.Empty,
    eventSink: (RoomListEvent) -> Unit,
    onSetUpRecoveryClick: () -> Unit,
    onConfirmRecoveryKeyClick: () -> Unit,
    onCreateRoomClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        val text = buildString {
            append(stringResource(R.string.screen_roomlist_empty_title))
            append("\n")
            append(stringResource(R.string.screen_roomlist_empty_message))
        }
        EmptyScaffold(
            title = null,
            subtitle = text,
            bottomPart = {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    text = stringResource(CommonStrings.action_start_chat),
                    leadingIcon = IconSource.Vector(CompoundIcons.Chat()),
                    onClick = onCreateRoomClick,
                )
            },
            modifier = Modifier.align(Alignment.Center),
        )
        RoomListBannerContainer(
            banner = state.securityBannerState.toRoomListBanner(),
        ) { banner ->
            RoomListBannerView(
                banner = banner,
                onActionClick = {
                    when (banner) {
                        RoomListBanner.SetUpRecovery -> onSetUpRecoveryClick()
                        RoomListBanner.RecoveryKeyConfirmation -> onConfirmRecoveryKeyClick()
                        else -> Unit
                    }
                },
                onDismissClick = { eventSink(RoomListEvent.DismissBanner) },
            )
        }
    }
}

@Composable
private fun RoomsView(
    state: RoomListContentState.Rooms,
    hideInvitesAvatars: Boolean,
    filtersState: RoomListFiltersState,
    spaceFiltersState: SpaceFiltersState,
    eventSink: (RoomListEvent) -> Unit,
    onSetUpRecoveryClick: () -> Unit,
    onConfirmRecoveryKeyClick: () -> Unit,
    onRoomClick: (RoomListRoomSummary) -> Unit,
    contentPadding: PaddingValues,
    lazyListState: LazyListState,
    modifier: Modifier = Modifier,
) {
    val isSpaceFilterSelected = spaceFiltersState is SpaceFiltersState.Selected
    val hasAnyFilterSelected = filtersState.hasAnyFilterSelected || isSpaceFilterSelected
    if (state.summaries.isEmpty() && hasAnyFilterSelected) {
        EmptyViewForFilterStates(
            selectedFilters = filtersState.selectedFilters(),
            isSpaceFilterSelected = isSpaceFilterSelected,
            modifier = modifier.fillMaxSize()
        )
    } else {
        RoomsViewList(
            state = state,
            hideInvitesAvatars = hideInvitesAvatars,
            eventSink = eventSink,
            onSetUpRecoveryClick = onSetUpRecoveryClick,
            onConfirmRecoveryKeyClick = onConfirmRecoveryKeyClick,
            onRoomClick = onRoomClick,
            contentPadding = contentPadding,
            lazyListState = lazyListState,
            modifier = modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun RoomsViewList(
    state: RoomListContentState.Rooms,
    hideInvitesAvatars: Boolean,
    eventSink: (RoomListEvent) -> Unit,
    onSetUpRecoveryClick: () -> Unit,
    onConfirmRecoveryKeyClick: () -> Unit,
    onRoomClick: (RoomListRoomSummary) -> Unit,
    contentPadding: PaddingValues,
    lazyListState: LazyListState,
    modifier: Modifier = Modifier,
) {
    // Blap: precedence is security > app-update > the rest; at most one banner renders.
    val blapShowUpdateBanner = state.blapUpdateBanner != null && state.securityBannerState == SecurityBannerState.None
    val banner = if (blapShowUpdateBanner) null else state.toRoomListBanner()
    // The banner slot must never be 0px high, else the LazyColumn considers that it is not visible and it is
    // removed from the composition. A new banner would then be added above the visible area of the list.
    val bannerSlotMinHeight = with(LocalDensity.current) { 1.toDp() }
    OnVisibleRangeChangeEffect(lazyListState) { visibleRange ->
        // The first item of the list is the banner slot, remove it to get the range of the rooms
        val roomsRange = (visibleRange.first - 1).coerceAtLeast(0)..<visibleRange.last
        eventSink(RoomListEvent.UpdateVisibleRange(roomsRange))
    }
    // Blap: Discord-style sections. Invites/knocks render on top, ungrouped; then
    // Text / Voice / DM sections (desktop order, Home included) with collapsible
    // headers and inline voice members.
    // Blap: arrange mode keeps its own copy of the order. A drag writes it right away, so the
    // list is already reordered on the next frame (the reorderable library expects that; going
    // through the presenter and back was a frame late and made the dragged row snap back).
    // It is null until the first move and dropped when the mode ends, and room list updates
    // coming from the presenter during a drag do not touch it.
    var blapArrangedOrder by remember(state.blapReorderMode) { mutableStateOf<List<RoomId>?>(null) }
    val blapManualOrder = blapArrangedOrder.takeIf { state.blapReorderMode } ?: state.blapManualOrder
    val (blapSpecial, blapSections) = remember(
        state.summaries,
        state.blapVoiceRoomIds,
        state.blapCollapsedSections,
        blapManualOrder,
        state.blapDmStarredOnly,
        state.blapInSpace,
        state.blapGroups,
        state.blapRoomGroups,
        state.blapSectionOrder,
    ) {
        buildBlapSections(
            state.summaries,
            state.blapVoiceRoomIds,
            state.blapCollapsedSections,
            blapManualOrder,
            state.blapDmStarredOnly,
            state.blapInSpace,
            state.blapGroups,
            state.blapRoomGroups,
            state.blapSectionOrder,
        )
    }
    // Blap: user-group dialogs (create / rename) — Compose dialogs, so they can live here.
    var blapCreateGroup by remember { mutableStateOf(false) }
    var blapRenameGroup by remember { mutableStateOf<BlapGroup?>(null) }
    if (blapCreateGroup) {
        TextFieldDialog(
            title = stringResource(CommonStrings.blap_new_group),
            value = "",
            placeholder = stringResource(CommonStrings.blap_group_name),
            validation = { !it.isNullOrBlank() },
            onSubmit = { name ->
                blapCreateGroup = false
                eventSink(RoomListEvent.BlapCreateGroup(name))
            },
            onDismissRequest = { blapCreateGroup = false },
        )
    }
    blapRenameGroup?.let { group ->
        TextFieldDialog(
            title = stringResource(CommonStrings.blap_rename_group),
            value = group.name,
            placeholder = stringResource(CommonStrings.blap_group_name),
            validation = { !it.isNullOrBlank() },
            onSubmit = { name ->
                blapRenameGroup = null
                eventSink(RoomListEvent.BlapRenameGroup(group.id, name))
            },
            onDismissRequest = { blapRenameGroup = null },
        )
    }
    // Blap: drag-to-arrange. A room moves within its own section (built-in or user group);
    // dragging it over another section changes nothing, it settles back where it was.
    val blapDraggableSections = remember(blapSections) { blapDraggableRoomSections(blapSections) }
    val blapFlatRoomIds = remember(blapSections) { blapSections.flatMap { entry -> entry.rooms.map { it.roomId } } }
    val blapReorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        val fromId = (from.key as? String)?.let(::RoomId) ?: return@rememberReorderableLazyListState
        val toId = (to.key as? String)?.let(::RoomId) ?: return@rememberReorderableLazyListState
        moveBlapRoom(blapFlatRoomIds, blapDraggableSections, fromId, toId)?.let { blapArrangedOrder = it }
    }
    val blapEventSink by rememberUpdatedState(eventSink)
    // Save once the finger is up (and again if a last move lands after that).
    LaunchedEffect(state.blapReorderMode) {
        if (!state.blapReorderMode) return@LaunchedEffect
        snapshotFlow { blapArrangedOrder.takeIf { !blapReorderableState.isAnyItemDragging } }
            .filterNotNull()
            .distinctUntilChanged()
            .collect { order -> blapEventSink(RoomListEvent.BlapSetRoomOrder(order)) }
    }
    val blapExitArrangeMode = {
        blapArrangedOrder?.let { order -> eventSink(RoomListEvent.BlapSetRoomOrder(order)) }
        eventSink(RoomListEvent.BlapSetReorderMode(false))
    }
    // System back leaves arrange mode instead of the screen.
    BackHandler(enabled = state.blapReorderMode, onBack = blapExitArrangeMode)
    Column(modifier = modifier) {
        // Blap: the arrange bar sits above the list, not in it, so Done is always in reach.
        if (state.blapReorderMode) {
            BlapArrangeBar(onDoneClick = blapExitArrangeMode)
        }
        LazyColumn(
            state = lazyListState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = contentPadding,
        ) {
            // The banner slot is always the first item of the list, even when there is no banner to display,
            // so that the rooms keep the same index when a banner is added or removed. Since the rooms do not
            // have a key, this is required to keep the scroll position.
            item {
                RoomListBannerContainer(
                    banner = banner,
                    modifier = Modifier.heightIn(min = bannerSlotMinHeight),
                ) { displayedBanner ->
                    RoomListBannerView(
                        banner = displayedBanner,
                        onActionClick = {
                            when (displayedBanner) {
                                RoomListBanner.SetUpRecovery -> onSetUpRecoveryClick()
                                RoomListBanner.RecoveryKeyConfirmation -> onConfirmRecoveryKeyClick()
                                RoomListBanner.FullScreenIntentPermission ->
                                    state.fullScreenIntentPermissionsState.eventSink(FullScreenIntentPermissionsEvent.OpenSettings)
                                RoomListBanner.BatteryOptimization ->
                                    state.batteryOptimizationState.eventSink(BatteryOptimizationEvent.RequestDisableOptimizations)
                                RoomListBanner.NewNotificationSound,
                                RoomListBanner.SwipeAvatar -> Unit
                            }
                        },
                        onDismissClick = {
                            when (displayedBanner) {
                                RoomListBanner.SetUpRecovery,
                                RoomListBanner.RecoveryKeyConfirmation -> eventSink(RoomListEvent.DismissBanner)
                                RoomListBanner.FullScreenIntentPermission ->
                                    state.fullScreenIntentPermissionsState.eventSink(FullScreenIntentPermissionsEvent.Dismiss)
                                RoomListBanner.BatteryOptimization -> state.batteryOptimizationState.eventSink(BatteryOptimizationEvent.Dismiss)
                                RoomListBanner.NewNotificationSound -> eventSink(RoomListEvent.DismissNewNotificationSoundBanner)
                                RoomListBanner.SwipeAvatar -> eventSink(RoomListEvent.DismissSwipeAvatarBanner)
                            }
                        },
                    )
                }
            }
            // Blap: in-app update banner. Shown instead of upstream's non-security banners
            // (see the `banner` computation above), below the always-present banner slot.
            if (blapShowUpdateBanner && state.blapUpdateBanner != null) {
                item(key = "blap_update_banner", contentType = "blap_update_banner") {
                    BlapUpdateBanner(
                        state = state.blapUpdateBanner,
                        onInstallClick = { eventSink(RoomListEvent.BlapInstallUpdate) },
                        onDismissClick = { eventSink(RoomListEvent.BlapDismissUpdate) },
                    )
                }
            }

            // Note: do not use a key for the LazyColumn, or the scroll will not behave as expected if a room
            // is moved to the top of the list.
            itemsIndexed(
                items = blapSpecial,
                contentType = { _, room -> room.contentType() },
            ) { index, room ->
                RoomSummaryRow(
                    room = room,
                    hideInviteAvatars = hideInvitesAvatars,
                    isInviteSeen = room.displayType == RoomSummaryDisplayType.INVITE &&
                        state.seenRoomInvites.contains(room.roomId),
                    showUnreadCount = state.showUnreadCount,
                    showAllActivity = state.showAllActivity,
                    onClick = onRoomClick,
                    eventSink = eventSink,
                )
                if (index != blapSpecial.lastIndex) {
                    HorizontalDivider()
                }
            }
            blapSections.forEachIndexed { sectionIndex, entry ->
                item(key = "blap_header_" + entry.key, contentType = "blap_section_header") {
                    BlapSectionHeader(
                        entry = entry,
                        onToggle = { eventSink(RoomListEvent.BlapToggleSection(entry.key)) },
                        starredOnly = state.blapDmStarredOnly,
                        // No starred view while arranging: every DM is listed then.
                        onToggleStarred = if (entry.section == BlapSection.Dm && !state.blapReorderMode) {
                            { eventSink(RoomListEvent.BlapToggleDmStarred) }
                        } else {
                            null
                        },
                        // Sections reorder from the header menu (desktop drags headers);
                        // user groups can also be renamed / deleted there.
                        menuActions = BlapSectionMenuActions(
                            canMoveUp = sectionIndex > 0,
                            canMoveDown = sectionIndex < blapSections.lastIndex,
                            onMoveUp = { eventSink(RoomListEvent.BlapMoveSection(entry.key, -1)) },
                            onMoveDown = { eventSink(RoomListEvent.BlapMoveSection(entry.key, +1)) },
                            onMarkAllAsRead = entry.rooms
                                .filter { it.displayType == RoomSummaryDisplayType.ROOM }
                                .map { it.roomId }
                                .takeIf { it.isNotEmpty() }
                                ?.let { roomIds -> { eventSink(RoomListEvent.BlapMarkRoomsAsRead(roomIds)) } },
                            onArrange = if (state.blapReorderMode) {
                                null
                            } else {
                                { eventSink(RoomListEvent.BlapSetReorderMode(true)) }
                            },
                            onRename = if (entry.isCustom) {
                                { blapRenameGroup = BlapGroup(entry.key, entry.title.orEmpty()) }
                            } else {
                                null
                            },
                            onDelete = if (entry.isCustom) {
                                { eventSink(RoomListEvent.BlapDeleteGroup(entry.key)) }
                            } else {
                                null
                            },
                        ),
                    )
                }
                if (entry.isCustom && entry.rooms.isEmpty() && !entry.isCollapsed) {
                    item(key = "blap_empty_" + entry.key, contentType = "blap_group_empty") {
                        Text(
                            text = stringResource(CommonStrings.blap_group_empty),
                            style = ElementTheme.typography.fontBodySmRegular,
                            color = ElementTheme.colors.textSecondary,
                            modifier = Modifier.padding(start = 32.dp, end = 16.dp, bottom = 8.dp),
                        )
                    }
                }
                itemsIndexed(
                    items = entry.rooms,
                    // Item keys make LazyColumn anchor the scroll to moved rooms, and give
                    // ReorderableItem's default animateItem a slide animation on every recency
                    // re-sort — together the "jitter while loading". Keys only exist for drag &
                    // drop, so use them (and ReorderableItem) exclusively in reorder mode.
                    key = if (state.blapReorderMode) {
                        { _, room -> room.roomId.value }
                    } else {
                        null
                    },
                    contentType = { _, room -> room.contentType() },
                ) { index, room ->
                    if (state.blapReorderMode) {
                        // Pending invites stay pinned on top of their section: not draggable.
                        val isDraggable = room.displayType == RoomSummaryDisplayType.ROOM
                        ReorderableItem(blapReorderableState, key = room.roomId.value, enabled = isDraggable) { isDragging ->
                            // Only the handle starts a drag, so dragging the row scrolls the list.
                            val handleModifier = Modifier.draggableHandle()
                            BlapSectionRoomRow(
                                room = room,
                                hideInvitesAvatars = hideInvitesAvatars,
                                state = state,
                                showDivider = index != entry.rooms.lastIndex,
                                onRoomClick = onRoomClick,
                                eventSink = eventSink,
                                arrangeHandle = if (isDraggable) {
                                    { BlapArrangeHandle(modifier = handleModifier) }
                                } else {
                                    null
                                },
                                modifier = if (isDragging) Modifier.background(ElementTheme.colors.bgSubtleSecondary) else Modifier,
                            )
                        }
                    } else {
                        BlapSectionRoomRow(
                            room = room,
                            hideInvitesAvatars = hideInvitesAvatars,
                            state = state,
                            showDivider = index != entry.rooms.lastIndex,
                            onRoomClick = onRoomClick,
                            eventSink = eventSink,
                        )
                    }
                }
            }
            // Blap: create a user group (rooms move in from their context menu).
            item(key = "blap_new_group", contentType = "blap_new_group") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { blapCreateGroup = true }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Icon(
                        imageVector = CompoundIcons.Plus(),
                        contentDescription = null,
                        tint = ElementTheme.colors.iconSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(CommonStrings.blap_new_group),
                        style = ElementTheme.typography.fontBodyMdMedium,
                        color = ElementTheme.colors.textSecondary,
                    )
                }
            }
        }
    }
}

/** Blap: pinned above the room list while arranging. */
@Composable
private fun BlapArrangeBar(
    onDoneClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ElementTheme.colors.bgSubtleSecondary),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        ) {
            Icon(
                imageVector = CompoundIcons.DragList(),
                contentDescription = null,
                tint = ElementTheme.colors.iconAccentPrimary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(CommonStrings.blap_arrange_channels),
                    style = ElementTheme.typography.fontBodyLgMedium,
                    color = ElementTheme.colors.textPrimary,
                )
                Text(
                    text = stringResource(CommonStrings.blap_arrange_hint),
                    style = ElementTheme.typography.fontBodySmRegular,
                    color = ElementTheme.colors.textSecondary,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Button(
                text = stringResource(CommonStrings.action_done),
                onClick = onDoneClick,
                size = ButtonSize.Small,
            )
        }
        HorizontalDivider()
    }
}

/** Blap: the only part of a row that starts a drag in arrange mode. */
@Composable
private fun BlapArrangeHandle(
    modifier: Modifier = Modifier,
) {
    Icon(
        imageVector = CompoundIcons.DragList(),
        contentDescription = stringResource(CommonStrings.blap_arrange_handle),
        tint = ElementTheme.colors.iconSecondary,
        modifier = modifier
            .size(48.dp)
            .padding(12.dp),
    )
}

@Composable
private fun BlapSectionRoomRow(
    room: RoomListRoomSummary,
    hideInvitesAvatars: Boolean,
    state: RoomListContentState.Rooms,
    showDivider: Boolean,
    onRoomClick: (RoomListRoomSummary) -> Unit,
    eventSink: (RoomListEvent) -> Unit,
    modifier: Modifier = Modifier,
    arrangeHandle: (@Composable () -> Unit)? = null,
) {
    Column(modifier = modifier) {
        RoomSummaryRow(
            room = room,
            hideInviteAvatars = hideInvitesAvatars,
            // DM invites are pinned into the DM section, so the seen-dot must work here too.
            isInviteSeen = room.displayType == RoomSummaryDisplayType.INVITE &&
                state.seenRoomInvites.contains(room.roomId),
            showUnreadCount = state.showUnreadCount,
            showAllActivity = state.showAllActivity,
            onClick = onRoomClick,
            blapArrangeHandle = arrangeHandle,
            eventSink = eventSink,
        )
        // Any room with an active call shows who's in it — not just classified
        // voice rooms (classification lags until the space was opened once).
        if (room.activeRoomCallParticipants.isNotEmpty()) {
            BlapVoiceMembersRow(
                participants = room.activeRoomCallParticipants,
                users = state.blapCallUsers,
            )
        }
        if (showDivider) {
            HorizontalDivider()
        }
    }
}

/**
 * Displays the [banner] at the top of the room list, and animates every change: when the banner is
 * dismissed, when it is replaced by another banner, and when a banner appears.
 * The size of the slot is animated, so that the items below it are not moved abruptly.
 *
 * @param banner the banner to display, or null if there is no banner to display.
 * @param modifier the modifier to apply to the slot.
 * @param content renders the given banner.
 */
@Composable
private fun RoomListBannerContainer(
    banner: RoomListBanner?,
    modifier: Modifier = Modifier,
    content: @Composable (RoomListBanner) -> Unit,
) {
    AnimatedContent(
        targetState = banner,
        // Fill the width so that only the height is animated
        modifier = modifier.fillMaxWidth(),
        transitionSpec = {
            fadeIn(tween(durationMillis = HALF_DURATION_MILLIS, delayMillis = HALF_DURATION_MILLIS)) togetherWith
                fadeOut(tween(durationMillis = HALF_DURATION_MILLIS)) using
                SizeTransform { _, _ -> tween(durationMillis = 2 * HALF_DURATION_MILLIS) }
        },
        contentAlignment = Alignment.Center,
        label = "RoomListBannerContainer",
    ) { targetBanner ->
        if (targetBanner != null) {
            content(targetBanner)
        }
    }
}

private const val HALF_DURATION_MILLIS = 150

@Composable
private fun RoomListBannerView(
    banner: RoomListBanner,
    onActionClick: () -> Unit,
    onDismissClick: () -> Unit,
) {
    when (banner) {
        RoomListBanner.SetUpRecovery -> SetUpRecoveryKeyBanner(
            onContinueClick = onActionClick,
            onDismissClick = onDismissClick,
        )
        RoomListBanner.RecoveryKeyConfirmation -> ConfirmRecoveryKeyBanner(
            onContinueClick = onActionClick,
            onDismissClick = onDismissClick,
        )
        RoomListBanner.FullScreenIntentPermission -> FullScreenIntentPermissionBanner(
            onActionClick = onActionClick,
            onDismissClick = onDismissClick,
        )
        RoomListBanner.BatteryOptimization -> BatteryOptimizationBanner(
            onActionClick = onActionClick,
            onDismissClick = onDismissClick,
        )
        RoomListBanner.NewNotificationSound -> NewNotificationSoundBanner(
            onDismissClick = onDismissClick,
        )
        RoomListBanner.SwipeAvatar -> SwipeAvatarBanner(
            onDismissClick = onDismissClick,
        )
    }
}

@Composable
private fun EmptyViewForFilterStates(
    selectedFilters: ImmutableList<RoomListFilter>,
    isSpaceFilterSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    val emptyStateResources = RoomListFiltersEmptyStateResources.fromSelectedFilters(selectedFilters, isSpaceFilterSelected) ?: return
    EmptyScaffold(
        title = stringResource(emptyStateResources.title),
        subtitle = stringResource(emptyStateResources.subtitle),
        modifier = modifier,
        bottomPart = {
            // Keep a spacer so that the content is not too low on the screen
            Spacer(modifier = Modifier.height(32.dp))
        }
    )
}

@Composable
private fun EmptyScaffold(
    title: String?,
    subtitle: String,
    modifier: Modifier = Modifier,
    bottomPart: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.padding(horizontal = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        title?.let {
            Text(
                text = title,
                style = ElementTheme.typography.fontHeadingMdBold,
                color = ElementTheme.colors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
        Text(
            text = subtitle,
            style = ElementTheme.typography.fontBodyLgRegular,
            color = ElementTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        bottomPart()
    }
}

@PreviewsDayNight
@Composable
internal fun RoomListContentViewPreview(@PreviewParameter(RoomListContentStatePreviewParam::class) state: RoomListContentState) = ElementPreview {
    RoomListContentView(
        contentState = state,
        filtersState = aRoomListFiltersState(
            filterSelectionStates = RoomListFilter.entries.map {
                FilterSelectionState(
                    filter = it,
                    isSelected = true
                )
            }
        ),
        spaceFiltersState = anUnselectedSpaceFiltersState(),
        hideInvitesAvatars = false,
        eventSink = {},
        onSetUpRecoveryClick = {},
        onConfirmRecoveryKeyClick = {},
        onRoomClick = {},
        onCreateRoomClick = {},
        lazyListState = rememberLazyListState(),
        contentPadding = PaddingValues(0.dp),
    )
}
