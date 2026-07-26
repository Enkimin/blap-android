/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.home.impl.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.tokens.generated.CompoundIcons
import io.element.android.features.home.impl.roomlist.BlapSection
import io.element.android.libraries.designsystem.components.avatar.Avatar
import io.element.android.libraries.designsystem.components.avatar.AvatarData
import io.element.android.libraries.designsystem.components.avatar.AvatarSize
import io.element.android.libraries.designsystem.components.avatar.AvatarType
import io.element.android.libraries.designsystem.theme.components.Icon
import io.element.android.libraries.designsystem.theme.components.Text
import io.element.android.libraries.matrix.api.core.UserId
import io.element.android.libraries.matrix.api.user.MatrixUser
import io.element.android.libraries.ui.strings.CommonStrings
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentMapOf

private const val MAX_VOICE_MEMBERS_SHOWN = 8

@Composable
internal fun BlapSectionHeader(
    section: BlapSection,
    isCollapsed: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = when (section) {
        BlapSection.Text -> stringResource(CommonStrings.blap_section_text)
        BlapSection.Voice -> stringResource(CommonStrings.blap_section_voice)
        BlapSection.Dm -> stringResource(CommonStrings.blap_section_dm)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (isCollapsed) CompoundIcons.ChevronRight() else CompoundIcons.ChevronDown(),
            contentDescription = null,
            tint = ElementTheme.colors.iconSecondary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label.uppercase(),
            style = ElementTheme.typography.fontBodySmMedium,
            color = ElementTheme.colors.textSecondary,
        )
    }
}

/**
 * Discord-style inline list of the users currently in a voice channel's call,
 * rendered under the room row.
 */
@Composable
internal fun BlapVoiceMembersRow(
    participants: ImmutableList<UserId>,
    modifier: Modifier = Modifier,
    users: ImmutableMap<UserId, MatrixUser> = persistentMapOf(),
) {
    Column(modifier = modifier.padding(start = 64.dp, bottom = 8.dp)) {
        participants.take(MAX_VOICE_MEMBERS_SHOWN).forEach { userId ->
            val user = users[userId]
            val name = user?.displayName?.takeIf { it.isNotBlank() }
                ?: userId.value.removePrefix("@").substringBefore(":")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 2.dp),
            ) {
                Avatar(
                    avatarData = AvatarData(
                        id = userId.value,
                        name = name,
                        url = user?.avatarUrl,
                        size = AvatarSize.TimelineThreadLatestEventSender,
                    ),
                    avatarType = AvatarType.User,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = name,
                    style = ElementTheme.typography.fontBodySmRegular,
                    color = ElementTheme.colors.textSecondary,
                )
            }
        }
        val overflow = participants.size - MAX_VOICE_MEMBERS_SHOWN
        if (overflow > 0) {
            Text(
                text = "+$overflow",
                style = ElementTheme.typography.fontBodySmRegular,
                color = ElementTheme.colors.textSecondary,
                modifier = Modifier.padding(start = 16.dp, top = 2.dp),
            )
        }
    }
}
