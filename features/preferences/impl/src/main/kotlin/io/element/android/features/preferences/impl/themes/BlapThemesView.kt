/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.preferences.impl.themes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.tokens.BlapPalette
import io.element.android.compound.tokens.BlapSkin
import io.element.android.libraries.designsystem.components.preferences.PreferencePage
import io.element.android.libraries.designsystem.preview.ElementPreview
import io.element.android.libraries.designsystem.preview.PreviewsDayNight
import io.element.android.libraries.designsystem.theme.components.Button
import io.element.android.libraries.designsystem.theme.components.Text

/**
 * Blap: pick how the app looks. One card per preset, each with a small drawing of the
 * app in that preset's colours, matching the Themes tab of the desktop client.
 */
@Composable
fun BlapThemesView(
    selected: BlapSkin,
    needsRestart: Boolean,
    onSelect: (BlapSkin) -> Unit,
    onRestart: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PreferencePage(
        modifier = modifier,
        onBackClick = onBack,
        title = "Themes",
    ) {
        Text(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            text = "Pick how Blap looks. A theme changes colours everywhere, straight away, on this device only.",
            style = ElementTheme.typography.fontBodyMdRegular,
            color = ElementTheme.colors.textSecondary,
        )
        if (needsRestart) {
            RestartCard(onRestart = onRestart)
        }
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionHeading("Dark")
            BlapSkin.entries.filterNot { it.light }.forEach { skin ->
                SkinCard(skin = skin, isSelected = skin == selected, onClick = { onSelect(skin) })
            }
            Spacer(Modifier.height(4.dp))
            SectionHeading("Light")
            Text(
                text = "For the insane only. Who really likes light themes anyway?",
                style = ElementTheme.typography.fontBodySmRegular,
                color = ElementTheme.colors.textSecondary,
            )
            BlapSkin.entries.filter { it.light }.forEach { skin ->
                SkinCard(skin = skin, isSelected = skin == selected, onClick = { onSelect(skin) })
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SectionHeading(text: String) {
    Text(
        text = text.uppercase(),
        style = ElementTheme.typography.fontBodySmMedium,
        color = ElementTheme.colors.textSecondary,
    )
}

@Composable
private fun RestartCard(onRestart: () -> Unit) {
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ElementTheme.colors.bgSubtleSecondary)
            .border(1.dp, ElementTheme.colors.borderInteractiveSecondary, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "The colours have changed. This theme also changes the typeface, which Blap can only swap when it starts.",
            style = ElementTheme.typography.fontBodyMdRegular,
            color = ElementTheme.colors.textPrimary,
        )
        Button(text = "Restart Blap now", onClick = onRestart)
    }
}

@Composable
private fun SkinCard(
    skin: BlapSkin,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ElementTheme.colors.bgSubtleSecondary)
            .border(
                width = 2.dp,
                color = if (isSelected) ElementTheme.colors.borderAccentPrimary else ElementTheme.colors.borderInteractiveSecondary,
                shape = shape,
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { selected = isSelected }
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SkinDrawing(palette = skin.palette)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                modifier = Modifier.weight(1f),
                text = skin.title,
                style = ElementTheme.typography.fontBodyLgMedium,
                color = ElementTheme.colors.textPrimary,
            )
            if (isSelected) {
                Text(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ElementTheme.colors.bgAccentRest)
                        .padding(horizontal = 9.dp, vertical = 2.dp),
                    text = "In use",
                    style = ElementTheme.typography.fontBodySmMedium,
                    color = ElementTheme.colors.textOnSolidPrimary,
                )
            }
        }
        Text(
            text = skin.description,
            style = ElementTheme.typography.fontBodySmRegular,
            color = ElementTheme.colors.textSecondary,
        )
    }
}

/** A miniature of the chat list and a conversation, in the preset's own colours. */
@Composable
private fun SkinDrawing(palette: BlapPalette) {
    val faint = palette.textPrimary.copy(alpha = 0.35f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(palette.main),
    ) {
        Column(
            modifier = Modifier
                .width(92.dp)
                .fillMaxHeight()
                .background(palette.roomList)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            repeat(3) { index ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        Modifier
                            .size(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (index == 0) palette.accent else palette.accent2)
                    )
                    Bar(color = if (index == 0) palette.textPrimary else faint, width = if (index == 1) 34 else 46)
                }
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Bar(color = palette.accent, width = 44)
            Bar(color = palette.textPrimary.copy(alpha = 0.8f), width = 120)
            Bar(color = palette.textPrimary.copy(alpha = 0.8f), width = 84)
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.composer)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Bar(color = faint, width = 70)
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                )
            }
        }
    }
}

@Composable
private fun Bar(color: Color, width: Int) {
    Box(
        Modifier
            .width(width.dp)
            .height(5.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(color)
    )
}

@PreviewsDayNight
@Composable
internal fun BlapThemesViewPreview() = ElementPreview {
    BlapThemesView(
        selected = BlapSkin.Blap,
        needsRestart = true,
        onSelect = {},
        onRestart = {},
        onBack = {},
    )
}
