/*
 * Copyright (c) 2026 Element Creations Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.threads

import com.google.common.truth.Truth.assertThat
import io.element.android.features.messages.impl.fixtures.aTimelineItemContentFactory
import io.element.android.features.messages.impl.messagesummary.FakeMessageSummaryFormatter
import io.element.android.features.messages.impl.threads.list.ThreadsListEvent
import io.element.android.features.messages.impl.threads.list.ThreadsListPresenter
import io.element.android.features.messages.impl.threads.list.aThreadListItem
import io.element.android.libraries.dateformatter.test.FakeDateFormatter
import io.element.android.libraries.matrix.api.room.threads.ThreadListPaginationStatus
import io.element.android.libraries.matrix.test.AN_AVATAR_URL
import io.element.android.libraries.matrix.test.A_ROOM_ID
import io.element.android.libraries.matrix.test.A_ROOM_NAME
import io.element.android.libraries.matrix.test.room.FakeJoinedRoom
import io.element.android.libraries.matrix.test.room.threads.FakeThreadsListService
import io.element.android.tests.testutils.lambda.lambdaRecorder
import io.element.android.tests.testutils.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ThreadsListPresenterTest {
    @Test
    fun `present - initial state`() = runTest {
        createThreadsListPresenter().test {
            awaitItem().run {
                assertThat(threads).isEmpty()
                assertThat(isLoading).isTrue()
                assertThat(roomId).isEqualTo(A_ROOM_ID)
                assertThat(roomName).isEqualTo(A_ROOM_NAME)
                assertThat(roomAvatarUrl).isEqualTo(AN_AVATAR_URL)
            }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `present - paginate`() = runTest {
        val paginateRecorder = lambdaRecorder<Result<Unit>> { Result.success(Unit) }
        val threadsListService = FakeThreadsListService(paginate = paginateRecorder)
        val room = FakeJoinedRoom(threadsListService = threadsListService)
        createThreadsListPresenter(room).test {
            // Loading first, then the empty first page
            skipItems(1)
            val initialItem = awaitItem()

            // Pagination is automatically triggered on start, so we should have one call to paginate already
            paginateRecorder.assertions().isCalledOnce()

            initialItem.eventSink(ThreadsListEvent.Paginate)

            // Simulate a pagination result
            threadsListService.emit(listOf(aThreadListItem()))

            // We should have a second call to paginate after the event is sent
            paginateRecorder.assertions().isCalledExactly(2)

            // And we receive the new items
            assertThat(awaitItem().threads).isNotEmpty()
        }
    }

    @Test
    fun `present - is loading until the first page is back, then empty`() = runTest {
        val firstPage = CompletableDeferred<Unit>()
        val threadsListService = FakeThreadsListService(
            paginate = {
                firstPage.await()
                Result.success(Unit)
            },
        )
        createThreadsListPresenter(FakeJoinedRoom(threadsListService = threadsListService)).test {
            awaitItem().run {
                assertThat(isLoading).isTrue()
                assertThat(threads).isEmpty()
            }
            firstPage.complete(Unit)
            awaitItem().run {
                assertThat(isLoading).isFalse()
                assertThat(threads).isEmpty()
            }
        }
    }

    @Test
    fun `present - is not loading once threads are there`() = runTest {
        val threadsListService = FakeThreadsListService(
            items = MutableStateFlow(listOf(aThreadListItem())),
        )
        createThreadsListPresenter(FakeJoinedRoom(threadsListService = threadsListService)).test {
            assertThat(awaitItem().isLoading).isTrue()
            val loaded = expectMostRecentItem()
            assertThat(loaded.isLoading).isFalse()
            assertThat(loaded.threads).hasSize(1)
        }
    }

    @Test
    fun `present - an empty list is loading again while a page is being fetched`() = runTest {
        val paginationStatus = MutableStateFlow<ThreadListPaginationStatus>(ThreadListPaginationStatus.Idle(hasMoreToLoad = true))
        val threadsListService = FakeThreadsListService(paginationStatus = paginationStatus)
        createThreadsListPresenter(FakeJoinedRoom(threadsListService = threadsListService)).test {
            skipItems(1)
            assertThat(awaitItem().isLoading).isFalse()
            paginationStatus.value = ThreadListPaginationStatus.Loading
            assertThat(awaitItem().isLoading).isTrue()
            paginationStatus.value = ThreadListPaginationStatus.Idle(hasMoreToLoad = false)
            assertThat(awaitItem().isLoading).isFalse()
        }
    }

    private fun createThreadsListPresenter(
        room: FakeJoinedRoom = FakeJoinedRoom(),
    ): ThreadsListPresenter {
        return ThreadsListPresenter(
            room = room,
            timelineItemContentFactory = aTimelineItemContentFactory(),
            messageSummaryFormatter = FakeMessageSummaryFormatter(),
            dateFormatter = FakeDateFormatter(),
        )
    }
}
