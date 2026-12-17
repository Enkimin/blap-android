/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.home.impl.roomlist

import io.element.android.features.home.impl.model.RoomListRoomSummary
import io.element.android.features.home.impl.model.RoomSummaryDisplayType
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

/** A user-created group (section). Ids are prefixed `g:` like on desktop. */
data class BlapGroup(val id: String, val name: String)

const val BLAP_GROUP_PREFIX = "g:"

fun isBlapCustomSection(key: String): Boolean = key.startsWith(BLAP_GROUP_PREFIX)

/** Element video rooms are Blap's "voice channels", like on desktop. */
fun RoomType.isBlapVoiceRoom(): Boolean {
    return this is RoomType.Other && (type == "org.matrix.msc3417.call" || type == "io.element.video")
}

data class BlapSectionEntry(
    /** Built-in section key or a user group id. */
    val key: String,
    /** Built-in section, or null for a user-created group. */
    val section: BlapSection?,
    /** Group name for user-created groups (built-ins are labelled from resources). */
    val title: String?,
    val isCollapsed: Boolean,
    /** Rooms to render (collapse rule already applied). */
    val rooms: List<RoomListRoomSummary>,
) {
    val isCustom: Boolean get() = section == null
}

/**
 * Resolves the display order of sections: the stored order with unknown ids dropped,
 * then any built-in or group not yet placed appended (desktop's getSectionOrder).
 */
fun blapSectionOrder(stored: List<String>, groups: List<BlapGroup>): List<String> {
    val known = BlapSection.entries.map { it.key } + groups.map { it.id }
    val order = stored.filter { it in known }.toMutableList()
    for (key in known) if (key !in order) order += key
    return order
}

/**
 * Splits summaries into sections. Non-room entries (invites, knocks) are returned separately
 * and render on top, ungrouped. A collapsed section keeps rooms that would notify the user
 * visible (same rule as desktop).
 *
 * Section order defaults to text channels, voice channels, DMs last, but the user can
 * reorder sections and create their own groups; a room dragged/moved into a group renders
 * there instead of its natural section ([roomGroups]). Built-in sections hide when empty,
 * user groups always render so they can be filled.
 *
 * DMs live in Home only: with [inSpace] set the DM section is dropped entirely (like
 * desktop) and a pending DM invite stays in the ungrouped block on top instead.
 */
fun buildBlapSections(
    summaries: List<RoomListRoomSummary>,
    voiceRoomIds: Set<RoomId>,
    collapsedSections: Set<String>,
    manualOrder: List<RoomId> = emptyList(),
    dmStarredOnly: Boolean = false,
    inSpace: Boolean = false,
    groups: List<BlapGroup> = emptyList(),
    roomGroups: Map<RoomId, String> = emptyMap(),
    sectionOrder: List<String> = emptyList(),
): Pair<List<RoomListRoomSummary>, List<BlapSectionEntry>> {
    // In Home, DM invites are pinned into the DM section — a pending chat request otherwise
    // rendered at the top, nowhere near the existing DMs, and was easily missed.
    // Other non-room entries (knocks, channel/space invites) still render on top, ungrouped.
    val (rooms, special) = summaries
        .filterNot { inSpace && it.isDm && it.displayType == RoomSummaryDisplayType.ROOM }
        .partition {
            it.displayType == RoomSummaryDisplayType.ROOM ||
                (!inSpace && it.displayType == RoomSummaryDisplayType.INVITE && it.isDm)
        }
    val groupIds = groups.map { it.id }.toSet()
    fun naturalSection(summary: RoomListRoomSummary): BlapSection = when {
        summary.isDm -> BlapSection.Dm
        summary.roomId in voiceRoomIds -> BlapSection.Voice
        else -> BlapSection.Text
    }
    val byKey = rooms.groupBy { summary ->
        // Invites can't be moved into a group; joined rooms follow their assignment.
        val assigned = roomGroups[summary.roomId]?.takeIf { it in groupIds && summary.displayType == RoomSummaryDisplayType.ROOM }
        assigned ?: naturalSection(summary).key
    }
    // Manual drag-and-drop placements first, unplaced rooms keep their (stable)
    // default order after them — same semantics as desktop's YapRoomList.
    val manualIndex = manualOrder.withIndex().associate { (index, id) -> id to index }
    val groupsById = groups.associateBy { it.id }
    val entries = blapSectionOrder(sectionOrder, groups).mapNotNull { key ->
        val builtIn = BlapSection.entries.firstOrNull { it.key == key }
        val group = groupsById[key]
        if (builtIn == null && group == null) return@mapNotNull null
        var sectionRooms = byKey[key].orEmpty().sortedBy { manualIndex[it.roomId] ?: Int.MAX_VALUE }
        // Built-in sections hide when empty; a user group always shows (it may be empty).
        if (builtIn != null && sectionRooms.isEmpty()) return@mapNotNull null
        if (builtIn == BlapSection.Dm) {
            if (dmStarredOnly) {
                // "Starred view": favourited DMs, plus a pending invite always shows, plus an
                // unstarred DM that would notify (unread, not muted) surfaces until it's read.
                sectionRooms = sectionRooms.filter {
                    it.isFavorite || it.displayType == RoomSummaryDisplayType.INVITE || it.isHighlighted
                }
            }
            // Pending invites pin to the very top of the section (stable sort keeps the
            // rest of the order untouched).
            sectionRooms = sectionRooms.sortedBy { if (it.displayType == RoomSummaryDisplayType.INVITE) 0 else 1 }
        }
        val isCollapsed = key in collapsedSections
        BlapSectionEntry(
            key = key,
            section = builtIn,
            title = group?.name,
            isCollapsed = isCollapsed,
            // Collapse keeps notifying rooms and pending invites visible.
            rooms = if (isCollapsed) {
                sectionRooms.filter { it.isHighlighted || it.displayType == RoomSummaryDisplayType.INVITE }
            } else {
                sectionRooms
            },
        )
    }
    return special to entries
}

/**
 * Arrange mode: where each draggable room sits, by the key of its section (built-in key or
 * user group id). Pending invites are pinned by [buildBlapSections] and are not draggable.
 */
fun blapDraggableRoomSections(sections: List<BlapSectionEntry>): Map<RoomId, String> {
    return sections.flatMap { entry ->
        entry.rooms
            .filter { it.displayType == RoomSummaryDisplayType.ROOM }
            .map { it.roomId to entry.key }
    }.toMap()
}

/**
 * Arrange mode: moves [from] to the slot of [to] in the flat displayed [order].
 * Returns null when the move is not allowed — a room only moves within its own section
 * (built-in or user group), so a drag over another section drops nothing.
 */
fun moveBlapRoom(
    order: List<RoomId>,
    sectionByRoom: Map<RoomId, String>,
    from: RoomId,
    to: RoomId,
): List<RoomId>? {
    if (from == to) return null
    val fromSection = sectionByRoom[from] ?: return null
    if (fromSection != sectionByRoom[to]) return null
    val fromIndex = order.indexOf(from)
    val toIndex = order.indexOf(to)
    if (fromIndex < 0 || toIndex < 0) return null
    return order.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
}

/**
 * Merges a freshly arranged [arranged] order (the rooms on screen) into the [saved] one.
 * Rooms that are saved but were not on screen (other filter, not loaded yet…) keep their
 * place relative to each other instead of losing it: the arranged rooms take over the slots
 * the arranged rooms had, in their new order, and rooms that had no slot yet go last.
 */
fun mergeBlapRoomOrder(saved: List<RoomId>, arranged: List<RoomId>): List<RoomId> {
    val arrangedDistinct = arranged.distinct()
    val arrangedSet = arrangedDistinct.toSet()
    val next = arrangedDistinct.iterator()
    val merged = ArrayList<RoomId>(saved.size + arrangedDistinct.size)
    for (id in saved.distinct()) {
        if (id in arrangedSet) {
            if (next.hasNext()) merged += next.next()
        } else {
            merged += id
        }
    }
    while (next.hasNext()) merged += next.next()
    return merged
}
