/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.matrix.impl.search

import io.element.android.libraries.matrix.api.core.EventId
import io.element.android.libraries.matrix.api.core.RoomId
import io.element.android.libraries.matrix.api.core.UserId
import io.element.android.libraries.matrix.api.search.MessageSearchResult
import io.element.android.libraries.matrix.api.search.MessageSearchService
import io.element.android.libraries.matrix.impl.timeline.item.event.TimelineEventContentMapper
import io.element.android.libraries.matrix.impl.timeline.item.event.map
import io.element.android.libraries.matrix.impl.util.mxCallbackFlow
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.matrix.rustcomponents.sdk.Client
import org.matrix.rustcomponents.sdk.SearchService
import org.matrix.rustcomponents.sdk.SearchServicePaginationStateListener
import org.matrix.rustcomponents.sdk.SearchServiceResult
import org.matrix.rustcomponents.sdk.SearchServiceResultsListener
import org.matrix.rustcomponents.sdk.SearchServiceResultsUpdate
import org.matrix.rustcomponents.sdk.use
import timber.log.Timber
import uniffi.matrix_sdk_ui.SearchServicePaginationState

/**
 * Wraps the Rust SDK's [SearchService] (local tantivy full-text index over decrypted
 * events). Results arrive as a diff stream, applied the same way as the room directory
 * search (see RoomDirectorySearchProcessor).
 */
class RustMessageSearchService(
    private val innerClient: Client,
    sessionCoroutineScope: CoroutineScope,
    private val sessionDispatcher: CoroutineDispatcher,
) : MessageSearchService {
    private val inner: SearchService by lazy { innerClient.searchService() }
    private val contentMapper = TimelineEventContentMapper()
    private val mutex = Mutex()

    private val currentResults: MutableSharedFlow<List<MessageSearchResult>> = MutableSharedFlow(replay = 1)
    override val results: Flow<List<MessageSearchResult>> = currentResults

    private val currentCanPaginate = MutableStateFlow(false)
    override val canPaginate: Flow<Boolean> = currentCanPaginate

    init {
        sessionCoroutineScope.launch(sessionDispatcher) {
            runCatching {
                mxCallbackFlow<List<SearchServiceResultsUpdate>> {
                    inner.subscribeToResults(object : SearchServiceResultsListener {
                        override fun onUpdate(updates: List<SearchServiceResultsUpdate>) {
                            trySendBlocking(updates)
                        }
                    })
                }.collect { updates -> postUpdates(updates) }
            }.onFailure {
                Timber.e(it, "Message search results subscription failed")
            }
        }
        sessionCoroutineScope.launch(sessionDispatcher) {
            runCatching {
                mxCallbackFlow<SearchServicePaginationState> {
                    inner.subscribeToPaginationStateUpdates(object : SearchServicePaginationStateListener {
                        override fun onUpdate(state: SearchServicePaginationState) {
                            trySendBlocking(state)
                        }
                    })
                }.collect { state ->
                    currentCanPaginate.value = state is SearchServicePaginationState.Idle && !state.endReached
                }
            }.onFailure {
                Timber.e(it, "Message search pagination subscription failed")
            }
        }
    }

    override suspend fun setQuery(query: String) {
        withContext(sessionDispatcher) {
            runCatching { inner.setQuery(query) }
                .onFailure { Timber.e(it, "Message search setQuery failed") }
        }
    }

    override suspend fun paginate() {
        withContext(sessionDispatcher) {
            runCatching { inner.paginate() }
                .onFailure { Timber.e(it, "Message search paginate failed") }
        }
    }

    private suspend fun postUpdates(updates: List<SearchServiceResultsUpdate>) {
        mutex.withLock {
            val list = currentResults.replayCache.lastOrNull().orEmpty().toMutableList()
            updates.forEach { update ->
                list.applyUpdate(update)
                // The FFI wrappers are Disposable; mapped values were already consumed
                // (destroy is idempotent, so double-destroy of nested values is fine).
                update.destroy()
            }
            currentResults.emit(list)
        }
    }

    private fun MutableList<MessageSearchResult>.applyUpdate(update: SearchServiceResultsUpdate) {
        when (update) {
            is SearchServiceResultsUpdate.Append -> addAll(update.values.mapNotNull(::mapResult))
            is SearchServiceResultsUpdate.PushBack -> mapResult(update.value)?.let(::add)
            is SearchServiceResultsUpdate.PushFront -> mapResult(update.value)?.let { add(0, it) }
            is SearchServiceResultsUpdate.Set -> mapResult(update.value)?.let { this[update.index.toInt()] = it }
            is SearchServiceResultsUpdate.Insert -> mapResult(update.value)?.let { add(update.index.toInt(), it) }
            is SearchServiceResultsUpdate.Remove -> removeAt(update.index.toInt())
            is SearchServiceResultsUpdate.Reset -> {
                clear()
                addAll(update.values.mapNotNull(::mapResult))
            }
            is SearchServiceResultsUpdate.PopBack -> removeLastOrNull()
            is SearchServiceResultsUpdate.PopFront -> removeFirstOrNull()
            is SearchServiceResultsUpdate.Clear -> clear()
            is SearchServiceResultsUpdate.Truncate -> subList(update.length.toInt(), size).clear()
        }
    }

    private fun mapResult(result: SearchServiceResult): MessageSearchResult? = result.use {
        when (it) {
            is SearchServiceResult.Message -> {
                val message = it.result
                MessageSearchResult(
                    roomId = RoomId(it.roomId),
                    eventId = EventId(message.eventId),
                    senderId = UserId(message.sender),
                    senderProfile = message.senderProfile.map(),
                    // The mapper consumes (destroys) the FFI content.
                    content = contentMapper.map(message.content),
                    timestamp = message.timestamp.toLong(),
                )
            }
            else -> null
        }
    }
}
