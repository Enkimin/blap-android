/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.home.impl.roomlist

import io.element.android.features.home.impl.model.RoomListRoomSummary
import io.element.android.libraries.matrix.api.core.RoomId
import io.element.android.libraries.matrix.api.room.RoomType

/**
 * Blap groups the room list Discord-style: text channels, voice channels, DMs.
 * Mirrors the desktop client's YapRoomList sections.
 */
enum class BlapSection(val key: String) {
    Text("text"),
    Voice("voice"),
    Dm("dm"),
}

/** Element video rooms are Blap's "voice channels", like on desktop. */
fun RoomType.isBlapVoiceRoom(): Boolean {
    return this is RoomType.Other && (type == "org.matrix.msc3417.call" || type == "io.element.video")
}

data class BlapSectionEntry(
    val section: BlapSection,
    val isCollapsed: Boolean,
    /** Rooms to render (collapse rule already applied). */
    val rooms: List<RoomListRoomSummary>,
)

/**
 * Splits summaries into sections. Non-room entries (invites, knocks) are returned separately
 * and render on top, ungrouped. A collapsed section keeps rooms that would notify the user
 * visible (same rule as desktop).
 *
 * Section order matches desktop's YapRoomList everywhere, Home included:
 * text channels, voice channels, DMs last.
 */
fun buildBlapSections(
    summaries: List<RoomListRoomSummary>,
    voiceRoomIds: Set<RoomId>,
    collapsedSections: Set<String>,
    manualOrder: List<RoomId> = emptyList(),
): Pair<List<RoomListRoomSummary>, List<BlapSectionEntry>> {
    val (rooms, special) = summaries.partition {
        it.displayType == io.element.android.features.home.impl.model.RoomSummaryDisplayType.ROOM
    }
    val bySection = rooms.groupBy { summary ->
        when {
            summary.isDm -> BlapSection.Dm
            summary.roomId in voiceRoomIds -> BlapSection.Voice
            else -> BlapSection.Text
        }
    }
    // Manual drag-and-drop placements first, unplaced rooms keep their (stable)
    // default order after them — same semantics as desktop's YapRoomList.
    val manualIndex = manualOrder.withIndex().associate { (index, id) -> id to index }
    val sectionOrder = listOf(BlapSection.Text, BlapSection.Voice, BlapSection.Dm)
    val entries = sectionOrder.mapNotNull { section ->
        val sectionRooms = (bySection[section] ?: return@mapNotNull null)
            .sortedBy { manualIndex[it.roomId] ?: Int.MAX_VALUE }
        val isCollapsed = section.key in collapsedSections
        BlapSectionEntry(
            section = section,
            isCollapsed = isCollapsed,
            rooms = if (isCollapsed) sectionRooms.filter { it.isHighlighted } else sectionRooms,
        )
    }
    return special to entries
}
