/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.home.impl.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.tokens.generated.CompoundIcons
import io.element.android.features.home.impl.spacefilters.SpaceFiltersState
import io.element.android.features.home.impl.spacefilters.blapAvailableFilters
import io.element.android.libraries.matrix.api.core.RoomId
import io.element.android.features.home.impl.spacefilters.blapOnSelect
import io.element.android.features.home.impl.spacefilters.selectedFilter
import io.element.android.libraries.designsystem.components.avatar.Avatar
import io.element.android.libraries.designsystem.components.avatar.AvatarSize
import io.element.android.libraries.designsystem.components.avatar.AvatarType
import io.element.android.libraries.designsystem.theme.components.Text
import io.element.android.libraries.matrix.ui.model.getAvatarData

/**
 * Blap: Discord-style vertical space rail — Home (all chats / DMs) on top, then one avatar per
 * joined space. Selecting drives the existing space filter, so the room list shows that space's
 * channels with the Text/Voice/DM sections.
 */
@Composable
fun BlapSpaceRail(
    spaceFiltersState: SpaceFiltersState,
    modifier: Modifier = Modifier,
    nestedSpaceIds: Set<RoomId> = emptySet(),
) {
    if (spaceFiltersState is SpaceFiltersState.Disabled) return
    // Desktop parity: only root spaces get a rail entry — spaces nested inside another
    // joined space are reachable through their parent, not the rail.
    val filters = spaceFiltersState.blapAvailableFilters.filter { it.spaceRoom.roomId !in nestedSpaceIds }
    val selectedRoomId = spaceFiltersState.selectedFilter()?.spaceRoom?.roomId
    val onSelect = spaceFiltersState.blapOnSelect

    LazyColumn(
        modifier = modifier
            .width(64.dp)
            .fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        item(key = "blap_rail_home") {
            RailItem(
                isSelected = selectedRoomId == null,
                label = "Home",
                onClick = { onSelect(null) },
            ) {
                Icon(
                    imageVector = CompoundIcons.Home(),
                    contentDescription = null,
                    tint = if (selectedRoomId == null) ElementTheme.colors.iconAccentPrimary else ElementTheme.colors.iconSecondary,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        items(filters, key = { it.spaceRoom.roomId.value }) { filter ->
            val isSelected = filter.spaceRoom.roomId == selectedRoomId
            RailItem(
                isSelected = isSelected,
                // Bridge spaces often share one logo (two Discord servers look identical) —
                // the name label is what tells them apart.
                label = filter.spaceRoom.displayName,
                onClick = { onSelect(filter) },
            ) {
                Avatar(
                    avatarData = filter.spaceRoom.getAvatarData(AvatarSize.RoomListItem),
                    avatarType = AvatarType.Space(),
                )
            }
        }
    }
}

@Composable
private fun RailItem(
    isSelected: Boolean,
    label: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    // The whole item (avatar + label) is one click target — a click only on the
    // avatar left the label a dead zone and made the rail feel broken.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RailItemAvatar(isSelected = isSelected, content = content)
        Text(
            text = label,
            style = ElementTheme.typography.fontBodyXsRegular,
            color = if (isSelected) ElementTheme.colors.textPrimary else ElementTheme.colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
        )
    }
}

@Composable
private fun RailItemAvatar(
    isSelected: Boolean,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        // Discord-style selection pill hugging the left edge of the rail.
        val pillHeight by animateDpAsState(if (isSelected) 36.dp else 0.dp, label = "railPillHeight")
        if (pillHeight > 0.dp) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(width = 4.dp, height = pillHeight)
                    .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                    .background(ElementTheme.colors.iconAccentPrimary),
            )
        }
        val cornerPercent by animateIntAsState(if (isSelected) 30 else 50, label = "railCorner")
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(percent = cornerPercent))
                .background(
                    if (isSelected) ElementTheme.colors.bgAccentSelected else ElementTheme.colors.bgSubtleSecondary
                )
                .then(
                    if (isSelected) {
                        Modifier.border(
                            width = 2.dp,
                            color = ElementTheme.colors.iconAccentPrimary,
                            shape = RoundedCornerShape(percent = cornerPercent),
                        )
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}
