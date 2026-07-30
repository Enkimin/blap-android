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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.features.home.impl.roomlist.BlapUpdateBannerState
import io.element.android.libraries.designsystem.theme.components.Text
import io.element.android.libraries.designsystem.theme.components.TextButton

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
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .background(ElementTheme.colors.bgSubtleSecondary)
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = when {
                    state.downloading -> "Downloading Blap ${state.version}…"
                    state.failed -> "Update ${state.version} download failed"
                    else -> "Blap ${state.version} is available"
                },
                style = ElementTheme.typography.fontBodyMdMedium,
                color = ElementTheme.colors.textPrimary,
            )
            if (!state.downloading) {
                Text(
                    text = if (state.failed) "Check your connection and try again" else "Tap install — no browser needed",
                    style = ElementTheme.typography.fontBodySmRegular,
                    color = ElementTheme.colors.textSecondary,
                )
            }
        }
        if (state.downloading) {
            CircularProgressIndicator(
                modifier = Modifier
                    .padding(end = 12.dp)
                    .size(20.dp),
                strokeWidth = 2.dp,
            )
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
}
