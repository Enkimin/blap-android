/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2023-2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.home.impl.roomlist

import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.core.content.edit
import dev.zacsweers.metro.Inject
import im.vector.app.features.analytics.plan.Interaction
import io.element.android.features.announcement.api.Announcement
import io.element.android.features.announcement.api.AnnouncementService
import io.element.android.features.home.impl.datasource.RoomListDataSource
import io.element.android.features.home.impl.filters.RoomListFiltersState
import io.element.android.features.home.impl.filters.into
import io.element.android.features.home.impl.model.RoomSummaryDisplayType
import io.element.android.features.home.impl.search.GlobalSearchState
import io.element.android.features.home.impl.search.RoomListSearchEvent
import io.element.android.features.home.impl.search.RoomListSearchState
import io.element.android.features.home.impl.spacefilters.SpaceFiltersState
import io.element.android.features.home.impl.spacefilters.blapAvailableFilters
import io.element.android.features.home.impl.spacefilters.into
import io.element.android.features.home.impl.spacefilters.selectedFilter
import io.element.android.features.invite.api.SeenInvitesStore
import io.element.android.features.invite.api.acceptdecline.AcceptDeclineInviteEvent.AcceptInvite
import io.element.android.features.invite.api.acceptdecline.AcceptDeclineInviteEvent.DeclineInvite
import io.element.android.features.invite.api.acceptdecline.AcceptDeclineInviteState
import io.element.android.features.leaveroom.api.LeaveRoomEvent
import io.element.android.features.leaveroom.api.LeaveRoomState
import io.element.android.features.preferences.impl.tasks.MarkRoomAsRead
import io.element.android.libraries.architecture.AsyncData
import io.element.android.libraries.architecture.Presenter
import io.element.android.libraries.blapupdate.BlapUpdateChecker
import io.element.android.libraries.blapupdate.BlapUpdateInfo
import io.element.android.libraries.blapupdate.BlapUpdateInstaller
import io.element.android.libraries.featureflag.api.FeatureFlagService
import io.element.android.libraries.featureflag.api.FeatureFlags
import io.element.android.libraries.featureflag.api.ShowAllActivityInRoomListFeature
import io.element.android.libraries.fullscreenintent.api.FullScreenIntentPermissionsState
import io.element.android.libraries.matrix.api.MatrixClient
import io.element.android.libraries.matrix.api.core.RoomId
import io.element.android.libraries.matrix.api.core.UserId
import io.element.android.libraries.matrix.api.encryption.RecoveryState
import io.element.android.libraries.matrix.api.roomlist.RoomList
import io.element.android.libraries.matrix.api.roomlist.RoomListFilter
import io.element.android.libraries.matrix.api.spaces.SpaceRoomList
import io.element.android.libraries.matrix.api.spaces.loadAllIncrementally
import io.element.android.libraries.matrix.api.user.MatrixUser
import io.element.android.libraries.matrix.ui.safety.rememberHideInvitesAvatar
import io.element.android.libraries.push.api.battery.BatteryOptimizationState
import io.element.android.libraries.sessionstorage.api.SessionStore
import io.element.android.services.analytics.api.AnalyticsService
import io.element.android.services.analytics.api.watchers.AnalyticsColdStartWatcher
import io.element.android.services.analyticsproviders.api.trackers.captureInteraction
import io.element.android.services.appnavstate.api.AppForegroundStateService
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.launch

@Inject
class RoomListPresenter(
    private val client: MatrixClient,
    private val leaveRoomPresenter: Presenter<LeaveRoomState>,
    private val roomListDataSource: RoomListDataSource,
    private val filtersPresenter: Presenter<RoomListFiltersState>,
    private val searchPresenter: Presenter<RoomListSearchState>,
    private val analyticsService: AnalyticsService,
    private val acceptDeclineInvitePresenter: Presenter<AcceptDeclineInviteState>,
    private val fullScreenIntentPermissionsPresenter: Presenter<FullScreenIntentPermissionsState>,
    private val batteryOptimizationPresenter: Presenter<BatteryOptimizationState>,
    private val markRoomAsRead: MarkRoomAsRead,
    private val seenInvitesStore: SeenInvitesStore,
    private val announcementService: AnnouncementService,
    private val coldStartWatcher: AnalyticsColdStartWatcher,
    private val spaceFiltersPresenter: Presenter<SpaceFiltersState>,
    private val globalSearchPresenter: Presenter<GlobalSearchState>,
    private val featureFlagService: FeatureFlagService,
    private val sharedPreferences: SharedPreferences,
    private val blapUpdateChecker: BlapUpdateChecker,
    private val blapUpdateInstaller: BlapUpdateInstaller,
    private val appForegroundStateService: AppForegroundStateService,
    private val sessionStore: SessionStore,
) : Presenter<RoomListState> {
    private val encryptionService = client.encryptionService

    @Composable
    override fun present(): RoomListState {
        val coroutineScope = rememberCoroutineScope()
        val leaveRoomState = leaveRoomPresenter.present()
        val filtersState = filtersPresenter.present()
        val searchState = searchPresenter.present()
        val spaceFiltersState = spaceFiltersPresenter.present()
        val acceptDeclineInviteState = acceptDeclineInvitePresenter.present()
        val globalSearchState = globalSearchPresenter.present()

        LaunchedEffect(Unit) {
            roomListDataSource.launchIn(this)
        }

        // Blap: discover which rooms are voice channels (Element video rooms) via the selected
        // space's child list — room type is only exposed on SpaceRoom, not RoomInfo. Ids are
        // remembered cumulatively so they stay known when switching back to "All chats".
        val selectedSpaceId = spaceFiltersState.selectedFilter()?.spaceRoom?.roomId
        // Persisted so voice rooms stay classified across app restarts, not just space visits.
        var blapVoiceRoomIds by remember {
            mutableStateOf(
                sharedPreferences.getStringSet(BLAP_VOICE_ROOMS_KEY, null).orEmpty().map { RoomId(it) }.toSet()
            )
        }
        // Blap: live child lists for EVERY top-level space, not just the selected one. Needed to
        // (a) union real children into the selected space's filter (the SDK's descendants list
        // omits DM portals, which left bridge spaces like mautrix-telegram's looking empty),
        // (b) classify voice rooms without having to visit each space first, and
        // (c) hide space-owned rooms from Home (Discord semantics: channels live in servers).
        val spaceFilters = spaceFiltersState.blapAvailableFilters
        val spaceIds = spaceFilters.map { it.spaceRoom.roomId }
        var blapSpaceChildren by remember { mutableStateOf(emptyMap<RoomId, Set<RoomId>>()) }
        // Spaces whose child pagination has fully completed (endReached) — partial pages must
        // not be mistaken for the space's real child list, else rooms flicker in and out of
        // Home while pages stream in.
        var blapSpaceChildrenComplete by remember { mutableStateOf(emptySet<RoomId>()) }
        LaunchedEffect(spaceIds) {
            for (spaceId in spaceIds) {
                launch {
                    val spaceRoomList = client.spaceService.spaceRoomList(spaceId)
                    try {
                        spaceRoomList.loadAllIncrementally(this)
                        launch {
                            spaceRoomList.paginationStatusFlow.collect { status ->
                                if (status is SpaceRoomList.PaginationStatus.Idle && !status.hasMoreToLoad) {
                                    blapSpaceChildrenComplete = blapSpaceChildrenComplete + spaceId
                                }
                            }
                        }
                        spaceRoomList.spaceRoomsFlow.collect { spaceRooms ->
                            blapSpaceChildren = blapSpaceChildren + (spaceId to spaceRooms.map { it.roomId }.toSet())
                            val voiceIds = spaceRooms.filter { it.roomType.isBlapVoiceRoom() }.map { it.roomId }
                            if (voiceIds.isNotEmpty() && !blapVoiceRoomIds.containsAll(voiceIds)) {
                                blapVoiceRoomIds = blapVoiceRoomIds + voiceIds
                                sharedPreferences.edit {
                                    putStringSet(BLAP_VOICE_ROOMS_KEY, blapVoiceRoomIds.map { it.value }.toSet())
                                }
                            }
                        }
                    } finally {
                        spaceRoomList.destroy()
                    }
                }
            }
        }
        // Blap: union of everything owned by any space (real children + SDK descendants),
        // persisted so Home is clean right away on cold start. Grows immediately as spaces
        // report in; replaced exactly once every space has reported (so rooms removed from
        // a space eventually un-hide).
        var blapSpaceOwnedIds by remember {
            mutableStateOf(
                sharedPreferences.getStringSet(BLAP_SPACE_OWNED_KEY, null).orEmpty().map { RoomId(it) }.toSet()
            )
        }
        // Desktop parity (element-web rootSpaces): a space that is itself a child of another
        // joined space gets no rail entry of its own — only root spaces make the rail.
        // Persisted like the owned set so the rail is right on cold start.
        var blapNestedSpaceIds by remember {
            mutableStateOf(
                sharedPreferences.getStringSet(BLAP_NESTED_SPACES_KEY, null).orEmpty().map { RoomId(it) }.toSet()
            )
        }
        LaunchedEffect(blapSpaceChildren, spaceFilters) {
            if (spaceFilters.isEmpty()) return@LaunchedEffect
            val union = blapSpaceChildren.values.flatten().toSet() + spaceFilters.flatMap { it.descendants }
            val nested = buildSet {
                blapSpaceChildren.forEach { (parentId, children) -> addAll(children.filter { it != parentId }) }
                spaceFilters.forEach { filter -> addAll(filter.descendants.filter { it != filter.spaceRoom.roomId }) }
            }.intersect(spaceIds.toSet())
            // "Reported" now means pagination COMPLETE, not merely first page seen — replacing
            // the persisted owned set with a partial union un-hid rooms mid-load (visible as
            // Home rooms popping out, back in, and out again while spaces paginate).
            val allReported = spaceIds.all { it in blapSpaceChildrenComplete }
            val newOwned = if (allReported) union else blapSpaceOwnedIds + union
            if (newOwned != blapSpaceOwnedIds) {
                blapSpaceOwnedIds = newOwned
                sharedPreferences.edit { putStringSet(BLAP_SPACE_OWNED_KEY, newOwned.map { it.value }.toSet()) }
            }
            val newNested = if (allReported) nested else blapNestedSpaceIds + nested
            if (newNested != blapNestedSpaceIds) {
                blapNestedSpaceIds = newNested
                sharedPreferences.edit { putStringSet(BLAP_NESTED_SPACES_KEY, newNested.map { it.value }.toSet()) }
            }
        }
        // Desktop parity (SpaceStore.showInHomeSpace): Home = orphaned rooms + ALL DMs +
        // invites. Only space-owned NON-DM rooms are hidden at Home — DMs and invites always
        // show, exactly like the desktop sidebar. The DM/invite exemption is applied where
        // the summaries are filtered, since it needs per-room data.
        val blapHiddenAtHome = if (selectedSpaceId == null) blapSpaceOwnedIds else emptySet()
        // Blap: per-space section collapse state, persisted like desktop's localStorage key.
        // At Home the channel sections start collapsed (DMs stay in reach on a phone);
        // inside a space they start expanded. User toggles win once persisted.
        var blapCollapsedSections by remember(selectedSpaceId) {
            mutableStateOf(
                sharedPreferences.getStringSet(blapCollapseKey(selectedSpaceId), null)?.toSet()
                    ?: if (selectedSpaceId == null) setOf(BlapSection.Text.key, BlapSection.Voice.key) else emptySet()
            )
        }
        // Blap: manual drag-and-drop room order, per space, device-local (desktop parity).
        var blapManualOrder by remember(selectedSpaceId) {
            mutableStateOf(
                sharedPreferences.getString(blapOrderKey(selectedSpaceId), null)
                    ?.split(",")?.filter { it.isNotBlank() }?.map { RoomId(it) }.orEmpty()
            )
        }
        // Blap: drag-to-arrange mode, entered from the room context menu or a section's menu.
        // Keyed on the space: the order is per space, so switching space leaves the mode.
        var blapReorderMode by remember(selectedSpaceId) { mutableStateOf(false) }
        // Blap: DM section "starred view" (favourites only), per space, persisted.
        var blapDmStarredOnly by remember(selectedSpaceId) {
            mutableStateOf(sharedPreferences.getBoolean(blapDmStarredKey(selectedSpaceId), false))
        }
        // Blap: user-created groups, room → group assignments and the section order, all
        // per space and device-local (desktop parity: yap_groups / yap_room_groups /
        // yap_section_order in localStorage).
        var blapGroups by remember(selectedSpaceId) {
            mutableStateOf(
                sharedPreferences.getString(blapGroupsKey(selectedSpaceId), null)
                    ?.lineSequence()?.filter { it.contains('\t') }
                    ?.map { line -> BlapGroup(id = line.substringBefore('\t'), name = line.substringAfter('\t')) }
                    ?.toList().orEmpty()
            )
        }
        var blapRoomGroups by remember(selectedSpaceId) {
            mutableStateOf(
                sharedPreferences.getString(blapRoomGroupsKey(selectedSpaceId), null)
                    ?.lineSequence()?.filter { it.contains('\t') }
                    ?.associate { line -> RoomId(line.substringBefore('\t')) to line.substringAfter('\t') }
                    .orEmpty()
            )
        }
        var blapSectionOrder by remember(selectedSpaceId) {
            mutableStateOf(
                sharedPreferences.getString(blapSectionOrderKey(selectedSpaceId), null)
                    ?.split(",")?.filter { it.isNotBlank() }.orEmpty()
            )
        }
        fun persistBlapGroups() {
            sharedPreferences.edit {
                putString(blapGroupsKey(selectedSpaceId), blapGroups.joinToString("\n") { "${it.id}\t${it.name}" })
                putString(blapRoomGroupsKey(selectedSpaceId), blapRoomGroups.entries.joinToString("\n") { "${it.key.value}\t${it.value}" })
                putString(blapSectionOrderKey(selectedSpaceId), blapSectionOrder.joinToString(","))
            }
        }
        // Blap: resolve profiles (display name + avatar) for users in active calls.
        var blapCallUsers by remember { mutableStateOf(emptyMap<UserId, MatrixUser>()) }
        val blapProfileAttempts = remember { mutableSetOf<UserId>() }
        LaunchedEffect(Unit) {
            // The summaries flow has no buffer: emit() suspends until every collector returns.
            // Profile fetches therefore must NOT run inline in the collector — sequential
            // network calls here stalled the whole room-list pipeline, releasing updates in
            // big bursts (visible as the list lurching). Fetch concurrently off the collector.
            roomListDataSource.roomSummariesFlow.collect { summaries ->
                val wanted = summaries.flatMap { it.activeRoomCallParticipants }.toSet()
                for (userId in wanted) {
                    if (!blapProfileAttempts.add(userId)) continue
                    launch {
                        client.getProfile(userId).getOrNull()?.let { user ->
                            blapCallUsers = blapCallUsers + (userId to user)
                        }
                    }
                }
            }
        }

        // Blap: in-app update check — every cold start (one cheap GET to our own Gitea);
        // an update is offered the first launch after it's published, no waiting window.
        var blapUpdateInfo by remember { mutableStateOf<BlapUpdateInfo?>(null) }
        var blapUpdateDownloading by remember { mutableStateOf(false) }
        var blapUpdateFailed by remember { mutableStateOf(false) }
        var blapUpdateProgress by remember { mutableStateOf<Float?>(null) }
        // Check on cold start and again whenever the app returns to the foreground after
        // BLAP_UPDATE_RECHECK_MS. The push service keeps the process alive for days, so a
        // once-per-process check quietly missed releases. (No delay()-based timer here —
        // molecule tests run on virtual time and would spin it.)
        var blapLastUpdateCheck by remember { mutableLongStateOf(0L) }
        LaunchedEffect(Unit) {
            appForegroundStateService.isInForeground
                .filter { it }
                .collect {
                    val now = System.currentTimeMillis()
                    if (now - blapLastUpdateCheck < BLAP_UPDATE_RECHECK_MS) return@collect
                    blapLastUpdateCheck = now
                    val info = blapUpdateChecker.check()
                    if (info != null && info.version != sharedPreferences.getString(BLAP_UPDATE_DISMISSED_KEY, null)) {
                        // Don't replace a banner mid-download.
                        if (!blapUpdateDownloading) blapUpdateInfo = info
                    }
                }
        }

        var securityBannerDismissed by rememberSaveable { mutableStateOf(false) }
        val showNewNotificationSoundBanner by remember {
            announcementService.announcementsToShowFlow().map { announcements ->
                announcements.contains(Announcement.NewNotificationSound)
            }
        }.collectAsState(false)
        val showSwipeAvatarBanner by remember {
            combine(
                announcementService.announcementsToShowFlow(),
                sessionStore.sessionsFlow(),
            ) { announcements, sessions ->
                // The swipe gesture on the avatar is only available when there are several accounts
                sessions.size >= 2 && announcements.contains(Announcement.SwipeAvatarToSwitchAccount)
            }
        }.collectAsState(false)

        // Avatar indicator
        val hideInvitesAvatar by client.rememberHideInvitesAvatar()

        val contextMenu = remember { mutableStateOf<RoomListState.ContextMenu>(RoomListState.ContextMenu.Hidden) }
        val declineInviteMenu = remember { mutableStateOf<RoomListState.DeclineInviteMenu>(RoomListState.DeclineInviteMenu.Hidden) }

        val showAllActivity by produceState(initialValue = false) {
            featureFlagService.isFeatureEnabledFlow(ShowAllActivityInRoomListFeature).collect { value = it }
        }

        fun handleEvent(event: RoomListEvent) {
            when (event) {
                is RoomListEvent.UpdateVisibleRange -> coroutineScope.launch {
                    roomListDataSource.updateVisibleRange(event.range)
                }
                RoomListEvent.DismissRequestVerificationPrompt -> securityBannerDismissed = true
                RoomListEvent.DismissBanner -> securityBannerDismissed = true
                RoomListEvent.DismissNewNotificationSoundBanner -> coroutineScope.launch {
                    announcementService.onAnnouncementDismissed(Announcement.NewNotificationSound)
                }
                RoomListEvent.DismissSwipeAvatarBanner -> coroutineScope.launch {
                    announcementService.onAnnouncementDismissed(Announcement.SwipeAvatarToSwitchAccount)
                }
                RoomListEvent.ToggleSearchResults -> searchState.eventSink(RoomListSearchEvent.ToggleSearchVisibility)
                is RoomListEvent.ShowContextMenu -> {
                    coroutineScope.showContextMenu(event, contextMenu, blapRoomGroups[event.roomSummary.roomId])
                }
                is RoomListEvent.HideContextMenu -> {
                    contextMenu.value = RoomListState.ContextMenu.Hidden
                }
                is RoomListEvent.LeaveRoom -> {
                    leaveRoomState.eventSink(LeaveRoomEvent.LeaveRoom(event.roomId, needsConfirmation = event.needsConfirmation))
                }
                is RoomListEvent.SetRoomIsFavorite -> coroutineScope.setRoomIsFavorite(event.roomId, event.isFavorite)
                is RoomListEvent.MarkAsRead -> coroutineScope.markAsRead(event.roomId)
                is RoomListEvent.MarkAsUnread -> coroutineScope.markAsUnread(event.roomId)
                is RoomListEvent.AcceptInvite -> {
                    acceptDeclineInviteState.eventSink(
                        AcceptInvite(event.roomSummary.toInviteData())
                    )
                }
                is RoomListEvent.DeclineInvite -> {
                    acceptDeclineInviteState.eventSink(
                        DeclineInvite(event.roomSummary.toInviteData(), blockUser = event.blockUser, shouldConfirm = false)
                    )
                }
                is RoomListEvent.ShowDeclineInviteMenu -> declineInviteMenu.value = RoomListState.DeclineInviteMenu.Shown(event.roomSummary)
                RoomListEvent.HideDeclineInviteMenu -> declineInviteMenu.value = RoomListState.DeclineInviteMenu.Hidden
                is RoomListEvent.BlapMarkRoomsAsRead -> coroutineScope.launch {
                    event.roomIds.forEach { markRoomAsRead(it) }
                }
                is RoomListEvent.BlapMoveSection -> {
                    val order = blapSectionOrder(blapSectionOrder, blapGroups).toMutableList()
                    val from = order.indexOf(event.key)
                    val to = from + event.delta
                    if (from >= 0 && to in order.indices) {
                        order.add(to, order.removeAt(from))
                        blapSectionOrder = order
                        persistBlapGroups()
                    }
                }
                is RoomListEvent.BlapCreateGroup -> {
                    val name = event.name.trim()
                    if (name.isNotEmpty()) {
                        val id = BLAP_GROUP_PREFIX + System.currentTimeMillis().toString(36)
                        blapGroups = blapGroups + BlapGroup(id = id, name = name)
                        persistBlapGroups()
                    }
                }
                is RoomListEvent.BlapRenameGroup -> {
                    val name = event.name.trim()
                    if (name.isNotEmpty()) {
                        blapGroups = blapGroups.map { if (it.id == event.id) it.copy(name = name) else it }
                        persistBlapGroups()
                    }
                }
                is RoomListEvent.BlapDeleteGroup -> {
                    // Rooms in the group go back to their natural sections.
                    blapGroups = blapGroups.filterNot { it.id == event.id }
                    blapRoomGroups = blapRoomGroups.filterValues { it != event.id }
                    blapSectionOrder = blapSectionOrder.filterNot { it == event.id }
                    persistBlapGroups()
                }
                is RoomListEvent.BlapSetRoomGroup -> {
                    blapRoomGroups = if (event.groupId == null) {
                        blapRoomGroups - event.roomId
                    } else {
                        blapRoomGroups + (event.roomId to event.groupId)
                    }
                    persistBlapGroups()
                }
                // Sections are all expanded while arranging; the stored state must not change.
                is RoomListEvent.BlapToggleSection -> if (!blapReorderMode) {
                    val key = event.key
                    blapCollapsedSections = if (key in blapCollapsedSections) {
                        blapCollapsedSections - key
                    } else {
                        blapCollapsedSections + key
                    }
                    sharedPreferences.edit { putStringSet(blapCollapseKey(selectedSpaceId), blapCollapsedSections) }
                }
                is RoomListEvent.BlapSetRoomOrder -> {
                    // The event carries the rooms on screen only: merge, so that rooms which
                    // were not listed keep their saved positions.
                    val merged = mergeBlapRoomOrder(saved = blapManualOrder, arranged = event.order)
                    if (merged != blapManualOrder) {
                        blapManualOrder = merged
                        sharedPreferences.edit {
                            putString(blapOrderKey(selectedSpaceId), merged.joinToString(",") { it.value })
                        }
                    }
                }
                is RoomListEvent.BlapSetReorderMode -> {
                    blapReorderMode = event.enabled
                }
                RoomListEvent.BlapToggleDmStarred -> if (!blapReorderMode) {
                    blapDmStarredOnly = !blapDmStarredOnly
                    sharedPreferences.edit { putBoolean(blapDmStarredKey(selectedSpaceId), blapDmStarredOnly) }
                }
                RoomListEvent.BlapInstallUpdate -> {
                    val info = blapUpdateInfo
                    if (info != null && !blapUpdateDownloading) {
                        coroutineScope.launch {
                            blapUpdateDownloading = true
                            blapUpdateFailed = false
                            blapUpdateProgress = null
                            val result = blapUpdateInstaller.downloadAndInstall(info) { blapUpdateProgress = it }
                            blapUpdateDownloading = false
                            blapUpdateProgress = null
                            blapUpdateFailed = result.isFailure
                        }
                    }
                }
                RoomListEvent.BlapDismissUpdate -> {
                    blapUpdateInfo?.let { info ->
                        sharedPreferences.edit { putString(BLAP_UPDATE_DISMISSED_KEY, info.version) }
                    }
                    blapUpdateInfo = null
                }
            }
        }

        // updateFilter tears the dynamic room list down to one page and refills it — applying
        // it once per space-pagination tick during startup is the single biggest source of
        // room-list jitter. Skip semantically identical filters entirely and debounce the
        // rest (a restarted effect cancels the pending apply).
        var blapLastAppliedFilter by remember { mutableStateOf<RoomListFilter?>(null) }
        LaunchedEffect(filtersState.filterSelectionStates, spaceFiltersState.selectedFilter(), blapSpaceChildren, spaceFilters) {
            val selectedFilters = filtersState.selectedFilters().map { filter -> filter.into() }
            // Blap: union the space's real child list into the SDK's descendants — bridge
            // spaces whose children are DM portals (mautrix-telegram) otherwise come up empty.
            // Expansion is RECURSIVE like desktop's SpaceStore: container spaces (mautrix-discord
            // nests server/DM spaces inside a top space) contribute their sub-spaces' rooms too,
            // otherwise selecting the container matches no rooms at all.
            val selectedSpaceFilter = spaceFiltersState.selectedFilter()?.let { filter ->
                val descendantsBySpace = spaceFilters.associate { it.spaceRoom.roomId to it.descendants }
                val ids = mutableSetOf<RoomId>()
                val visited = mutableSetOf<RoomId>()
                val queue = ArrayDeque(listOf(filter.spaceRoom.roomId))
                while (queue.isNotEmpty()) {
                    val spaceId = queue.removeFirst()
                    if (!visited.add(spaceId)) continue
                    val direct = blapSpaceChildren[spaceId].orEmpty() + descendantsBySpace[spaceId].orEmpty()
                    for (id in direct) {
                        ids += id
                        // Known space → recurse into its children as well.
                        if (id in blapSpaceChildren || id in descendantsBySpace) queue += id
                    }
                }
                // Invites are exempt from the space filter: a brand-new invite is not a child
                // of any space, so it was completely invisible while a space was selected —
                // exactly how a pending chat request went unnoticed for a day.
                RoomListFilter.Any(listOf(RoomListFilter.Identifiers(ids.toList()), RoomListFilter.Invite))
            }
            val allFilters = RoomListFilter.All(selectedFilters + listOfNotNull(selectedSpaceFilter))
            if (allFilters == blapLastAppliedFilter) return@LaunchedEffect
            if (blapLastAppliedFilter != null && selectedSpaceFilter != null) delay(400)
            blapLastAppliedFilter = allFilters
            roomListDataSource.updateFilter(allFilters)
        }

        val canReportRoom by produceState(false) { value = client.canReportRoom() }
        val showUnreadCount by produceState(false) {
            featureFlagService.isFeatureEnabledFlow(FeatureFlags.UnreadIndicatorCount).collect { value = it }
        }

        val contentState = roomListContentState(
            securityBannerDismissed,
            showNewNotificationSoundBanner,
            showSwipeAvatarBanner,
            showUnreadCount,
            showAllActivity,
            blapVoiceRoomIds,
            // Blap: while arranging, every section lists all of its rooms — a collapsed
            // section or the starred DM view would hide rooms from the drag. Nothing is
            // persisted, so the user's collapse state is back when the mode ends.
            if (blapReorderMode) emptySet() else blapCollapsedSections,
            blapManualOrder,
            blapCallUsers,
            blapReorderMode,
            blapDmStarredOnly && !blapReorderMode,
            blapInSpace = selectedSpaceId != null,
            blapGroups = blapGroups,
            blapRoomGroups = blapRoomGroups,
            blapSectionOrder = blapSectionOrder,
            blapHiddenAtHome = blapHiddenAtHome,
            blapUpdateBanner = blapUpdateInfo?.let { info ->
                BlapUpdateBannerState(
                    version = info.version,
                    downloading = blapUpdateDownloading,
                    failed = blapUpdateFailed,
                    progress = blapUpdateProgress,
                    sizeBytes = info.sizeBytes,
                    metered = info.metered,
                    summary = info.summary,
                )
            },
        )

        return RoomListState(
            contextMenu = contextMenu.value,
            declineInviteMenu = declineInviteMenu.value,
            leaveRoomState = leaveRoomState,
            filtersState = filtersState,
            searchState = searchState,
            globalSearchState = globalSearchState,
            spaceFiltersState = spaceFiltersState,
            contentState = contentState,
            acceptDeclineInviteState = acceptDeclineInviteState,
            hideInvitesAvatars = hideInvitesAvatar,
            canReportRoom = canReportRoom,
            blapNestedSpaceIds = blapNestedSpaceIds.toImmutableSet(),
            blapGroups = blapGroups.toImmutableList(),
            eventSink = ::handleEvent,
        )
    }

    @Composable
    private fun rememberSecurityBannerState(
        securityBannerDismissed: Boolean,
    ): State<SecurityBannerState> {
        val currentSecurityBannerDismissed by rememberUpdatedState(securityBannerDismissed)
        val recoveryState by encryptionService.recoveryStateStateFlow.collectAsState()
        return remember {
            derivedStateOf {
                calculateBannerState(
                    securityBannerDismissed = currentSecurityBannerDismissed,
                    recoveryState = recoveryState,
                )
            }
        }
    }

    private fun calculateBannerState(
        securityBannerDismissed: Boolean,
        recoveryState: RecoveryState,
    ): SecurityBannerState {
        if (securityBannerDismissed) {
            return SecurityBannerState.None
        }

        when (recoveryState) {
            RecoveryState.DISABLED -> return SecurityBannerState.SetUpRecovery
            RecoveryState.INCOMPLETE -> return SecurityBannerState.RecoveryKeyConfirmation
            RecoveryState.UNKNOWN,
            RecoveryState.WAITING_FOR_SYNC,
            RecoveryState.ENABLED -> Unit
        }

        return SecurityBannerState.None
    }

    private fun blapCollapseKey(spaceId: RoomId?) = "blap_sections_collapsed_" + (spaceId?.value ?: "all")

    private fun blapOrderKey(spaceId: RoomId?) = "blap_room_order_" + (spaceId?.value ?: "all")

    private fun blapDmStarredKey(spaceId: RoomId?) = "blap_dm_starred_" + (spaceId?.value ?: "all")

    private fun blapGroupsKey(spaceId: RoomId?) = "blap_groups_" + (spaceId?.value ?: "all")

    private fun blapRoomGroupsKey(spaceId: RoomId?) = "blap_room_groups_" + (spaceId?.value ?: "all")

    private fun blapSectionOrderKey(spaceId: RoomId?) = "blap_section_order_" + (spaceId?.value ?: "all")

    private companion object {
        const val BLAP_VOICE_ROOMS_KEY = "blap_voice_room_ids"
        const val BLAP_SPACE_OWNED_KEY = "blap_space_owned_room_ids"
        const val BLAP_NESTED_SPACES_KEY = "blap_nested_space_ids"
        const val BLAP_UPDATE_DISMISSED_KEY = "blap_update_dismissed_version"

        /** Re-check for updates on foreground at most this often (6h). */
        const val BLAP_UPDATE_RECHECK_MS = 6L * 60 * 60 * 1000
    }

    @Composable
    private fun roomListContentState(
        securityBannerDismissed: Boolean,
        showNewNotificationSoundBanner: Boolean,
        showSwipeAvatarBanner: Boolean,
        showUnreadCount: Boolean,
        showAllActivity: Boolean,
        blapVoiceRoomIds: Set<RoomId>,
        blapCollapsedSections: Set<String>,
        blapManualOrder: List<RoomId>,
        blapCallUsers: Map<UserId, MatrixUser>,
        blapReorderMode: Boolean,
        blapDmStarredOnly: Boolean,
        blapInSpace: Boolean,
        blapGroups: List<BlapGroup>,
        blapRoomGroups: Map<RoomId, String>,
        blapSectionOrder: List<String>,
        blapHiddenAtHome: Set<RoomId>,
        blapUpdateBanner: BlapUpdateBannerState?,
    ): RoomListContentState {
        val roomSummaries by produceState(initialValue = AsyncData.Loading()) {
            roomListDataSource.roomSummariesFlow.collect { value = AsyncData.Success(it) }
        }
        val loadingState by roomListDataSource.loadingState.collectAsState()
        val showEmpty by remember {
            derivedStateOf {
                (loadingState as? RoomList.LoadingState.Loaded)?.numberOfRooms == 0
            }
        }
        val showSkeleton by remember {
            derivedStateOf {
                loadingState == RoomList.LoadingState.NotLoaded || roomSummaries is AsyncData.Loading
            }
        }
        val seenRoomInvites by remember { seenInvitesStore.seenRoomIds() }.collectAsState(emptySet())
        val securityBannerState by rememberSecurityBannerState(securityBannerDismissed)
        return when {
            showEmpty -> RoomListContentState.Empty(
                securityBannerState = securityBannerState,
            )
            showSkeleton -> RoomListContentState.Skeleton(count = 16)
            else -> {
                coldStartWatcher.onRoomListVisible()

                RoomListContentState.Rooms(
                    securityBannerState = securityBannerState,
                    showNewNotificationSoundBanner = showNewNotificationSoundBanner,
                    showSwipeAvatarBanner = showSwipeAvatarBanner,
                    showUnreadCount = showUnreadCount,
                    fullScreenIntentPermissionsState = fullScreenIntentPermissionsPresenter.present(),
                    batteryOptimizationState = batteryOptimizationPresenter.present(),
                    summaries = roomSummaries.dataOrNull().orEmpty()
                        .filter { summary ->
                            // Desktop's showInHomeSpace rule: DMs and invites always show.
                            summary.roomId !in blapHiddenAtHome ||
                                summary.isDm ||
                                summary.displayType == RoomSummaryDisplayType.INVITE
                        }
                        .toImmutableList(),
                    showAllActivity = showAllActivity,
                    seenRoomInvites = seenRoomInvites.toImmutableSet(),
                    blapVoiceRoomIds = blapVoiceRoomIds.toImmutableSet(),
                    blapCollapsedSections = blapCollapsedSections.toImmutableSet(),
                    blapManualOrder = blapManualOrder.toImmutableList(),
                    blapCallUsers = blapCallUsers.toImmutableMap(),
                    blapReorderMode = blapReorderMode,
                    blapDmStarredOnly = blapDmStarredOnly,
                    blapInSpace = blapInSpace,
                    blapGroups = blapGroups.toImmutableList(),
                    blapRoomGroups = blapRoomGroups.toImmutableMap(),
                    blapSectionOrder = blapSectionOrder.toImmutableList(),
                    blapUpdateBanner = blapUpdateBanner,
                )
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun CoroutineScope.showContextMenu(
        event: RoomListEvent.ShowContextMenu,
        contextMenuState: MutableState<RoomListState.ContextMenu>,
        blapGroupId: String?,
    ) = launch {
        val initialState = RoomListState.ContextMenu.Shown(
            roomId = event.roomSummary.roomId,
            roomName = event.roomSummary.name,
            isDm = event.roomSummary.isDm,
            isFavorite = event.roomSummary.isFavorite,
            hasNewContent = event.roomSummary.hasNewContent,
            blapGroupId = blapGroupId,
        )
        contextMenuState.value = initialState

        client.getRoom(event.roomSummary.roomId)?.use { room ->

            val isShowingContextMenuFlow = snapshotFlow { contextMenuState.value is RoomListState.ContextMenu.Shown }
                .distinctUntilChanged()

            val isFavoriteFlow = room.roomInfoFlow
                .map { it.isFavorite }
                .distinctUntilChanged()

            isFavoriteFlow
                .onEach { isFavorite ->
                    contextMenuState.value = initialState.copy(isFavorite = isFavorite)
                }
                .flatMapLatest { isShowingContextMenuFlow }
                .takeWhile { isShowingContextMenu -> isShowingContextMenu }
                .collect()
        }
    }

    private fun CoroutineScope.setRoomIsFavorite(roomId: RoomId, isFavorite: Boolean) = launch {
        client.getRoom(roomId)?.use { room ->
            room.setIsFavorite(isFavorite)
                .onSuccess {
                    analyticsService.captureInteraction(name = Interaction.Name.MobileRoomListRoomContextMenuFavouriteToggle)
                }
        }
    }

    private fun CoroutineScope.markAsRead(roomId: RoomId) = launch {
        markRoomAsRead(roomId)
            .onSuccess {
                analyticsService.captureInteraction(name = Interaction.Name.MobileRoomListRoomContextMenuUnreadToggle)
            }
    }

    private fun CoroutineScope.markAsUnread(roomId: RoomId) = launch {
        client.getRoom(roomId)?.use { room ->
            room.setUnreadFlag(isUnread = true)
                .onSuccess {
                    analyticsService.captureInteraction(name = Interaction.Name.MobileRoomListRoomContextMenuUnreadToggle)
                }
        }
    }
}
