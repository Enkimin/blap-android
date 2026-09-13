/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.matrix.test.search

import io.element.android.libraries.matrix.api.search.MessageSearchResult
import io.element.android.libraries.matrix.api.search.MessageSearchService
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeMessageSearchService(
    private val setQueryLambda: suspend (String) -> Unit = {},
    private val paginateLambda: suspend () -> Unit = {},
) : MessageSearchService {
    override val results: MutableSharedFlow<List<MessageSearchResult>> = MutableSharedFlow(replay = 1)

    override val canPaginate: MutableStateFlow<Boolean> = MutableStateFlow(false)

    override suspend fun setQuery(query: String) {
        setQueryLambda(query)
    }

    override suspend fun paginate() {
        paginateLambda()
    }

    suspend fun emitResults(newResults: List<MessageSearchResult>) {
        results.emit(newResults)
    }
}
