/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.blapsearch

import androidx.compose.foundation.text.input.TextFieldState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

fun aBlapRoomSearchState(
    isActive: Boolean = false,
    query: String = "",
    selectedTab: BlapRoomSearchTab = BlapRoomSearchTab.Text,
    results: ImmutableList<BlapRoomSearchResultItem> = persistentListOf(),
    canPaginate: Boolean = false,
    eventSink: (BlapRoomSearchEvent) -> Unit = {},
) = BlapRoomSearchState(
    isActive = isActive,
    query = TextFieldState(initialText = query),
    selectedTab = selectedTab,
    results = results,
    canPaginate = canPaginate,
    eventSink = eventSink,
)
