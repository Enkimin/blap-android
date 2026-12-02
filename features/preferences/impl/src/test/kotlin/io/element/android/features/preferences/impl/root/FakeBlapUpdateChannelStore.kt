/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.preferences.impl.root

import io.element.android.libraries.blapupdate.BlapUpdateChannel
import io.element.android.libraries.blapupdate.BlapUpdateChannelStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FakeBlapUpdateChannelStore(
    initial: BlapUpdateChannel = BlapUpdateChannel.Stable,
) : BlapUpdateChannelStore {
    private val current = MutableStateFlow(initial)
    override val channel: StateFlow<BlapUpdateChannel> = current

    override fun set(channel: BlapUpdateChannel) {
        current.value = channel
    }
}
