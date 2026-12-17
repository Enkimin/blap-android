/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2023-2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.home.impl.roomlist

import io.element.android.features.home.impl.model.RoomListRoomSummary
import io.element.android.libraries.matrix.api.core.RoomId

sealed interface RoomListEvent {
    data class UpdateVisibleRange(val range: IntRange) : RoomListEvent
    data object DismissRequestVerificationPrompt : RoomListEvent
    data object DismissBanner : RoomListEvent
    data object DismissNewNotificationSoundBanner : RoomListEvent
    data object DismissSwipeAvatarBanner : RoomListEvent
    data object ToggleSearchResults : RoomListEvent
    data class ShowContextMenu(val roomSummary: RoomListRoomSummary) : RoomListEvent

    data class AcceptInvite(val roomSummary: RoomListRoomSummary) : RoomListEvent
    data class DeclineInvite(val roomSummary: RoomListRoomSummary, val blockUser: Boolean) : RoomListEvent
    data class ShowDeclineInviteMenu(val roomSummary: RoomListRoomSummary) : RoomListEvent
    data object HideDeclineInviteMenu : RoomListEvent

    // Blap: collapse/expand a room list section (built-in key or user group id)
    data class BlapToggleSection(val key: String) : RoomListEvent

    // Blap: mark every listed room of a section as read (section header menu)
    data class BlapMarkRoomsAsRead(val roomIds: List<RoomId>) : RoomListEvent

    // Blap: move a section up (-1) or down (+1) in the per-space section order
    data class BlapMoveSection(val key: String, val delta: Int) : RoomListEvent

    // Blap: user-created groups (per space, device-local)
    data class BlapCreateGroup(val name: String) : RoomListEvent
    data class BlapRenameGroup(val id: String, val name: String) : RoomListEvent
    data class BlapDeleteGroup(val id: String) : RoomListEvent

    // Blap: toggle the DM section between "default" (all DMs) and "starred" (favourites only)
    data object BlapToggleDmStarred : RoomListEvent

    // Blap: in-app update banner actions
    data object BlapInstallUpdate : RoomListEvent
    data object BlapDismissUpdate : RoomListEvent

    // Blap: persist the manual room order after a drag. Carries the rooms on screen in their
    // new order; the presenter merges it into the saved order.
    data class BlapSetRoomOrder(val order: List<RoomId>) : RoomListEvent

    sealed interface ContextMenuEvent : RoomListEvent

    // Blap: enter/exit drag-to-arrange mode (entered from the room context menu or a section's menu)
    data class BlapSetReorderMode(val enabled: Boolean) : ContextMenuEvent

    // Blap: put a room into a user group (null = back to its natural section)
    data class BlapSetRoomGroup(val roomId: RoomId, val groupId: String?) : ContextMenuEvent
    data object HideContextMenu : ContextMenuEvent
    data class LeaveRoom(val roomId: RoomId, val needsConfirmation: Boolean) : ContextMenuEvent
    data class MarkAsRead(val roomId: RoomId) : ContextMenuEvent
    data class MarkAsUnread(val roomId: RoomId) : ContextMenuEvent
    data class SetRoomIsFavorite(val roomId: RoomId, val isFavorite: Boolean) : ContextMenuEvent
}
