/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.pushproviders.ntfy

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Inject
import io.element.android.libraries.architecture.bindings

@ContributesTo(AppScope::class)
interface NtfyBootReceiverBindings {
    fun inject(receiver: NtfyBootReceiver)
}

/**
 * Restarts the ntfy subscription after a reboot or an app update, if any session registered
 * with it. Both actions are exempt from background foreground-service-start restrictions.
 * Without MY_PACKAGE_REPLACED every sideloaded update would leave push dead until reboot.
 */
class NtfyBootReceiver : BroadcastReceiver() {
    @Inject lateinit var ntfyStore: NtfyStore

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> Unit
            else -> return
        }
        context.bindings<NtfyBootReceiverBindings>().inject(this)
        if (ntfyStore.getAllTopics().isNotEmpty()) {
            NtfySubscriberService.start(context)
        }
    }
}
