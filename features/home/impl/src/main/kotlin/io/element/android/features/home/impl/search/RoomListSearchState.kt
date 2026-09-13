/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2024, 2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.home.impl.search

import androidx.compose.foundation.text.input.TextFieldState
import io.element.android.features.home.impl.model.RoomListRoomSummary
import io.element.android.libraries.matrix.api.core.EventId
import io.element.android.libraries.matrix.api.core.RoomId
import kotlinx.collections.immutable.ImmutableList

data class RoomListSearchState(
    val isSearchActive: Boolean,
    val query: TextFieldState,
    val results: ImmutableList<RoomListRoomSummary>,
    // Blap: message results from the local full-text search index
    val messageResults: ImmutableList<MessageSearchResultItem>,
    val canPaginateMessages: Boolean,
    val eventSink: (RoomListSearchEvent) -> Unit
)

// Blap: one row in the "Messages" section of search results.
data class MessageSearchResultItem(
    val roomId: RoomId,
    val eventId: EventId,
    val roomName: String,
    val senderName: String,
    val body: String,
    val timestamp: String,
)
