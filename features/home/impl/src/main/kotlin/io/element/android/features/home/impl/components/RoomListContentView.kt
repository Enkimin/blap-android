/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2024, 2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.home.impl.components

import androidx.annotation.StringRes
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import io.element.android.features.home.impl.roomlist.RoomListContentState
import io.element.android.features.home.impl.roomlist.RoomListContentStateProvider
import io.element.android.features.home.impl.roomlist.RoomListEvent
import io.element.android.features.home.impl.roomlist.SecurityBannerState
import io.element.android.features.home.impl.roomlist.buildBlapSections
import io.element.android.features.home.impl.spacefilters.SpaceFiltersState
import io.element.android.features.home.impl.spacefilters.anUnselectedSpaceFiltersState
import io.element.android.libraries.designsystem.components.dialogs.TextFieldDialog
import io.element.android.libraries.designsystem.preview.ElementPreview
import io.element.android.libraries.designsystem.preview.PreviewsDayNight
import io.element.android.libraries.designsystem.theme.components.Button
import io.element.android.libraries.designsystem.theme.components.HorizontalDivider
import io.element.android.libraries.designsystem.theme.components.Icon
import io.element.android.libraries.designsystem.theme.components.IconSource
import io.element.android.libraries.designsystem.theme.components.Text
import io.element.android.libraries.designsystem.theme.components.TextButton
import io.element.android.libraries.designsystem.utils.OnVisibleRangeChangeEffect
import io.element.android.libraries.matrix.api.core.RoomId
import io.element.android.libraries.ui.strings.CommonStrings
import kotlinx.collections.immutable.ImmutableList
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
        EmptyScaffold(
            title = R.string.screen_roomlist_empty_title,
            subtitle = R.string.screen_roomlist_empty_message,
            action = {
                Button(
                    text = stringResource(CommonStrings.action_start_chat),
                    leadingIcon = IconSource.Vector(CompoundIcons.Compose()),
                    onClick = onCreateRoomClick,
                )
            },
            modifier = Modifier.align(Alignment.Center),
        )
        Box {
            when (state.securityBannerState) {
                SecurityBannerState.SetUpRecovery -> {
                    SetUpRecoveryKeyBanner(
                        onContinueClick = onSetUpRecoveryClick,
                        onDismissClick = { eventSink(RoomListEvent.DismissBanner) },
                    )
                }
                SecurityBannerState.RecoveryKeyConfirmation -> {
                    ConfirmRecoveryKeyBanner(
                        onContinueClick = onConfirmRecoveryKeyClick,
                        onDismissClick = { eventSink(RoomListEvent.DismissBanner) },
                    )
                }
                SecurityBannerState.None -> Unit
            }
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
    OnVisibleRangeChangeEffect(lazyListState) { visibleRange ->
        eventSink(RoomListEvent.UpdateVisibleRange(visibleRange))
    }
    // Blap: Discord-style sections. Invites/knocks render on top, ungrouped; then
    // Text / Voice / DM sections (desktop order, Home included) with collapsible
    // headers and inline voice members.
    val (blapSpecial, blapSections) = remember(
        state.summaries,
        state.blapVoiceRoomIds,
        state.blapCollapsedSections,
        state.blapManualOrder,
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
            state.blapManualOrder,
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
    // Blap: long-press-drag manual reordering, constrained to within a section.
    val blapSectionByRoom = remember(blapSections) {
        blapSections.flatMap { entry -> entry.rooms.map { it.roomId.value to entry.section } }.toMap()
    }
    val blapFlatRoomIds = remember(blapSections) { blapSections.flatMap { entry -> entry.rooms.map { it.roomId.value } } }
    val blapReorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        val fromKey = from.key as? String ?: return@rememberReorderableLazyListState
        val toKey = to.key as? String ?: return@rememberReorderableLazyListState
        val fromSection = blapSectionByRoom[fromKey] ?: return@rememberReorderableLazyListState
        if (fromSection != blapSectionByRoom[toKey]) return@rememberReorderableLazyListState
        val ids = blapFlatRoomIds.toMutableList()
        val fromIndex = ids.indexOf(fromKey)
        val toIndex = ids.indexOf(toKey)
        if (fromIndex < 0 || toIndex < 0) return@rememberReorderableLazyListState
        ids.add(toIndex, ids.removeAt(fromIndex))
        eventSink(RoomListEvent.BlapSetRoomOrder(ids.map { RoomId(it) }))
    }
    LazyColumn(
        state = lazyListState,
        modifier = modifier,
        contentPadding = contentPadding,
    ) {
        when (state.securityBannerState) {
            SecurityBannerState.SetUpRecovery -> {
                item {
                    SetUpRecoveryKeyBanner(
                        onContinueClick = onSetUpRecoveryClick,
                        onDismissClick = { eventSink(RoomListEvent.DismissBanner) },
                    )
                }
            }
            SecurityBannerState.RecoveryKeyConfirmation -> {
                item {
                    ConfirmRecoveryKeyBanner(
                        onContinueClick = onConfirmRecoveryKeyClick,
                        onDismissClick = { eventSink(RoomListEvent.DismissBanner) },
                    )
                }
            }
            // Banner precedence (top-to-bottom): app-update > full-screen-intent >
            // battery-optimization > new-notification-sound. At most one renders at a time.
            SecurityBannerState.None -> when {
                state.blapUpdateBanner != null -> {
                    item(key = "blap_update_banner", contentType = "blap_update_banner") {
                        BlapUpdateBanner(
                            state = state.blapUpdateBanner,
                            onInstallClick = { eventSink(RoomListEvent.BlapInstallUpdate) },
                            onDismissClick = { eventSink(RoomListEvent.BlapDismissUpdate) },
                        )
                    }
                }
                state.fullScreenIntentPermissionsState.shouldDisplayBanner -> {
                    item {
                        FullScreenIntentPermissionBanner(state = state.fullScreenIntentPermissionsState)
                    }
                }
                state.batteryOptimizationState.shouldDisplayBanner -> {
                    item {
                        BatteryOptimizationBanner(state = state.batteryOptimizationState)
                    }
                }
                state.showNewNotificationSoundBanner -> {
                    item {
                        NewNotificationSoundBanner(
                            onDismissClick = { eventSink(RoomListEvent.DismissNewNotificationSoundBanner) },
                        )
                    }
                }
            }
        }

        // Blap: drag-to-arrange banner while reorder mode is active.
        if (state.blapReorderMode) {
            item(key = "blap_reorder_banner", contentType = "blap_reorder_banner") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ElementTheme.colors.bgSubtleSecondary)
                        .padding(start = 16.dp, end = 8.dp),
                ) {
                    Text(
                        text = "Drag rooms to arrange",
                        style = ElementTheme.typography.fontBodyMdMedium,
                        color = ElementTheme.colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        text = stringResource(CommonStrings.action_done),
                        onClick = { eventSink(RoomListEvent.BlapSetReorderMode(false)) },
                    )
                }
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
                    onToggleStarred = if (entry.section == BlapSection.Dm) {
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
                    ReorderableItem(blapReorderableState, key = room.roomId.value) { isDragging ->
                        BlapSectionRoomRow(
                            room = room,
                            hideInvitesAvatars = hideInvitesAvatars,
                            state = state,
                            showDivider = index != entry.rooms.lastIndex,
                            onRoomClick = onRoomClick,
                            eventSink = eventSink,
                            // In reorder mode the whole row is the drag handle (long-press
                            // drag conflicted with the row's context menu).
                            modifier = Modifier
                                .draggableHandle()
                                .then(if (isDragging) Modifier.background(ElementTheme.colors.bgSubtleSecondary) else Modifier),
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

@Composable
private fun BlapSectionRoomRow(
    room: RoomListRoomSummary,
    hideInvitesAvatars: Boolean,
    state: RoomListContentState.Rooms,
    showDivider: Boolean,
    onRoomClick: (RoomListRoomSummary) -> Unit,
    eventSink: (RoomListEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        RoomSummaryRow(
            room = room,
            hideInviteAvatars = hideInvitesAvatars,
            // DM invites are pinned into the DM section, so the seen-dot must work here too.
            isInviteSeen = room.displayType == RoomSummaryDisplayType.INVITE &&
                state.seenRoomInvites.contains(room.roomId),
            showUnreadCount = state.showUnreadCount,
            onClick = onRoomClick,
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

@Composable
private fun EmptyViewForFilterStates(
    selectedFilters: ImmutableList<RoomListFilter>,
    isSpaceFilterSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    val emptyStateResources = RoomListFiltersEmptyStateResources.fromSelectedFilters(selectedFilters, isSpaceFilterSelected) ?: return
    EmptyScaffold(
        title = emptyStateResources.title,
        subtitle = emptyStateResources.subtitle,
        modifier = modifier,
    )
}

@Composable
private fun EmptyScaffold(
    @StringRes title: Int,
    @StringRes subtitle: Int,
    modifier: Modifier = Modifier,
    action: @Composable (ColumnScope.() -> Unit)? = null,
) {
    Column(
        modifier = modifier.padding(horizontal = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(title),
            style = ElementTheme.typography.fontHeadingMdBold,
            color = ElementTheme.colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(subtitle),
            style = ElementTheme.typography.fontBodyLgRegular,
            color = ElementTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(32.dp))
        action?.invoke(this)
    }
}

@PreviewsDayNight
@Composable
internal fun RoomListContentViewPreview(@PreviewParameter(RoomListContentStateProvider::class) state: RoomListContentState) = ElementPreview {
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
