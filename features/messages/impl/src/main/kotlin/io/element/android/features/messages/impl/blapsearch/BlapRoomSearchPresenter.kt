/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.blapsearch

import android.util.Patterns
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import dev.zacsweers.metro.Inject
import io.element.android.libraries.architecture.Presenter
import io.element.android.libraries.dateformatter.api.DateFormatter
import io.element.android.libraries.dateformatter.api.DateFormatterMode
import io.element.android.libraries.matrix.api.MatrixClient
import io.element.android.libraries.matrix.api.core.EventId
import io.element.android.libraries.matrix.api.core.UserId
import io.element.android.libraries.matrix.api.room.CreateTimelineParams
import io.element.android.libraries.matrix.api.room.JoinedRoom
import io.element.android.libraries.matrix.api.search.MessageSearchPaginationState
import io.element.android.libraries.matrix.api.search.MessageSearchResult
import io.element.android.libraries.matrix.api.timeline.MatrixTimelineItem
import io.element.android.libraries.matrix.api.timeline.Timeline
import io.element.android.libraries.matrix.api.timeline.item.event.EventContent
import io.element.android.libraries.matrix.api.timeline.item.event.ImageMessageType
import io.element.android.libraries.matrix.api.timeline.item.event.MessageContent
import io.element.android.libraries.matrix.api.timeline.item.event.ProfileDetails
import io.element.android.libraries.matrix.api.timeline.item.event.StickerContent
import io.element.android.libraries.matrix.api.timeline.item.event.VideoMessageType
import io.element.android.libraries.matrix.api.timeline.item.event.blapPlainBody
import io.element.android.libraries.matrix.api.timeline.item.event.getDisambiguatedDisplayName
import io.element.android.libraries.matrixmedia.api.MediaRequestData
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Blap in-chat search, Discord model:
 * - With a query: full-text results from the local index, filtered per tab.
 * - Without a query: the Images tab browses the room's media timeline (exact, like the
 *   media gallery), and the Links tab browses by querying the index for link tokens
 *   ("http https www") and keeping only rows that really contain a URL.
 */
private const val BLAP_THUMBNAIL_SIZE = 256L

// Explicit OR, sent with setRawQuery — user-typed queries are escaped and AND-ed.
private const val BLAP_LINKS_BROWSE_QUERY = "http OR https OR www"

@Inject
class BlapRoomSearchPresenter(
    private val room: JoinedRoom,
    private val matrixClient: MatrixClient,
    private val dateFormatter: DateFormatter,
) : Presenter<BlapRoomSearchState> {
    @Composable
    override fun present(): BlapRoomSearchState {
        var isActive by remember { mutableStateOf(false) }
        var selectedTab by remember { mutableStateOf(BlapRoomSearchTab.Text) }
        val query = rememberTextFieldState()
        val coroutineScope = rememberCoroutineScope()

        val userQuery = query.text.toString().trim()
        val browsingImages = isActive && selectedTab == BlapRoomSearchTab.Images && userQuery.isEmpty()
        val effectiveQuery = userQuery.ifEmpty {
            if (isActive && selectedTab == BlapRoomSearchTab.Links) BLAP_LINKS_BROWSE_QUERY else ""
        }

        // One room-scoped search cursor for this screen, on upstream's message search service
        // (it filters to this room client-side; the index itself is global).
        val messageSearch = remember {
            if (matrixClient.isMessageSearchAvailable) {
                matrixClient.messageSearchService.createMessageSearch(scope = coroutineScope, roomId = room.roomId)
            } else {
                null
            }
        }

        LaunchedEffect(query.text, selectedTab, isActive) {
            if (!isActive) return@LaunchedEffect
            // Restart-on-keystroke acts as a debounce for the index query.
            delay(250)
            if (userQuery.isEmpty() && effectiveQuery.isNotEmpty()) {
                // App-built browse sentinel: needs the OR operators intact.
                messageSearch?.setRawQuery(effectiveQuery)
            } else {
                messageSearch?.setQuery(effectiveQuery)
            }
        }

        // Index-backed results.
        var results by remember {
            mutableStateOf<ImmutableList<BlapRoomSearchResultItem>>(persistentListOf())
        }
        LaunchedEffect(messageSearch) {
            messageSearch?.results?.collect { all ->
                results = all
                    .mapNotNull { it.toItem() }
                    .toImmutableList()
            }
        }
        val indexPaginationState = messageSearch?.paginationState?.collectAsState()?.value
        val canPaginateIndex = indexPaginationState is MessageSearchPaginationState.Idle && !indexPaginationState.endReached

        // Media-timeline browse for the Images tab with no query (exact — every media event).
        val browseTimelineHolder = remember { arrayOfNulls<Timeline>(1) }
        var browseMediaItems by remember {
            mutableStateOf<ImmutableList<BlapRoomSearchResultItem>>(persistentListOf())
        }
        var browseCanPaginate by remember { mutableStateOf(false) }
        LaunchedEffect(browsingImages) {
            if (browsingImages) {
                room.createTimeline(CreateTimelineParams.MediaOnly).fold(
                    onSuccess = { timeline ->
                        browseTimelineHolder[0] = timeline
                        launch {
                            timeline.backwardPaginationStatus.collect { status ->
                                browseCanPaginate = status.canPaginate
                            }
                        }
                        // Fill the first screen.
                        launch { timeline.paginate(Timeline.PaginationDirection.BACKWARDS) }
                        timeline.timelineItems.collect { items ->
                            browseMediaItems = items
                                .mapNotNull { (it as? MatrixTimelineItem.Event)?.toBrowseItem() }
                                .asReversed()
                                .toImmutableList()
                        }
                    },
                    onFailure = { Timber.e(it, "Media browse timeline failed") },
                )
            } else {
                browseTimelineHolder[0]?.close()
                browseTimelineHolder[0] = null
                browseMediaItems = persistentListOf()
                browseCanPaginate = false
            }
        }
        DisposableEffect(Unit) {
            onDispose {
                browseTimelineHolder[0]?.close()
                browseTimelineHolder[0] = null
            }
        }

        fun handleEvent(event: BlapRoomSearchEvent) {
            when (event) {
                BlapRoomSearchEvent.Toggle -> {
                    isActive = !isActive
                    selectedTab = BlapRoomSearchTab.Text
                    query.clearText()
                }
                BlapRoomSearchEvent.ClearQuery -> query.clearText()
                is BlapRoomSearchEvent.SelectTab -> selectedTab = event.tab
                BlapRoomSearchEvent.Paginate -> coroutineScope.launch {
                    val browseTimeline = browseTimelineHolder[0]
                    if (browseTimeline != null) {
                        browseTimeline.paginate(Timeline.PaginationDirection.BACKWARDS)
                    } else {
                        messageSearch?.paginate()
                    }
                }
            }
        }

        val visibleResults = when {
            browsingImages -> browseMediaItems
            effectiveQuery.isEmpty() -> persistentListOf()
            else -> when (selectedTab) {
                BlapRoomSearchTab.Text -> results.filter { !it.isMedia }
                BlapRoomSearchTab.Images -> results.filter { it.isMedia }
                BlapRoomSearchTab.Links -> results.filter { it.hasLink && !it.isMedia }
            }.toImmutableList()
        }

        return BlapRoomSearchState(
            isActive = isActive,
            query = query,
            selectedTab = selectedTab,
            results = visibleResults,
            canPaginate = if (browsingImages) browseCanPaginate else canPaginateIndex && effectiveQuery.isNotEmpty(),
            eventSink = ::handleEvent,
        )
    }

    private fun MessageSearchResult.toItem(): BlapRoomSearchResultItem? =
        buildItem(eventId, senderId, senderProfile, content, timestamp)

    private fun MatrixTimelineItem.Event.toBrowseItem(): BlapRoomSearchResultItem? {
        val id = eventId ?: return null
        val item = buildItem(id, event.sender, event.senderProfile, event.content, event.timestamp) ?: return null
        // The media timeline also carries files/audio; the Images tab wants visual media.
        return item.takeIf { it.isMedia }
    }

    private fun buildItem(
        eventId: EventId,
        senderId: UserId,
        senderProfile: ProfileDetails,
        content: EventContent,
        timestamp: Long,
    ): BlapRoomSearchResultItem? {
        val senderName = senderProfile.getDisambiguatedDisplayName(senderId)
        val body = content.blapPlainBody() ?: return null
        val messageType = (content as? MessageContent)?.type
        val isMedia = messageType is ImageMessageType ||
            messageType is VideoMessageType ||
            content is StickerContent
        val thumbnail = when {
            messageType is ImageMessageType -> MediaRequestData(
                source = messageType.info?.thumbnailSource ?: messageType.source,
                kind = MediaRequestData.Kind.Thumbnail(width = BLAP_THUMBNAIL_SIZE, height = BLAP_THUMBNAIL_SIZE),
            )
            messageType is VideoMessageType -> messageType.info?.thumbnailSource?.let { source ->
                MediaRequestData(
                    source = source,
                    kind = MediaRequestData.Kind.Thumbnail(width = BLAP_THUMBNAIL_SIZE, height = BLAP_THUMBNAIL_SIZE),
                )
            }
            content is StickerContent -> MediaRequestData(
                source = content.info.thumbnailSource ?: content.source,
                kind = MediaRequestData.Kind.Thumbnail(width = BLAP_THUMBNAIL_SIZE, height = BLAP_THUMBNAIL_SIZE),
            )
            else -> null
        }
        return BlapRoomSearchResultItem(
            eventId = eventId,
            senderName = senderName,
            body = body,
            timestamp = dateFormatter.format(timestamp, DateFormatterMode.TimeOrDate, useRelative = true),
            isMedia = isMedia,
            thumbnail = thumbnail,
            hasLink = Patterns.WEB_URL.matcher(body).find(),
        )
    }
}
