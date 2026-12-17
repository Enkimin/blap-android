/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.home.impl.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.tokens.generated.CompoundIcons
import io.element.android.features.home.impl.roomlist.BlapSection
import io.element.android.features.home.impl.roomlist.BlapSectionEntry
import io.element.android.libraries.designsystem.components.avatar.Avatar
import io.element.android.libraries.designsystem.components.avatar.AvatarData
import io.element.android.libraries.designsystem.components.avatar.AvatarSize
import io.element.android.libraries.designsystem.components.avatar.AvatarType
import io.element.android.libraries.designsystem.theme.components.DropdownMenu
import io.element.android.libraries.designsystem.theme.components.DropdownMenuItem
import io.element.android.libraries.designsystem.theme.components.Icon
import io.element.android.libraries.designsystem.theme.components.Text
import io.element.android.libraries.matrix.api.core.UserId
import io.element.android.libraries.matrix.api.user.MatrixUser
import io.element.android.libraries.ui.strings.CommonStrings
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentMapOf

private const val MAX_VOICE_MEMBERS_SHOWN = 8

/** Section options offered from the header's overflow / long-press menu. */
internal data class BlapSectionMenuActions(
    val canMoveUp: Boolean,
    val canMoveDown: Boolean,
    val onMoveUp: () -> Unit,
    val onMoveDown: () -> Unit,
    /** null when the section lists no rooms */
    val onMarkAllAsRead: (() -> Unit)? = null,
    /** Enters drag-to-arrange mode; null while already arranging. */
    val onArrange: (() -> Unit)? = null,
    /** user groups only */
    val onRename: (() -> Unit)? = null,
    val onDelete: (() -> Unit)? = null,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun BlapSectionHeader(
    entry: BlapSectionEntry,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    // DM section only: "default" vs "starred view" toggle (null = no toggle shown).
    starredOnly: Boolean = false,
    onToggleStarred: (() -> Unit)? = null,
    menuActions: BlapSectionMenuActions? = null,
) {
    val label = entry.title ?: when (entry.section) {
        BlapSection.Text -> stringResource(CommonStrings.blap_section_text)
        BlapSection.Voice -> stringResource(CommonStrings.blap_section_voice)
        BlapSection.Dm, null -> stringResource(CommonStrings.blap_section_dm)
    }
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onToggle,
                onLongClick = if (menuActions != null) {
                    { menuOpen = true }
                } else {
                    null
                },
            )
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (entry.isCollapsed) CompoundIcons.ChevronRight() else CompoundIcons.ChevronDown(),
            contentDescription = null,
            tint = ElementTheme.colors.iconSecondary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label.uppercase(),
            style = ElementTheme.typography.fontBodySmMedium,
            color = ElementTheme.colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (menuActions != null) {
            Box {
                Icon(
                    imageVector = CompoundIcons.OverflowVertical(),
                    contentDescription = stringResource(CommonStrings.blap_section_menu),
                    tint = ElementTheme.colors.iconSecondary,
                    modifier = Modifier
                        .size(32.dp)
                        // Don't let the tap fall through to the collapse toggle.
                        .clickable { menuOpen = true }
                        .padding(8.dp),
                )
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    if (menuActions.onMarkAllAsRead != null) {
                        DropdownMenuItem(
                            text = { Text(text = stringResource(CommonStrings.blap_mark_section_as_read)) },
                            onClick = {
                                menuOpen = false
                                menuActions.onMarkAllAsRead.invoke()
                            },
                            leadingIcon = { Icon(imageVector = CompoundIcons.MarkAsRead(), contentDescription = null) },
                        )
                    }
                    if (menuActions.onArrange != null) {
                        DropdownMenuItem(
                            text = { Text(text = stringResource(CommonStrings.blap_arrange_channels)) },
                            onClick = {
                                menuOpen = false
                                menuActions.onArrange.invoke()
                            },
                            leadingIcon = { Icon(imageVector = CompoundIcons.DragList(), contentDescription = null) },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(text = stringResource(CommonStrings.blap_move_section_up)) },
                        enabled = menuActions.canMoveUp,
                        onClick = {
                            menuOpen = false
                            menuActions.onMoveUp()
                        },
                        leadingIcon = { Icon(imageVector = CompoundIcons.ArrowUp(), contentDescription = null) },
                    )
                    DropdownMenuItem(
                        text = { Text(text = stringResource(CommonStrings.blap_move_section_down)) },
                        enabled = menuActions.canMoveDown,
                        onClick = {
                            menuOpen = false
                            menuActions.onMoveDown()
                        },
                        leadingIcon = { Icon(imageVector = CompoundIcons.ArrowDown(), contentDescription = null) },
                    )
                    if (menuActions.onRename != null) {
                        DropdownMenuItem(
                            text = { Text(text = stringResource(CommonStrings.blap_rename_group)) },
                            onClick = {
                                menuOpen = false
                                menuActions.onRename.invoke()
                            },
                            leadingIcon = { Icon(imageVector = CompoundIcons.Edit(), contentDescription = null) },
                        )
                    }
                    if (menuActions.onDelete != null) {
                        DropdownMenuItem(
                            text = { Text(text = stringResource(CommonStrings.blap_delete_group)) },
                            onClick = {
                                menuOpen = false
                                menuActions.onDelete.invoke()
                            },
                            leadingIcon = { Icon(imageVector = CompoundIcons.Delete(), contentDescription = null) },
                        )
                    }
                }
            }
        }
        if (onToggleStarred != null) {
            Icon(
                imageVector = if (starredOnly) CompoundIcons.FavouriteSolid() else CompoundIcons.Favourite(),
                contentDescription = stringResource(CommonStrings.blap_dm_starred_toggle),
                tint = if (starredOnly) ElementTheme.colors.iconAccentTertiary else ElementTheme.colors.iconSecondary,
                modifier = Modifier
                    .size(24.dp)
                    // Don't let the star tap fall through to the collapse toggle.
                    .clickable(onClick = onToggleStarred)
                    .padding(4.dp),
            )
        }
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
