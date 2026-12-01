/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.blapsearch

import androidx.compose.foundation.text.input.TextFieldState
import io.element.android.libraries.matrix.api.core.EventId
import io.element.android.libraries.matrixmedia.api.MediaRequestData
import kotlinx.collections.immutable.ImmutableList

/**
 * Blap: Discord-style in-chat search — a search overlay scoped to the current room,
 * with Text / Images / Links tabs, backed by the local full-text message index.
 */
data class BlapRoomSearchState(
    val isActive: Boolean,
    val query: TextFieldState,
    val selectedTab: BlapRoomSearchTab,
    /** Results for the current query and tab. */
    val results: ImmutableList<BlapRoomSearchResultItem>,
    val canPaginate: Boolean,
    val eventSink: (BlapRoomSearchEvent) -> Unit,
)

enum class BlapRoomSearchTab {
    Text,
    Images,
    Links,
}

data class BlapRoomSearchResultItem(
    val eventId: EventId,
    val senderName: String,
    val body: String,
    val timestamp: String,
    /** Image or video message. */
    val isMedia: Boolean,
    /** Thumbnail request for media results (grid rendering). */
    val thumbnail: MediaRequestData?,
    /** Body contains at least one web link. */
    val hasLink: Boolean,
)

sealed interface BlapRoomSearchEvent {
    data object Toggle : BlapRoomSearchEvent
    data object ClearQuery : BlapRoomSearchEvent
    data class SelectTab(val tab: BlapRoomSearchTab) : BlapRoomSearchEvent
    data object Paginate : BlapRoomSearchEvent
}

// Same rule as the desktop client's Links tab. Android's own Patterns.WEB_URL takes any
// "name.ext" for an address, which put every file attachment under Links.
private val blapLinkRegex = Regex("""\bhttps?://\S+|\bwww\.\S+""", RegexOption.IGNORE_CASE)

/** Whether [body] contains a web link: an http(s) address, or one starting with "www.". */
internal fun blapHasLink(body: String): Boolean = blapLinkRegex.containsMatchIn(body)
