/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.timeline.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.tokens.generated.CompoundIcons
import io.element.android.libraries.designsystem.components.avatar.Avatar
import io.element.android.libraries.designsystem.components.avatar.AvatarData
import io.element.android.libraries.designsystem.components.avatar.AvatarSize
import io.element.android.libraries.designsystem.components.avatar.AvatarType
import io.element.android.libraries.designsystem.modifiers.niceClickable
import io.element.android.libraries.designsystem.preview.ElementPreview
import io.element.android.libraries.designsystem.preview.PreviewsDayNight
import io.element.android.libraries.designsystem.preview.USER_NAME_ALICE
import io.element.android.libraries.designsystem.theme.components.HorizontalDivider
import io.element.android.libraries.designsystem.theme.components.Icon
import io.element.android.libraries.designsystem.theme.components.Text
import io.element.android.libraries.ui.strings.CommonPlurals

/** Same radius as the reaction chips, so the pill reads as part of the same family. */
private val BlapThreadPillShape = RoundedCornerShape(12.dp)

/**
 * Blap: the compact "N replies" pill shown under a thread root in the timeline and in the thread list.
 * It is drawn with the skin's own surface and accent tokens, like the reaction chips, instead of the message bubble colours.
 * [onClick] is null when the pill sits inside a row that is already clickable.
 */
@Composable
internal fun BlapThreadSummaryPill(
    numberOfReplies: Long,
    latestSenderAvatar: AvatarData?,
    latestSenderName: String?,
    latestEventText: String?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(BlapThreadPillShape)
            .background(ElementTheme.colors.bgSubtleSecondary)
            .then(if (onClick != null) Modifier.niceClickable(onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            modifier = Modifier.size(16.dp),
            imageVector = CompoundIcons.ThreadsSolid(),
            contentDescription = null,
            tint = ElementTheme.colors.iconAccentPrimary,
        )
        Text(
            text = pluralStringResource(CommonPlurals.common_replies, numberOfReplies.toInt(), numberOfReplies),
            style = ElementTheme.typography.fontBodySmMedium,
            color = ElementTheme.colors.textActionAccent,
            maxLines = 1,
        )
        if (latestSenderAvatar != null) {
            Avatar(
                avatarData = latestSenderAvatar,
                avatarType = AvatarType.User,
                contentDescription = null,
            )
        }
        if (latestSenderName != null) {
            Text(
                modifier = Modifier.weight(1f, fill = false),
                text = latestSenderName,
                style = ElementTheme.typography.fontBodySmMedium,
                color = ElementTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (latestEventText != null) {
            Text(
                modifier = Modifier.weight(2f, fill = false),
                text = latestEventText,
                style = ElementTheme.typography.fontBodySmRegular,
                color = ElementTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Blap: sets the first message of a thread apart from its replies in the thread timeline.
 * [numberOfReplies] is null when the count is not known, in which case only the line is drawn.
 */
@Composable
internal fun BlapThreadRootSeparator(
    numberOfReplies: Long?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (numberOfReplies != null && numberOfReplies > 0) {
            Icon(
                modifier = Modifier.size(16.dp),
                imageVector = CompoundIcons.ThreadsSolid(),
                contentDescription = null,
                tint = ElementTheme.colors.iconAccentPrimary,
            )
            Text(
                text = pluralStringResource(CommonPlurals.common_replies, numberOfReplies.toInt(), numberOfReplies),
                style = ElementTheme.typography.fontBodySmMedium,
                color = ElementTheme.colors.textActionAccent,
                maxLines = 1,
            )
        }
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}

@PreviewsDayNight
@Composable
internal fun BlapThreadSummaryPillPreview() = ElementPreview {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val avatar = AvatarData(
            id = "@alice:server",
            name = USER_NAME_ALICE,
            url = null,
            size = AvatarSize.TimelineThreadLatestEventSender,
        )
        BlapThreadSummaryPill(
            numberOfReplies = 12,
            latestSenderAvatar = avatar,
            latestSenderName = USER_NAME_ALICE,
            latestEventText = "Some event with a very long text that should get clipped",
            onClick = {},
        )
        BlapThreadSummaryPill(
            numberOfReplies = 1,
            latestSenderAvatar = avatar,
            latestSenderName = USER_NAME_ALICE,
            latestEventText = "Short",
            onClick = {},
        )
        BlapThreadSummaryPill(
            numberOfReplies = 3,
            latestSenderAvatar = null,
            latestSenderName = null,
            latestEventText = null,
            onClick = null,
        )
    }
}

@PreviewsDayNight
@Composable
internal fun BlapThreadRootSeparatorPreview() = ElementPreview {
    Column {
        BlapThreadRootSeparator(numberOfReplies = 12)
        BlapThreadRootSeparator(numberOfReplies = null)
    }
}
