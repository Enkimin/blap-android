/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.matrix.api.search

import io.element.android.libraries.matrix.api.core.EventId
import io.element.android.libraries.matrix.api.core.RoomId
import io.element.android.libraries.matrix.api.core.UserId
import io.element.android.libraries.matrix.api.timeline.item.event.EventContent
import io.element.android.libraries.matrix.api.timeline.item.event.ProfileDetails
import kotlinx.coroutines.flow.Flow

/**
 * Blap: client-side full-text message search, backed by the SDK's local search index
 * (works on decrypted events — the mobile equivalent of desktop's Seshat).
 */
interface MessageSearchService {
    /** Live list of results for the current query. */
    val results: Flow<List<MessageSearchResult>>

    /** Whether more results can be loaded via [paginate]. */
    val canPaginate: Flow<Boolean>

    suspend fun setQuery(query: String)

    suspend fun paginate()
}

data class MessageSearchResult(
    val roomId: RoomId,
    val eventId: EventId,
    val senderId: UserId,
    val senderProfile: ProfileDetails,
    val content: EventContent,
    val timestamp: Long,
)
