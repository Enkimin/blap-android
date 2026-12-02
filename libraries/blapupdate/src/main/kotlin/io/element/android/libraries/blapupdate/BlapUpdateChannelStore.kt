/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.blapupdate

import android.content.Context
import androidx.core.content.edit
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import io.element.android.libraries.di.annotations.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Remembers which update channel the user chose. It is a setting of the app, not of an account. */
interface BlapUpdateChannelStore {
    val channel: StateFlow<BlapUpdateChannel>

    fun set(channel: BlapUpdateChannel)
}

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class DefaultBlapUpdateChannelStore(
    @ApplicationContext context: Context,
) : BlapUpdateChannelStore {
    private val preferences = context.getSharedPreferences("blap_update", Context.MODE_PRIVATE)
    private val current = MutableStateFlow(
        if (preferences.getString(KEY_CHANNEL, null) == VALUE_DEV) BlapUpdateChannel.Dev else BlapUpdateChannel.Stable
    )

    override val channel: StateFlow<BlapUpdateChannel> = current

    override fun set(channel: BlapUpdateChannel) {
        preferences.edit { putString(KEY_CHANNEL, if (channel == BlapUpdateChannel.Dev) VALUE_DEV else VALUE_STABLE) }
        current.value = channel
    }

    private companion object {
        const val KEY_CHANNEL = "channel"
        const val VALUE_DEV = "dev"
        const val VALUE_STABLE = "stable"
    }
}
