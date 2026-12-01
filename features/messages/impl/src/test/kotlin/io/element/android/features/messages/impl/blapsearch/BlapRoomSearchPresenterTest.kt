/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.blapsearch

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.ReceiveTurbine
import com.google.common.truth.Truth.assertThat
import io.element.android.libraries.dateformatter.test.FakeDateFormatter
import io.element.android.libraries.matrix.api.core.EventId
import io.element.android.libraries.matrix.api.core.UniqueId
import io.element.android.libraries.matrix.api.media.ImageInfo
import io.element.android.libraries.matrix.api.room.CreateTimelineParams
import io.element.android.libraries.matrix.api.search.MessageSearchPaginationState
import io.element.android.libraries.matrix.api.search.MessageSearchResult
import io.element.android.libraries.matrix.api.timeline.MatrixTimelineItem
import io.element.android.libraries.matrix.api.timeline.Timeline
import io.element.android.libraries.matrix.api.timeline.item.event.EventContent
import io.element.android.libraries.matrix.api.timeline.item.event.FileMessageType
import io.element.android.libraries.matrix.api.timeline.item.event.ImageMessageType
import io.element.android.libraries.matrix.api.timeline.item.event.VideoMessageType
import io.element.android.libraries.matrix.test.A_ROOM_ID
import io.element.android.libraries.matrix.test.A_USER_ID
import io.element.android.libraries.matrix.test.FakeMatrixClient
import io.element.android.libraries.matrix.test.media.aMediaSource
import io.element.android.libraries.matrix.test.room.FakeJoinedRoom
import io.element.android.libraries.matrix.test.search.FakeMessageSearch
import io.element.android.libraries.matrix.test.search.FakeMessageSearchService
import io.element.android.libraries.matrix.test.timeline.FakeTimeline
import io.element.android.libraries.matrix.test.timeline.aMessageContent
import io.element.android.libraries.matrix.test.timeline.aProfileChangeMessageContent
import io.element.android.libraries.matrix.test.timeline.aProfileDetails
import io.element.android.libraries.matrix.test.timeline.aStickerContent
import io.element.android.libraries.matrix.test.timeline.anEventTimelineItem
import io.element.android.tests.testutils.test
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BlapRoomSearchPresenterTest {
    private val anImageInfo = ImageInfo(null, null, null, null, null, null, null)

    private val text = aResult("\$text", aMessageContent("plain cat words"))
    private val link = aResult("\$link", aMessageContent("a cat at https://example.org/cat"))
    private val image = aResult("\$image", aMessageContent(messageType = ImageMessageType("cat.png", null, null, aMediaSource("mxc://cat"), null)))
    private val captionedImage = aResult(
        "\$captioned",
        aMessageContent(messageType = ImageMessageType("cat2.png", "see https://example.org", null, aMediaSource("mxc://cat2"), null)),
    )
    private val video = aResult("\$video", aMessageContent(messageType = VideoMessageType("cat.mp4", null, null, aMediaSource("mxc://video"), null)))
    private val sticker = aResult("\$sticker", aStickerContent(filename = "cat-sticker.png", info = anImageInfo, mediaSource = aMediaSource("mxc://sticker")))
    private val file = aResult("\$file", aMessageContent(messageType = FileMessageType("cat.pdf", null, null, aMediaSource("mxc://file"), null)))
    private val notAMessage = aResult("\$profile", aProfileChangeMessageContent())
    private val everything = listOf(text, link, image, captionedImage, video, sticker, file, notAMessage)

    @Test
    fun `search starts closed, on the Text tab, with nothing to show`() = runTest {
        val service = FakeMessageSearchService()
        createPresenter(service = service).test {
            val state = awaitItem()
            assertThat(state.isActive).isFalse()
            assertThat(state.selectedTab).isEqualTo(BlapRoomSearchTab.Text)
            assertThat(state.query.text.toString()).isEmpty()
            assertThat(state.results).isEmpty()
            assertThat(state.canPaginate).isFalse()
            // The search only ever looks in this room
            assertThat(service.createMessageSearchCallCount).isEqualTo(1)
            assertThat(service.lastRoomId).isEqualTo(A_ROOM_ID)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `the Text tab shows what is not a picture, video or sticker`() = runTest {
        val search = FakeMessageSearch()
        createPresenter(search = search).test {
            val state = openWithQuery(search, "  cat ")
            // The query is sent without the spaces around it
            assertThat(search.lastQuery).isEqualTo("cat")
            assertThat(state.ids()).containsExactly("\$text", "\$link", "\$file").inOrder()
            assertThat(state.results.none { it.isMedia }).isTrue()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `the Images tab shows pictures, videos and stickers, with what to draw for each`() = runTest {
        val search = FakeMessageSearch()
        createPresenter(search = search).test {
            openWithQuery(search, "cat").eventSink(BlapRoomSearchEvent.SelectTab(BlapRoomSearchTab.Images))
            val state = awaitState { it.selectedTab == BlapRoomSearchTab.Images }
            assertThat(state.ids()).containsExactly("\$image", "\$captioned", "\$video", "\$sticker").inOrder()
            assertThat(state.results.all { it.isMedia }).isTrue()
            // A picture or sticker without a thumbnail of its own is drawn from the file itself
            assertThat(state.results[0].thumbnail?.source).isEqualTo(aMediaSource("mxc://cat"))
            assertThat(state.results[3].thumbnail?.source).isEqualTo(aMediaSource("mxc://sticker"))
            // A video without a thumbnail has nothing to draw
            assertThat(state.results[2].thumbnail).isNull()
            // A captioned picture is listed by its caption, the others by file name
            assertThat(state.results.map { it.body }).containsExactly("cat.png", "see https://example.org", "cat.mp4", "cat-sticker.png").inOrder()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `the Links tab shows messages with a link, but not pictures captioned with one`() = runTest {
        val search = FakeMessageSearch()
        createPresenter(search = search).test {
            openWithQuery(search, "cat").eventSink(BlapRoomSearchEvent.SelectTab(BlapRoomSearchTab.Links))
            val state = awaitState { it.selectedTab == BlapRoomSearchTab.Links }
            assertThat(state.ids()).containsExactly("\$link")
            assertThat(state.results.single().hasLink).isTrue()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a file or a dotted word is not a link`() = runTest {
        val search = FakeMessageSearch()
        val results = listOf(
            file,
            aResult("\$dotted", aMessageContent("say hello.world and example.com")),
            aResult("\$www", aMessageContent("try www.example.org")),
            link,
        )
        createPresenter(search = search).test {
            openWithQuery(search, "cat", results).eventSink(BlapRoomSearchEvent.SelectTab(BlapRoomSearchTab.Links))
            val state = awaitState { it.selectedTab == BlapRoomSearchTab.Links }
            assertThat(state.ids()).containsExactly("\$www", "\$link").inOrder()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `each result carries who sent it and when`() = runTest {
        val search = FakeMessageSearch()
        createPresenter(search = search).test {
            val state = openWithQuery(search, "cat")
            val first = state.results.first()
            assertThat(first.eventId).isEqualTo(EventId("\$text"))
            assertThat(first.senderName).isEqualTo("alice")
            assertThat(first.body).isEqualTo("plain cat words")
            assertThat(first.timestamp).isEqualTo("1234 TimeOrDate true")
            assertThat(first.hasLink).isFalse()
            assertThat(first.thumbnail).isNull()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `without a query the Text tab shows nothing, whatever the index last returned`() = runTest {
        val search = FakeMessageSearch()
        createPresenter(search = search).test {
            awaitItem().eventSink(BlapRoomSearchEvent.Toggle)
            search.emitResults(everything.toImmutableList())
            advanceAndSettle()
            val state = expectMostRecentItem()
            assertThat(state.isActive).isTrue()
            assertThat(state.results).isEmpty()
            assertThat(state.canPaginate).isFalse()
            assertThat(search.lastQuery).isEqualTo("")
        }
    }

    @Test
    fun `without a query the Links tab lists every message with a link`() = runTest {
        val search = FakeMessageSearch()
        createPresenter(search = search).test {
            awaitItem().eventSink(BlapRoomSearchEvent.Toggle)
            awaitState { it.isActive }.eventSink(BlapRoomSearchEvent.SelectTab(BlapRoomSearchTab.Links))
            advanceAndSettle()
            // The index is asked for anything that looks like a link
            assertThat(search.lastQuery).isEqualTo("http OR https OR www")
            // "http" alone also matches messages that only mention the word
            search.emitResults(listOf(link, aResult("\$word", aMessageContent("http is a protocol")), captionedImage).toImmutableList())
            val state = awaitState { it.results.isNotEmpty() }
            assertThat(state.ids()).containsExactly("\$link")
            assertThat(state.canPaginate).isTrue()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `without a query the Images tab browses the room's media, newest first`() = runTest {
        val search = FakeMessageSearch()
        val paginations = mutableListOf<Timeline.PaginationDirection>()
        val mediaTimeline = FakeTimeline(
            timelineItems = MutableStateFlow(
                listOf(
                    aTimelineItem("\$older", image.content),
                    aTimelineItem("\$afile", file.content),
                    aTimelineItem("\$newer", video.content),
                )
            ),
        ).apply {
            paginateLambda = { direction ->
                paginations += direction
                Result.success(true)
            }
        }
        val timelineParams = mutableListOf<CreateTimelineParams>()
        val room = FakeJoinedRoom(
            createTimelineResult = { params ->
                timelineParams += params
                Result.success(mediaTimeline)
            },
        )
        createPresenter(search = search, room = room).test {
            awaitItem().eventSink(BlapRoomSearchEvent.Toggle)
            awaitState { it.isActive }.eventSink(BlapRoomSearchEvent.SelectTab(BlapRoomSearchTab.Images))
            val state = awaitState { it.results.isNotEmpty() }
            assertThat(timelineParams).containsExactly(CreateTimelineParams.MediaOnly)
            // Files in the media timeline are not pictures
            assertThat(state.ids()).containsExactly("\$newer", "\$older").inOrder()
            assertThat(state.canPaginate).isTrue()
            // The first screen was filled without being asked
            assertThat(paginations).containsExactly(Timeline.PaginationDirection.BACKWARDS)

            // Asking for more goes to the media timeline, not the search index
            state.eventSink(BlapRoomSearchEvent.Paginate)
            advanceAndSettle()
            assertThat(paginations).hasSize(2)
            assertThat(search.paginateCallCount).isEqualTo(0)

            // Leaving the tab closes the media timeline
            state.eventSink(BlapRoomSearchEvent.SelectTab(BlapRoomSearchTab.Text))
            awaitState { it.selectedTab == BlapRoomSearchTab.Text && it.results.isEmpty() }
            advanceAndSettle()
            assertThat(mediaTimeline.closeCounter).isEqualTo(1)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `asking for more with a query goes to the search index, until it has no more`() = runTest {
        val search = FakeMessageSearch()
        createPresenter(search = search).test {
            val state = openWithQuery(search, "cat")
            assertThat(state.canPaginate).isTrue()
            state.eventSink(BlapRoomSearchEvent.Paginate)
            advanceAndSettle()
            assertThat(search.paginateCallCount).isEqualTo(1)

            search.emitPaginationState(MessageSearchPaginationState.Idle(endReached = true))
            assertThat(awaitState { !it.canPaginate }.results).isNotEmpty()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `clearing the query keeps the search open on the same tab`() = runTest {
        val search = FakeMessageSearch()
        createPresenter(search = search).test {
            openWithQuery(search, "cat").eventSink(BlapRoomSearchEvent.SelectTab(BlapRoomSearchTab.Links))
            awaitState { it.selectedTab == BlapRoomSearchTab.Links }.eventSink(BlapRoomSearchEvent.ClearQuery)
            advanceAndSettle()
            val state = expectMostRecentItem()
            assertThat(state.query.text.toString()).isEmpty()
            assertThat(state.isActive).isTrue()
            assertThat(state.selectedTab).isEqualTo(BlapRoomSearchTab.Links)
        }
    }

    @Test
    fun `closing the search clears the query and goes back to the Text tab`() = runTest {
        val search = FakeMessageSearch()
        createPresenter(search = search).test {
            openWithQuery(search, "cat").eventSink(BlapRoomSearchEvent.SelectTab(BlapRoomSearchTab.Images))
            awaitState { it.selectedTab == BlapRoomSearchTab.Images }.eventSink(BlapRoomSearchEvent.Toggle)
            advanceAndSettle()
            val state = expectMostRecentItem()
            assertThat(state.isActive).isFalse()
            assertThat(state.selectedTab).isEqualTo(BlapRoomSearchTab.Text)
            assertThat(state.query.text.toString()).isEmpty()
            assertThat(state.results).isEmpty()
        }
    }

    @Test
    fun `when message search is not available the screen still opens, with no results`() = runTest {
        val service = FakeMessageSearchService()
        createPresenter(service = service, isSearchAvailable = false).test {
            val initialState = awaitItem()
            initialState.eventSink(BlapRoomSearchEvent.Toggle)
            initialState.query.setTextAndPlaceCursorAtEnd("cat")
            advanceAndSettle()
            val state = expectMostRecentItem()
            assertThat(state.isActive).isTrue()
            assertThat(state.results).isEmpty()
            assertThat(state.canPaginate).isFalse()
            assertThat(service.createMessageSearchCallCount).isEqualTo(0)
            // Asking for more does nothing rather than failing
            state.eventSink(BlapRoomSearchEvent.Paginate)
            advanceAndSettle()
        }
    }

    private fun BlapRoomSearchState.ids() = results.map { it.eventId.value }

    /** Open the search, type [query], and return the state once the index has answered with [results]. */
    private suspend fun ReceiveTurbine<BlapRoomSearchState>.openWithQuery(
        search: FakeMessageSearch,
        query: String,
        results: List<MessageSearchResult> = everything,
    ): BlapRoomSearchState {
        val initialState = awaitItem()
        initialState.eventSink(BlapRoomSearchEvent.Toggle)
        initialState.query.setTextAndPlaceCursorAtEnd(query)
        search.emitResults(results.toImmutableList())
        return awaitState { it.isActive && it.results.isNotEmpty() }.also {
            advanceAndSettle()
        }
    }

    /** Skip states until one matches. */
    private suspend fun ReceiveTurbine<BlapRoomSearchState>.awaitState(predicate: (BlapRoomSearchState) -> Boolean): BlapRoomSearchState {
        while (true) {
            val state = awaitItem()
            if (predicate(state)) return state
        }
    }

    /** Let the typing delay and anything it started run. */
    private suspend fun advanceAndSettle() {
        kotlinx.coroutines.delay(500)
    }

    private fun aResult(eventId: String, content: EventContent) = MessageSearchResult(
        roomId = A_ROOM_ID,
        eventId = EventId(eventId),
        senderId = A_USER_ID,
        senderProfile = aProfileDetails(),
        content = content,
        timestamp = 1234,
    )

    private fun aTimelineItem(eventId: String, content: EventContent) = MatrixTimelineItem.Event(
        uniqueId = UniqueId(eventId),
        event = anEventTimelineItem(eventId = EventId(eventId), content = content),
    )

    private fun createPresenter(
        search: FakeMessageSearch = FakeMessageSearch(),
        service: FakeMessageSearchService = FakeMessageSearchService(search),
        isSearchAvailable: Boolean = true,
        room: FakeJoinedRoom = FakeJoinedRoom(),
    ) = BlapRoomSearchPresenter(
        room = room,
        matrixClient = FakeMatrixClient(isMessageSearchAvailable = isSearchAvailable, messageSearchService = service),
        dateFormatter = FakeDateFormatter(),
    )
}
