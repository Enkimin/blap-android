/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.topbars

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.tokens.generated.CompoundIcons
import io.element.android.libraries.designsystem.components.button.BackButton
import io.element.android.libraries.designsystem.preview.ElementPreview
import io.element.android.libraries.designsystem.preview.PreviewsDayNight
import io.element.android.libraries.designsystem.preview.ROOM_NAME
import io.element.android.libraries.designsystem.theme.components.HorizontalDivider
import io.element.android.libraries.designsystem.theme.components.Icon
import io.element.android.libraries.designsystem.theme.components.Text
import io.element.android.libraries.designsystem.theme.components.TopAppBar
import io.element.android.libraries.ui.strings.CommonStrings

// Blap: a thread icon instead of the room avatar, with the room named in an "in …" subtitle, in the skin's own colours.
@Composable
internal fun ThreadTopBar(
    roomName: String?,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TopAppBar(
        modifier = modifier,
        navigationIcon = {
            BackButton(onClick = onBackClick)
        },
        title = {
            val name = roomName ?: stringResource(CommonStrings.common_no_room_name)
            BlapThreadTopBarTitle(
                title = stringResource(CommonStrings.common_thread),
                roomName = name,
                isRoomNamePlaceholder = roomName == null,
                contentDescription = stringResource(CommonStrings.a11y_thread_in_room, name),
            )
        }
    )
}

/** Blap: the title shared by the thread screen and the thread list. */
@Composable
internal fun BlapThreadTopBarTitle(
    title: String,
    roomName: String,
    isRoomNamePlaceholder: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.clearAndSetSemantics {
            heading()
            this.contentDescription = contentDescription
        },
    ) {
        Icon(
            modifier = Modifier
                .size(32.dp)
                .background(ElementTheme.colors.bgSubtleSecondary, RoundedCornerShape(10.dp))
                .padding(6.dp),
            imageVector = CompoundIcons.ThreadsSolid(),
            contentDescription = null,
            tint = ElementTheme.colors.iconAccentPrimary,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
        ) {
            Text(
                text = title,
                style = ElementTheme.typography.fontBodyLgMedium,
                color = ElementTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(CommonStrings.blap_thread_in_room, roomName),
                style = ElementTheme.typography.fontBodySmRegular,
                fontStyle = FontStyle.Italic.takeIf { isRoomNamePlaceholder },
                color = ElementTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@PreviewsDayNight
@Composable
internal fun ThreadTopBarPreview() = ElementPreview {
    Column {
        ThreadTopBar(
            roomName = ROOM_NAME,
            onBackClick = {},
        )
        HorizontalDivider()
        ThreadTopBar(
            roomName = null,
            onBackClick = {},
        )
    }
}
