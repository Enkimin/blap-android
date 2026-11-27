/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.preferences.impl.themes

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.bumble.appyx.core.modality.BuildContext
import com.bumble.appyx.core.node.Node
import com.bumble.appyx.core.plugin.Plugin
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedInject
import io.element.android.annotations.ContributesNode
import io.element.android.compound.tokens.BlapSkins
import io.element.android.libraries.architecture.callback
import io.element.android.libraries.di.SessionScope
import kotlin.system.exitProcess

/**
 * Blap: the Themes screen. There is no presenter: the only state is the chosen skin,
 * which lives in [BlapSkins] because it must be readable before DI exists.
 */
@ContributesNode(SessionScope::class)
@AssistedInject
class BlapThemesNode(
    @Assisted buildContext: BuildContext,
    @Assisted plugins: List<Plugin>,
) : Node(buildContext, plugins = plugins) {
    interface Callback : Plugin {
        fun onDone()
    }

    private val callback: Callback = callback()

    @Composable
    override fun View(modifier: Modifier) {
        val context = LocalContext.current.applicationContext
        val skin by BlapSkins.current.collectAsState()
        BlapThemesView(
            selected = skin,
            needsRestart = BlapSkins.needsRestart(skin),
            onSelect = { BlapSkins.select(context, it) },
            onRestart = { restart(context) },
            onBack = callback::onDone,
            modifier = modifier,
        )
    }

    /** Relaunch Blap in a fresh process, so text styles are rebuilt with the skin's typeface. */
    private fun restart(context: Context) {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        context.startActivity(Intent.makeRestartActivityTask(launch.component))
        exitProcess(0)
    }
}
