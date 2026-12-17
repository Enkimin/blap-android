/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.pushproviders.ntfy

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class NtfyReconnectBackoffTest {
    /** random() = 0.5 means no jitter at all. */
    private fun backoffWithoutJitter() = NtfyReconnectBackoff(random = { 0.5 })

    @Test
    fun `delay doubles from 5 seconds up to the 300 seconds cap when the socket never opens`() {
        val backoff = backoffWithoutJitter()
        val delays = List(9) { backoff.nextDelayMs(openDurationMs = null, receivedData = false) }
        assertThat(delays).isEqualTo(listOf(5_000L, 10_000L, 20_000L, 40_000L, 80_000L, 160_000L, 300_000L, 300_000L, 300_000L))
    }

    @Test
    fun `a socket that opens and is dropped right away keeps backing off`() {
        val backoff = backoffWithoutJitter()
        val delays = List(4) { backoff.nextDelayMs(openDurationMs = 200L, receivedData = false) }
        assertThat(delays).containsExactly(5_000L, 10_000L, 20_000L, 40_000L).inOrder()
    }

    @Test
    fun `a connection that stayed open for a minute starts the delay over`() {
        val backoff = backoffWithoutJitter()
        repeat(4) { backoff.nextDelayMs(openDurationMs = null, receivedData = false) }
        assertThat(backoff.nextDelayMs(openDurationMs = 59_999L, receivedData = false)).isEqualTo(80_000L)
        assertThat(backoff.nextDelayMs(openDurationMs = 60_000L, receivedData = false)).isEqualTo(5_000L)
        assertThat(backoff.nextDelayMs(openDurationMs = null, receivedData = false)).isEqualTo(10_000L)
    }

    @Test
    fun `live data on a short connection starts the delay over`() {
        val backoff = backoffWithoutJitter()
        repeat(4) { backoff.nextDelayMs(openDurationMs = null, receivedData = false) }
        assertThat(backoff.nextDelayMs(openDurationMs = 1_000L, receivedData = true)).isEqualTo(5_000L)
    }

    @Test
    fun `jitter stays within 20 percent either way`() {
        val lowest = NtfyReconnectBackoff(random = { 0.0 })
        val highest = NtfyReconnectBackoff(random = { 0.999999 })
        assertThat(lowest.nextDelayMs(openDurationMs = null, receivedData = false)).isEqualTo(4_000L)
        assertThat(highest.nextDelayMs(openDurationMs = null, receivedData = false)).isIn(5_990L..6_000L)
        assertThat(lowest.nextDelayMs(openDurationMs = null, receivedData = false)).isEqualTo(8_000L)
    }

    @Test
    fun `jitter never pushes the delay over the cap`() {
        val backoff = NtfyReconnectBackoff(random = { 0.999999 })
        val delays = List(12) { backoff.nextDelayMs(openDurationMs = null, receivedData = false) }
        assertThat(delays.max()).isEqualTo(300_000L)
    }
}
