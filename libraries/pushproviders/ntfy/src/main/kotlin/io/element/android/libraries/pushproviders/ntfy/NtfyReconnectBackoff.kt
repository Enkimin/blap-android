/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.pushproviders.ntfy

import kotlin.random.Random

/**
 * Reconnect delay policy of the ntfy websocket: [initialMs], doubling up to [maxMs], with
 * ±[jitterRatio] of jitter so that many phones do not reconnect to a recovering server in step.
 *
 * The delay starts over only after a connection proved healthy: it stayed open for at least
 * [healthyAfterMs], or it delivered live data (a keepalive or a new message). A socket that
 * merely opened does not count — a server that accepts and then drops would otherwise be
 * reconnected to every [initialMs] forever.
 *
 * Not thread-safe: use it from the connect loop only.
 */
internal class NtfyReconnectBackoff(
    private val initialMs: Long = 5_000L,
    private val maxMs: Long = 300_000L,
    private val healthyAfterMs: Long = 60_000L,
    private val jitterRatio: Double = 0.2,
    /** Returns a value in [0, 1). */
    private val random: () -> Double = Random::nextDouble,
) {
    private var nextBaseMs = initialMs

    /**
     * Call when a connection attempt has ended; returns how long to wait before the next one.
     *
     * @param openDurationMs how long the socket stayed open, null if it never opened.
     * @param receivedData whether live data arrived on it.
     */
    fun nextDelayMs(openDurationMs: Long?, receivedData: Boolean): Long {
        val wasHealthy = openDurationMs != null && (receivedData || openDurationMs >= healthyAfterMs)
        if (wasHealthy) nextBaseMs = initialMs
        val baseMs = nextBaseMs
        nextBaseMs = (baseMs * 2).coerceAtMost(maxMs)
        val jitter = 1.0 + jitterRatio * (random() * 2.0 - 1.0)
        return (baseMs * jitter).toLong().coerceIn(1L, maxMs)
    }
}
