/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2023-2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.home.impl.roomlist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.tokens.generated.CompoundIcons
import io.element.android.features.home.impl.R
import io.element.android.libraries.designsystem.components.list.ListItemContent
import io.element.android.libraries.designsystem.preview.ElementPreview
import io.element.android.libraries.designsystem.preview.PreviewsDayNight
import io.element.android.libraries.designsystem.theme.components.IconSource
import io.element.android.libraries.designsystem.theme.components.ListItem
import io.element.android.libraries.designsystem.theme.components.ListItemStyle
import io.element.android.libraries.designsystem.theme.components.ModalBottomSheet
import io.element.android.libraries.designsystem.theme.components.Text
import io.element.android.libraries.matrix.api.core.RoomId
import io.element.android.libraries.ui.strings.CommonStrings
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomListContextMenu(
    contextMenu: RoomListState.ContextMenu.Shown,
    canReportRoom: Boolean,
    eventSink: (RoomListEvent.ContextMenuEvent) -> Unit,
    onRoomSettingsClick: (roomId: RoomId) -> Unit,
    onReportRoomClick: (roomId: RoomId) -> Unit,
    blapGroups: ImmutableList<BlapGroup> = persistentListOf(),
) {
    ModalBottomSheet(
        onDismissRequest = { eventSink(RoomListEvent.HideContextMenu) },
        scrollable = false,
    ) {
        RoomListModalBottomSheetContent(
            contextMenu = contextMenu,
            canReportRoom = canReportRoom,
            blapGroups = blapGroups,
            onBlapMoveToGroup = { groupId ->
                eventSink(RoomListEvent.HideContextMenu)
                eventSink(RoomListEvent.BlapSetRoomGroup(contextMenu.roomId, groupId))
            },
            onRoomMarkReadClick = {
                eventSink(RoomListEvent.HideContextMenu)
                eventSink(RoomListEvent.MarkAsRead(contextMenu.roomId))
            },
            onRoomMarkUnreadClick = {
                eventSink(RoomListEvent.HideContextMenu)
                eventSink(RoomListEvent.MarkAsUnread(contextMenu.roomId))
            },
            onRoomSettingsClick = {
                eventSink(RoomListEvent.HideContextMenu)
                onRoomSettingsClick(contextMenu.roomId)
            },
            onBlapReorderClick = {
                eventSink(RoomListEvent.HideContextMenu)
                eventSink(RoomListEvent.BlapSetReorderMode(true))
            },
            onLeaveRoomClick = {
                eventSink(RoomListEvent.HideContextMenu)
                eventSink(RoomListEvent.LeaveRoom(contextMenu.roomId, needsConfirmation = true))
            },
            onFavoriteChange = { isFavorite ->
                eventSink(RoomListEvent.SetRoomIsFavorite(contextMenu.roomId, isFavorite))
            },
            onReportRoomClick = {
                eventSink(RoomListEvent.HideContextMenu)
                onReportRoomClick(contextMenu.roomId)
            },
        )
    }
}

@Composable
private fun RoomListModalBottomSheetContent(
    contextMenu: RoomListState.ContextMenu.Shown,
    canReportRoom: Boolean,
    blapGroups: ImmutableList<BlapGroup>,
    onBlapMoveToGroup: (groupId: String?) -> Unit,
    onRoomSettingsClick: () -> Unit,
    onBlapReorderClick: () -> Unit,
    onLeaveRoomClick: () -> Unit,
    onFavoriteChange: (isFavorite: Boolean) -> Unit,
    onRoomMarkReadClick: () -> Unit,
    onRoomMarkUnreadClick: () -> Unit,
    onReportRoomClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        ListItem(
            content = {
                Text(
                    text = contextMenu.roomName ?: stringResource(id = CommonStrings.common_no_room_name),
                    style = ElementTheme.typography.fontBodyLgMedium,
                    fontStyle = FontStyle.Italic.takeIf { contextMenu.roomName == null }
                )
            }
        )
        // Blap: "Mark as read" is always offered — the unread state shown in the list can
        // disagree with hasNewContent, which used to hide the action exactly when needed.
        ListItem(
            content = {
                Text(
                    text = stringResource(id = CommonStrings.action_mark_as_read),
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            onClick = onRoomMarkReadClick,
            leadingContent = ListItemContent.Icon(
                iconSource = IconSource.Vector(CompoundIcons.MarkAsRead())
            ),
        )
        if (!contextMenu.hasNewContent) {
            ListItem(
                content = {
                    Text(
                        text = stringResource(id = R.string.screen_roomlist_mark_as_unread),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
                onClick = onRoomMarkUnreadClick,
                leadingContent = ListItemContent.Icon(
                    iconSource = IconSource.Vector(CompoundIcons.MarkAsUnread())
                ),
            )
        }
        // Blap: drag-to-arrange mode — long-press drag conflicted with this very menu,
        // so reordering is an explicit mode instead.
        ListItem(
            content = {
                Text(
                    text = stringResource(id = CommonStrings.blap_arrange_channels),
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            onClick = onBlapReorderClick,
            leadingContent = ListItemContent.Icon(
                iconSource = IconSource.Vector(CompoundIcons.DragList())
            ),
        )
        // Blap: move the room into one of the user's groups (desktop drags it there).
        // Only offered for joined rooms and only when at least one group exists.
        if (blapGroups.isNotEmpty()) {
            var groupsExpanded by remember { mutableStateOf(contextMenu.blapGroupId != null) }
            ListItem(
                content = {
                    Text(
                        text = stringResource(CommonStrings.blap_move_to_group),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
                supportingContent = {
                    Text(
                        text = blapGroups.firstOrNull { it.id == contextMenu.blapGroupId }?.name
                            ?: stringResource(CommonStrings.blap_no_group),
                    )
                },
                onClick = { groupsExpanded = !groupsExpanded },
                leadingContent = ListItemContent.Icon(
                    iconSource = IconSource.Vector(CompoundIcons.Folder())
                ),
                trailingContent = ListItemContent.Icon(
                    iconSource = IconSource.Vector(
                        if (groupsExpanded) CompoundIcons.ChevronUp() else CompoundIcons.ChevronDown()
                    )
                ),
            )
            if (groupsExpanded) {
                BlapGroupChoice(
                    name = stringResource(CommonStrings.blap_no_group),
                    selected = contextMenu.blapGroupId == null,
                    onClick = { onBlapMoveToGroup(null) },
                )
                blapGroups.forEach { group ->
                    BlapGroupChoice(
                        name = group.name,
                        selected = contextMenu.blapGroupId == group.id,
                        onClick = { onBlapMoveToGroup(group.id) },
                    )
                }
            }
        }
        val (textResId, icon) = if (contextMenu.isFavorite) {
            CommonStrings.common_favourited to CompoundIcons.FavouriteSolid()
        } else {
            CommonStrings.common_favourite to CompoundIcons.Favourite()
        }
        ListItem(
            content = {
                Text(
                    text = stringResource(id = textResId),
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            leadingContent = ListItemContent.Icon(
                iconSource = IconSource.Vector(
                    icon,
                )
            ),
            trailingContent = ListItemContent.Switch(
                checked = contextMenu.isFavorite,
            ),
            onClick = {
                onFavoriteChange(!contextMenu.isFavorite)
            },
        )
        ListItem(
            content = {
                Text(
                    text = stringResource(id = CommonStrings.common_settings),
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            modifier = Modifier.clickable { onRoomSettingsClick() },
            leadingContent = ListItemContent.Icon(
                iconSource = IconSource.Vector(
                    CompoundIcons.Settings(),
                )
            ),
        )
        if (canReportRoom) {
            ListItem(
                content = {
                    Text(text = stringResource(CommonStrings.action_report_room))
                },
                modifier = Modifier.clickable { onReportRoomClick() },
                leadingContent = ListItemContent.Icon(
                    iconSource = IconSource.Vector(
                        CompoundIcons.ChatProblem(),
                    )
                ),
                style = ListItemStyle.Destructive,
            )
        }
        ListItem(
            content = {
                Text(text = stringResource(CommonStrings.action_leave_room))
            },
            modifier = Modifier.clickable { onLeaveRoomClick() },
            leadingContent = ListItemContent.Icon(
                iconSource = IconSource.Vector(
                    CompoundIcons.Leave(),
                )
            ),
            style = ListItemStyle.Destructive,
        )
    }
}

@Composable
private fun BlapGroupChoice(
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    ListItem(
        content = {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(start = 40.dp),
            )
        },
        onClick = onClick,
        trailingContent = if (selected) {
            ListItemContent.Icon(iconSource = IconSource.Vector(CompoundIcons.Check()))
        } else {
            null
        },
    )
}

@PreviewsDayNight
@Composable
internal fun RoomListContextMenuPreview(
    @PreviewParameter(RoomListStateContextMenuShownPreviewParam::class) contextMenu: RoomListState.ContextMenu.Shown
) = ElementPreview(fillMaxSize = true) {
    RoomListContextMenu(
        contextMenu = contextMenu,
        canReportRoom = true,
        onRoomSettingsClick = {},
        onReportRoomClick = {},
        eventSink = {},
    )
}
