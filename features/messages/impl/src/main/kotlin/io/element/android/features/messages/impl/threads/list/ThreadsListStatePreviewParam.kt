/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.threads.list

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import io.element.android.libraries.designsystem.preview.ROOM_NAME
import io.element.android.libraries.matrix.api.core.RoomId
import io.element.android.libraries.matrix.api.core.ThreadId
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

class ThreadsListStatePreviewParam : PreviewParameterProvider<ThreadsListState> {
    override val values: Sequence<ThreadsListState>
        get() = sequenceOf(
            aThreadsListState(threads = List(10) { aThreadListRowItem(threadId = ThreadId("\$thread-$it")) }),
            aThreadsListState(isLoading = true),
            aThreadsListState(),
        )
}

fun aThreadsListState(
    threads: List<ThreadListRowItem> = emptyList(),
    isLoading: Boolean = false,
    eventSink: (ThreadsListEvent) -> Unit = {},
) = ThreadsListState(
    roomId = RoomId("!room-id:server"),
    roomName = ROOM_NAME,
    roomAvatarUrl = null,
    heroes = persistentListOf(),
    threads = threads.toImmutableList(),
    isLoading = isLoading,
    isRoomTombstoned = false,
    eventSink = eventSink,
)
