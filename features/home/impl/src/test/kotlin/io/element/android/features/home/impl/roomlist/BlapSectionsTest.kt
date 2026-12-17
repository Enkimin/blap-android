/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.home.impl.roomlist

import com.google.common.truth.Truth.assertThat
import io.element.android.features.home.impl.model.RoomListRoomSummary
import io.element.android.features.home.impl.model.RoomSummaryDisplayType
import io.element.android.features.home.impl.model.aRoomListRoomSummary
import io.element.android.libraries.matrix.api.core.RoomId
import io.element.android.libraries.matrix.api.room.RoomType
import org.junit.Test

class BlapSectionsTest {
    private val text1 = aRoomListRoomSummary(id = "!text1:domain")
    private val text2 = aRoomListRoomSummary(id = "!text2:domain")
    private val voice = aRoomListRoomSummary(id = "!voice:domain")
    private val dm1 = aRoomListRoomSummary(id = "!dm1:domain", isDm = true)
    private val dm2 = aRoomListRoomSummary(id = "!dm2:domain", isDm = true)
    private val voiceRoomIds = setOf(voice.roomId)

    private fun build(
        summaries: List<RoomListRoomSummary>,
        collapsedSections: Set<String> = emptySet(),
        manualOrder: List<RoomId> = emptyList(),
        dmStarredOnly: Boolean = false,
        inSpace: Boolean = false,
        groups: List<BlapGroup> = emptyList(),
        roomGroups: Map<RoomId, String> = emptyMap(),
        sectionOrder: List<String> = emptyList(),
    ) = buildBlapSections(
        summaries = summaries,
        voiceRoomIds = voiceRoomIds,
        collapsedSections = collapsedSections,
        manualOrder = manualOrder,
        dmStarredOnly = dmStarredOnly,
        inSpace = inSpace,
        groups = groups,
        roomGroups = roomGroups,
        sectionOrder = sectionOrder,
    )

    private fun List<BlapSectionEntry>.ids() = map { entry -> entry.key to entry.rooms.map { it.roomId.value } }

    @Test
    fun `video rooms are voice channels, other rooms are not`() {
        assertThat(RoomType.Other("org.matrix.msc3417.call").isBlapVoiceRoom()).isTrue()
        assertThat(RoomType.Other("io.element.video").isBlapVoiceRoom()).isTrue()
        assertThat(RoomType.Other("org.example.other").isBlapVoiceRoom()).isFalse()
        assertThat(RoomType.Room.isBlapVoiceRoom()).isFalse()
        assertThat(RoomType.Space.isBlapVoiceRoom()).isFalse()
    }

    @Test
    fun `only ids starting with the group prefix are user groups`() {
        assertThat(isBlapCustomSection("g:abc")).isTrue()
        assertThat(isBlapCustomSection("text")).isFalse()
        assertThat(isBlapCustomSection("dm")).isFalse()
    }

    @Test
    fun `sections default to text, voice, then DMs, with groups after`() {
        val groups = listOf(BlapGroup("g:1", "One"), BlapGroup("g:2", "Two"))
        assertThat(blapSectionOrder(emptyList(), groups)).containsExactly("text", "voice", "dm", "g:1", "g:2").inOrder()
    }

    @Test
    fun `a stored order is kept, unknown ids dropped and new sections appended`() {
        val groups = listOf(BlapGroup("g:1", "One"), BlapGroup("g:2", "Two"))
        val order = blapSectionOrder(listOf("g:2", "g:gone", "dm"), groups)
        assertThat(order).containsExactly("g:2", "dm", "text", "voice", "g:1").inOrder()
    }

    @Test
    fun `rooms are split into text, voice and DM sections`() {
        val (special, entries) = build(listOf(dm1, text1, voice, text2))
        assertThat(special).isEmpty()
        assertThat(entries.ids()).containsExactly(
            "text" to listOf("!text1:domain", "!text2:domain"),
            "voice" to listOf("!voice:domain"),
            "dm" to listOf("!dm1:domain"),
        ).inOrder()
        assertThat(entries.map { it.section }).containsExactly(BlapSection.Text, BlapSection.Voice, BlapSection.Dm).inOrder()
        assertThat(entries.none { it.isCustom }).isTrue()
    }

    @Test
    fun `a built-in section with no rooms is left out`() {
        val (_, entries) = build(listOf(text1))
        assertThat(entries.map { it.key }).containsExactly("text")
    }

    @Test
    fun `a user group is shown even when empty, with its name`() {
        val (_, entries) = build(listOf(text1), groups = listOf(BlapGroup("g:1", "Friends")))
        assertThat(entries.ids()).containsExactly(
            "text" to listOf("!text1:domain"),
            "g:1" to emptyList<String>(),
        ).inOrder()
        val group = entries.last()
        assertThat(group.title).isEqualTo("Friends")
        assertThat(group.section).isNull()
        assertThat(group.isCustom).isTrue()
    }

    @Test
    fun `a room assigned to a group shows there instead of its own section`() {
        val (_, entries) = build(
            listOf(text1, text2, dm1),
            groups = listOf(BlapGroup("g:1", "Friends")),
            roomGroups = mapOf(text2.roomId to "g:1", dm1.roomId to "g:1"),
        )
        assertThat(entries.ids()).containsExactly(
            "text" to listOf("!text1:domain"),
            "g:1" to listOf("!text2:domain", "!dm1:domain"),
        ).inOrder()
    }

    @Test
    fun `a room assigned to a group that no longer exists goes back to its own section`() {
        val (_, entries) = build(listOf(text1), roomGroups = mapOf(text1.roomId to "g:deleted"))
        assertThat(entries.ids()).containsExactly("text" to listOf("!text1:domain"))
    }

    @Test
    fun `sections follow the stored order`() {
        val (_, entries) = build(listOf(text1, voice, dm1), sectionOrder = listOf("dm", "voice"))
        assertThat(entries.map { it.key }).containsExactly("dm", "voice", "text").inOrder()
    }

    @Test
    fun `rooms placed by hand come first in that order, the rest keep theirs`() {
        val text3 = aRoomListRoomSummary(id = "!text3:domain")
        val (_, entries) = build(listOf(text1, text2, text3), manualOrder = listOf(text3.roomId, text2.roomId))
        assertThat(entries.ids()).containsExactly(
            "text" to listOf("!text3:domain", "!text2:domain", "!text1:domain"),
        )
    }

    @Test
    fun `a collapsed section keeps only rooms that would notify and pending invites`() {
        val unread = aRoomListRoomSummary(id = "!unread:domain", numberOfUnreadNotifications = 1)
        val markedUnread = aRoomListRoomSummary(id = "!marked:domain", isMarkedUnread = true)
        val (_, entries) = build(listOf(text1, unread, markedUnread), collapsedSections = setOf("text"))
        assertThat(entries.single().isCollapsed).isTrue()
        assertThat(entries.ids()).containsExactly("text" to listOf("!unread:domain", "!marked:domain"))
    }

    @Test
    fun `a collapsed section with nothing to show still has its header`() {
        val (_, entries) = build(listOf(text1, dm1), collapsedSections = setOf("text"))
        assertThat(entries.ids()).containsExactly(
            "text" to emptyList<String>(),
            "dm" to listOf("!dm1:domain"),
        ).inOrder()
    }

    @Test
    fun `invites and knocks to rooms stay on top, outside the sections`() {
        val invite = aRoomListRoomSummary(id = "!invite:domain", displayType = RoomSummaryDisplayType.INVITE)
        val knock = aRoomListRoomSummary(id = "!knock:domain", displayType = RoomSummaryDisplayType.KNOCKED)
        val (special, entries) = build(listOf(invite, text1, knock))
        assertThat(special.map { it.roomId.value }).containsExactly("!invite:domain", "!knock:domain").inOrder()
        assertThat(entries.ids()).containsExactly("text" to listOf("!text1:domain"))
    }

    @Test
    fun `a DM invite is pinned to the top of the DM section`() {
        val dmInvite = aRoomListRoomSummary(id = "!dminvite:domain", isDm = true, displayType = RoomSummaryDisplayType.INVITE)
        val (special, entries) = build(listOf(dm1, dm2, dmInvite))
        assertThat(special).isEmpty()
        assertThat(entries.ids()).containsExactly(
            "dm" to listOf("!dminvite:domain", "!dm1:domain", "!dm2:domain"),
        )
    }

    @Test
    fun `a DM invite cannot be moved into a group`() {
        val dmInvite = aRoomListRoomSummary(id = "!dminvite:domain", isDm = true, displayType = RoomSummaryDisplayType.INVITE)
        val (_, entries) = build(
            listOf(dmInvite),
            groups = listOf(BlapGroup("g:1", "Friends")),
            roomGroups = mapOf(dmInvite.roomId to "g:1"),
        )
        assertThat(entries.ids()).containsExactly(
            "dm" to listOf("!dminvite:domain"),
            "g:1" to emptyList<String>(),
        ).inOrder()
    }

    @Test
    fun `a collapsed DM section still shows a pending invite`() {
        val dmInvite = aRoomListRoomSummary(id = "!dminvite:domain", isDm = true, displayType = RoomSummaryDisplayType.INVITE)
        val (_, entries) = build(listOf(dm1, dmInvite), collapsedSections = setOf("dm"))
        assertThat(entries.ids()).containsExactly("dm" to listOf("!dminvite:domain"))
    }

    @Test
    fun `the starred view keeps favourite DMs, invites and DMs that would notify`() {
        val starred = aRoomListRoomSummary(id = "!starred:domain", isDm = true, isFavorite = true)
        val unread = aRoomListRoomSummary(id = "!unread:domain", isDm = true, numberOfUnreadNotifications = 2)
        val dmInvite = aRoomListRoomSummary(id = "!dminvite:domain", isDm = true, displayType = RoomSummaryDisplayType.INVITE)
        val (_, entries) = build(listOf(dm1, starred, unread, dmInvite, text1), dmStarredOnly = true)
        assertThat(entries.ids()).containsExactly(
            "text" to listOf("!text1:domain"),
            "dm" to listOf("!dminvite:domain", "!starred:domain", "!unread:domain"),
        ).inOrder()
    }

    @Test
    fun `the starred view does not hide rooms outside the DM section`() {
        val (_, entries) = build(listOf(text1, voice), dmStarredOnly = true)
        assertThat(entries.map { it.key }).containsExactly("text", "voice").inOrder()
    }

    @Test
    fun `inside a space there is no DM section and a DM invite stays on top`() {
        val dmInvite = aRoomListRoomSummary(id = "!dminvite:domain", isDm = true, displayType = RoomSummaryDisplayType.INVITE)
        val (special, entries) = build(listOf(text1, dm1, dmInvite), inSpace = true)
        assertThat(special.map { it.roomId.value }).containsExactly("!dminvite:domain")
        assertThat(entries.ids()).containsExactly("text" to listOf("!text1:domain"))
    }

    @Test
    fun `nothing to show gives no sections`() {
        val (special, entries) = build(emptyList())
        assertThat(special).isEmpty()
        assertThat(entries).isEmpty()
    }

    @Test
    fun `rooms of built-in sections and user groups are draggable, pending invites are not`() {
        val dmInvite = aRoomListRoomSummary(id = "!dminvite:domain", isDm = true, displayType = RoomSummaryDisplayType.INVITE)
        val (_, entries) = build(
            listOf(text1, text2, dm1, dmInvite),
            groups = listOf(BlapGroup("g:a", "Group A")),
            roomGroups = mapOf(text2.roomId to "g:a"),
        )
        assertThat(blapDraggableRoomSections(entries)).isEqualTo(
            mapOf(
                text1.roomId to "text",
                text2.roomId to "g:a",
                dm1.roomId to "dm",
            )
        )
    }

    private val a = RoomId("!a:domain")
    private val b = RoomId("!b:domain")
    private val c = RoomId("!c:domain")
    private val d = RoomId("!d:domain")

    @Test
    fun `a room moves to the slot of another room of its section`() {
        val sections = mapOf(a to "text", b to "text", c to "text", d to "dm")
        assertThat(moveBlapRoom(listOf(a, b, c, d), sections, from = a, to = c)).containsExactly(b, c, a, d).inOrder()
        assertThat(moveBlapRoom(listOf(a, b, c, d), sections, from = c, to = a)).containsExactly(c, a, b, d).inOrder()
    }

    @Test
    fun `a room moves within a user group`() {
        val sections = mapOf(a to "g:a", b to "g:a", c to "text")
        assertThat(moveBlapRoom(listOf(c, a, b), sections, from = b, to = a)).containsExactly(c, b, a).inOrder()
    }

    @Test
    fun `a room does not move to another section, onto itself or onto something that is not draggable`() {
        val sections = mapOf(a to "text", b to "dm", c to "g:a")
        val order = listOf(a, b, c, d)
        assertThat(moveBlapRoom(order, sections, from = a, to = b)).isNull()
        assertThat(moveBlapRoom(order, sections, from = a, to = c)).isNull()
        assertThat(moveBlapRoom(order, sections, from = c, to = a)).isNull()
        assertThat(moveBlapRoom(order, sections, from = a, to = a)).isNull()
        // d is listed but not draggable (a pending invite)
        assertThat(moveBlapRoom(order, sections, from = a, to = d)).isNull()
        assertThat(moveBlapRoom(order, sections, from = d, to = a)).isNull()
    }

    @Test
    fun `merging an arranged order into an empty saved order gives the arranged order`() {
        assertThat(mergeBlapRoomOrder(saved = emptyList(), arranged = listOf(b, a))).containsExactly(b, a).inOrder()
    }

    @Test
    fun `merging keeps the positions of saved rooms that were not on screen`() {
        val hidden1 = RoomId("!hidden1:domain")
        val hidden2 = RoomId("!hidden2:domain")
        val merged = mergeBlapRoomOrder(saved = listOf(hidden1, a, hidden2, b, c), arranged = listOf(c, a, b))
        assertThat(merged).containsExactly(hidden1, c, hidden2, a, b).inOrder()
    }

    @Test
    fun `merging puts arranged rooms that had no saved position last, in their arranged order`() {
        val hidden = RoomId("!hidden:domain")
        val merged = mergeBlapRoomOrder(saved = listOf(a, hidden), arranged = listOf(d, c, a))
        assertThat(merged).containsExactly(d, hidden, c, a).inOrder()
    }

    @Test
    fun `merging the same arranged order twice changes nothing`() {
        val hidden = RoomId("!hidden:domain")
        val once = mergeBlapRoomOrder(saved = listOf(a, hidden, b), arranged = listOf(b, c, a))
        assertThat(mergeBlapRoomOrder(saved = once, arranged = listOf(b, c, a))).isEqualTo(once)
    }
}
