/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.home.impl.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.features.home.impl.roomlist.BlapUpdateBannerState
import io.element.android.libraries.designsystem.theme.components.Text
import io.element.android.libraries.designsystem.theme.components.TextButton

/** "123 MB" for the banner / settings hint; null when the forge didn't report a size. */
fun blapFormatSize(sizeBytes: Long?): String? = sizeBytes?.let { "${(it + 500_000) / 1_000_000} MB" }

/**
 * Blap: in-app update banner at the top of the chat list. Tapping Install downloads the
 * APK and hands off to the system installer — no trip to the git releases page.
 */
@Composable
fun BlapUpdateBanner(
    state: BlapUpdateBannerState,
    onInstallClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ElementTheme.colors.bgSubtleSecondary)
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                val percent = state.progress?.let { " ${(it * 100).toInt()}%" }.orEmpty()
                Text(
                    text = when {
                        state.downloading -> "Downloading Blap ${state.version}…$percent"
                        state.failed -> "Update ${state.version} download failed"
                        else -> "Blap ${state.version} is available"
                    },
                    style = ElementTheme.typography.fontBodyMdMedium,
                    color = ElementTheme.colors.textPrimary,
                )
                if (!state.downloading && !state.failed && state.summary != null) {
                    // what the update is, in the words of the release notes; wraps over as many lines as it needs
                    Text(
                        text = state.summary,
                        style = ElementTheme.typography.fontBodySmRegular,
                        color = ElementTheme.colors.textPrimary,
                    )
                }
                if (!state.downloading) {
                    val size = blapFormatSize(state.sizeBytes)
                    Text(
                        text = when {
                            state.failed -> "Check your connection and try again"
                            // The universal APK is big — say so before someone taps on mobile data.
                            size != null && state.metered -> "$size download · you're on mobile data"
                            size != null -> "$size download · tap install, no browser needed"
                            else -> "Tap install — no browser needed"
                        },
                        style = ElementTheme.typography.fontBodySmRegular,
                        color = ElementTheme.colors.textSecondary,
                    )
                }
            }
            if (state.downloading) {
                if (state.progress == null) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .size(20.dp),
                        strokeWidth = 2.dp,
                    )
                }
            } else {
                TextButton(
                    text = "Later",
                    onClick = onDismissClick,
                )
                TextButton(
                    text = if (state.failed) "Retry" else "Install",
                    onClick = onInstallClick,
                )
            }
        }
        if (state.downloading && state.progress != null) {
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { state.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp),
            )
        }
    }
}
