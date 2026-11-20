/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2024, 2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.home.impl.search

import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import dev.zacsweers.metro.Inject
import io.element.android.libraries.architecture.Presenter
import io.element.android.libraries.core.data.tryOrNull
import io.element.android.libraries.dateformatter.api.DateFormatter
import io.element.android.libraries.dateformatter.api.DateFormatterMode
import io.element.android.libraries.matrix.api.MatrixClient
import io.element.android.libraries.matrix.api.core.RoomId
import io.element.android.libraries.matrix.api.search.MessageSearchPaginationState
import io.element.android.libraries.matrix.api.search.MessageSearchResult
import io.element.android.libraries.matrix.api.timeline.item.event.blapPlainBody
import io.element.android.libraries.matrix.api.timeline.item.event.getDisambiguatedDisplayName
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.jvm.optionals.getOrNull

@Inject
class RoomListSearchPresenter(
    private val dataSourceFactory: RoomListSearchDataSource.Factory,
    private val matrixClient: MatrixClient,
    private val dateFormatter: DateFormatter,
) : Presenter<RoomListSearchState> {
    @Composable
    override fun present(): RoomListSearchState {
        // Do not use rememberSaveable so that search is not active when the user navigates back to the screen
        var isSearchActive by remember {
            mutableStateOf(false)
        }
        val searchQuery = rememberTextFieldState()

        val coroutineScope = rememberCoroutineScope()
        val dataSource = remember { dataSourceFactory.create(coroutineScope) }

        // Blap: one search cursor for this screen, on upstream's message search service.
        val messageSearch = remember {
            if (matrixClient.isMessageSearchAvailable) {
                matrixClient.messageSearchService.createMessageSearch(scope = coroutineScope)
            } else {
                null
            }
        }

        LaunchedEffect(searchQuery.text) {
            dataSource.setSearchQuery(searchQuery = searchQuery.text.toString(), additionalFilters = null)
            // Blap: feed the local message-search index too. The effect restarts on every
            // keystroke, so the delay acts as a debounce for the (heavier) index query.
            delay(250)
            messageSearch?.setQuery(searchQuery.text.toString().trim())
        }

        // Blap: message results from the local full-text index, mapped for display.
        val blapRoomNames = remember { mutableMapOf<RoomId, String?>() }
        var messageResults by remember {
            mutableStateOf<ImmutableList<MessageSearchResultItem>>(persistentListOf())
        }
        LaunchedEffect(messageSearch) {
            messageSearch?.results?.collect { results ->
                messageResults = results.mapNotNull { it.toItem(blapRoomNames) }.toImmutableList()
            }
        }
        val messagePaginationState = messageSearch?.paginationState?.collectAsState()?.value
        val canPaginateMessages = messagePaginationState is MessageSearchPaginationState.Idle && !messagePaginationState.endReached

        fun handleEvent(event: RoomListSearchEvent) {
            when (event) {
                RoomListSearchEvent.ClearQuery -> {
                    searchQuery.clearText()
                }
                RoomListSearchEvent.ToggleSearchVisibility -> {
                    isSearchActive = !isSearchActive
                    searchQuery.clearText()
                }
                is RoomListSearchEvent.UpdateVisibleRange -> coroutineScope.launch {
                    dataSource.updateVisibleRange(visibleRange = event.range)
                }
                RoomListSearchEvent.PaginateMessages -> coroutineScope.launch {
                    messageSearch?.paginate()
                }
            }
        }

        val searchResults by dataSource.roomSummaries.collectAsState(initial = persistentListOf())

        return RoomListSearchState(
            isSearchActive = isSearchActive,
            query = searchQuery,
            results = searchResults,
            messageResults = if (searchQuery.text.isBlank()) persistentListOf() else messageResults,
            canPaginateMessages = canPaginateMessages && searchQuery.text.isNotBlank(),
            eventSink = ::handleEvent,
        )
    }

    private suspend fun MessageSearchResult.toItem(roomNames: MutableMap<RoomId, String?>): MessageSearchResultItem? {
        val senderName = senderProfile.getDisambiguatedDisplayName(senderId)
        val body = content.blapPlainBody() ?: return null
        val roomName = roomNames.getOrPut(roomId) {
            tryOrNull { matrixClient.getRoomInfoFlow(roomId).first().getOrNull()?.name }
        }
        return MessageSearchResultItem(
            roomId = roomId,
            eventId = eventId,
            roomName = roomName ?: roomId.value,
            senderName = senderName,
            body = body,
            timestamp = dateFormatter.format(timestamp, DateFormatterMode.TimeOrDate, useRelative = true),
        )
    }
}
