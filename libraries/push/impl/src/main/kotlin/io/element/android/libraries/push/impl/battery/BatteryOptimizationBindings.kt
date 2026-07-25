/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.push.impl.battery

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import io.element.android.libraries.push.impl.push.MutableBatteryOptimizationStore

/**
 * Blap: lets MainActivity reach the battery-optimization banner state. Upstream only shows
 * the banner reactively after a push failed to resolve — but with the ntfy websocket, Doze
 * kills delivery before any push arrives, so the prompt must be proactive.
 */
@ContributesTo(AppScope::class)
interface BatteryOptimizationBindings {
    fun batteryOptimization(): BatteryOptimization
    fun mutableBatteryOptimizationStore(): MutableBatteryOptimizationStore
}
