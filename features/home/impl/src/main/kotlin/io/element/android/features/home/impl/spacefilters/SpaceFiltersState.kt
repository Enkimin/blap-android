/*
 * Copyright (c) 2026 Element Creations Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.home.impl.spacefilters

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Immutable
import io.element.android.libraries.matrix.api.roomlist.RoomListFilter
import io.element.android.libraries.matrix.api.spaces.SpaceServiceFilter
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

@Immutable
sealed interface SpaceFiltersState {
    data object Disabled : SpaceFiltersState

    data class Unselected(
        val eventSink: (SpaceFiltersEvent.Unselected) -> Unit,
        // Blap: the space rail needs the list and direct selection in every state
        val availableFilters: ImmutableList<SpaceServiceFilter> = persistentListOf(),
        val onBlapSelect: (SpaceServiceFilter?) -> Unit = {},
    ) : SpaceFiltersState

    data class Selecting(
        val availableFilters: ImmutableList<SpaceServiceFilter>,
        val searchQuery: TextFieldState,
        val eventSink: (SpaceFiltersEvent.Selecting) -> Unit,
        val onBlapSelect: (SpaceServiceFilter?) -> Unit = {},
    ) : SpaceFiltersState {
        val visibleFilters: ImmutableList<SpaceServiceFilter>
            get() {
                val query = searchQuery.text.toString()
                if (query.isBlank()) return availableFilters
                return availableFilters.filter { filter ->
                    filter.spaceRoom.displayName.contains(query, ignoreCase = true) ||
                        (filter.spaceRoom.canonicalAlias?.value ?: "").contains(query, ignoreCase = true)
                }.toImmutableList()
            }
    }

    data class Selected(
        val selectedFilter: SpaceServiceFilter,
        val eventSink: (SpaceFiltersEvent.Selected) -> Unit,
        val availableFilters: ImmutableList<SpaceServiceFilter> = persistentListOf(),
        val onBlapSelect: (SpaceServiceFilter?) -> Unit = {},
    ) : SpaceFiltersState
}

/** Blap: space-rail data shared by all active states. */
val SpaceFiltersState.blapAvailableFilters: ImmutableList<SpaceServiceFilter>
    get() = when (this) {
        is SpaceFiltersState.Unselected -> availableFilters
        is SpaceFiltersState.Selecting -> availableFilters
        is SpaceFiltersState.Selected -> availableFilters
        SpaceFiltersState.Disabled -> persistentListOf()
    }

/** Blap: direct selection for the space rail; null selects Home (all chats). */
val SpaceFiltersState.blapOnSelect: (SpaceServiceFilter?) -> Unit
    get() = when (this) {
        is SpaceFiltersState.Unselected -> onBlapSelect
        is SpaceFiltersState.Selecting -> onBlapSelect
        is SpaceFiltersState.Selected -> onBlapSelect
        SpaceFiltersState.Disabled -> { _ -> }
    }

fun SpaceFiltersState.selectedFilter(): SpaceServiceFilter? {
    return when (this) {
        is SpaceFiltersState.Selected -> this.selectedFilter
        else -> null
    }
}

fun SpaceServiceFilter?.into(): RoomListFilter? {
    return this?.let { RoomListFilter.Identifiers(descendants) }
}
