/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2023-2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.home.impl.roomlist

import androidx.compose.runtime.Immutable
import io.element.android.features.home.impl.filters.RoomListFiltersState
import io.element.android.features.home.impl.model.RoomListRoomSummary
import io.element.android.features.home.impl.search.GlobalSearchState
import io.element.android.features.home.impl.search.RoomListSearchState
import io.element.android.features.home.impl.spacefilters.SpaceFiltersState
import io.element.android.features.invite.api.acceptdecline.AcceptDeclineInviteState
import io.element.android.features.leaveroom.api.LeaveRoomState
import io.element.android.libraries.fullscreenintent.api.FullScreenIntentPermissionsState
import io.element.android.libraries.matrix.api.core.RoomId
import io.element.android.libraries.matrix.api.core.UserId
import io.element.android.libraries.matrix.api.user.MatrixUser
import io.element.android.libraries.push.api.battery.BatteryOptimizationState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf

data class RoomListState(
    val contextMenu: ContextMenu,
    val declineInviteMenu: DeclineInviteMenu,
    val leaveRoomState: LeaveRoomState,
    val filtersState: RoomListFiltersState,
    val searchState: RoomListSearchState,
    val globalSearchState: GlobalSearchState,
    val spaceFiltersState: SpaceFiltersState,
    val contentState: RoomListContentState,
    val acceptDeclineInviteState: AcceptDeclineInviteState,
    val hideInvitesAvatars: Boolean,
    val canReportRoom: Boolean,
    // Blap: spaces that are children of another joined space — desktop shows only root
    // spaces in its rail, so these get no rail entry (see element-web SpaceStore.rootSpaces).
    val blapNestedSpaceIds: ImmutableSet<RoomId> = persistentSetOf(),
    // Blap: user-created groups of the current space (for the room context menu's "Move to group")
    val blapGroups: ImmutableList<BlapGroup> = persistentListOf(),
    val eventSink: (RoomListEvent) -> Unit,
) {
    val displayFilters = contentState is RoomListContentState.Rooms

    sealed interface ContextMenu {
        data object Hidden : ContextMenu
        data class Shown(
            val roomId: RoomId,
            val roomName: String?,
            val isDm: Boolean,
            val isFavorite: Boolean,
            val hasNewContent: Boolean,
            // Blap: the user group this room currently sits in (null = natural section)
            val blapGroupId: String? = null,
        ) : ContextMenu
    }

    sealed interface DeclineInviteMenu {
        data object Hidden : DeclineInviteMenu
        data class Shown(val roomSummary: RoomListRoomSummary) : DeclineInviteMenu
    }
}

enum class SecurityBannerState {
    None,
    SetUpRecovery,
    RecoveryKeyConfirmation,
}

@Immutable
sealed interface RoomListContentState {
    data class Skeleton(val count: Int) : RoomListContentState
    data class Empty(
        val securityBannerState: SecurityBannerState,
    ) : RoomListContentState

    data class Rooms(
        val securityBannerState: SecurityBannerState,
        val fullScreenIntentPermissionsState: FullScreenIntentPermissionsState,
        val batteryOptimizationState: BatteryOptimizationState,
        val showNewNotificationSoundBanner: Boolean,
        val showSwipeAvatarBanner: Boolean,
        val showUnreadCount: Boolean,
        val summaries: ImmutableList<RoomListRoomSummary>,
        val seenRoomInvites: ImmutableSet<RoomId>,
        val showAllActivity: Boolean,
        // Blap: Discord-style sections
        val blapVoiceRoomIds: ImmutableSet<RoomId>,
        val blapCollapsedSections: ImmutableSet<String>,
        // Blap: manual drag-and-drop order (per space, device-local) + resolved
        // profiles for users in active calls
        val blapManualOrder: ImmutableList<RoomId> = persistentListOf(),
        val blapCallUsers: ImmutableMap<UserId, MatrixUser> = persistentMapOf(),
        // Blap: drag-to-arrange mode (whole rows become drag handles, Done exits)
        val blapReorderMode: Boolean = false,
        // Blap: DM section shows only favourited DMs ("starred view"), per space
        val blapDmStarredOnly: Boolean = false,
        // Blap: a real space is selected — DMs live in Home only, so no DM section here
        val blapInSpace: Boolean = false,
        // Blap: user-created groups, room → group assignments, and the section order (per space)
        val blapGroups: ImmutableList<BlapGroup> = persistentListOf(),
        val blapRoomGroups: ImmutableMap<RoomId, String> = persistentMapOf(),
        val blapSectionOrder: ImmutableList<String> = persistentListOf(),
        // Blap: in-app update banner (null = no update to offer)
        val blapUpdateBanner: BlapUpdateBannerState? = null,
    ) : RoomListContentState
}

// Blap: state of the in-app update banner at the top of the chat list.
data class BlapUpdateBannerState(
    val version: String,
    val downloading: Boolean = false,
    val failed: Boolean = false,
    /** Download fraction 0..1 while downloading, null when unknown. */
    val progress: Float? = null,
    val sizeBytes: Long? = null,
    /** Active network was metered (mobile data) when the update was found. */
    val metered: Boolean = false,
    /** One line saying what the update is, from the release notes. */
    val summary: String? = null,
)
