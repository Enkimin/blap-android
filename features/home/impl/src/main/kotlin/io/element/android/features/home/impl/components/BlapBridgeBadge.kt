/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.home.impl.components

import androidx.compose.foundation.background

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.element.android.compound.theme.ElementTheme
import io.element.android.features.home.impl.model.RoomListRoomSummary
import io.element.android.libraries.designsystem.theme.components.Text

/**
 * Blap: which bridged network a DM belongs to, detected from the bridge bot's
 * mxid localpart conventions (mautrix/mx-puppet/heisenbridge naming). Purely a
 * visual cue — Discord/Telegram/etc. DMs are indistinguishable otherwise.
 */
enum class BlapBridgeNetwork(
    val prefixes: List<String>,
    val letter: String,
    val color: Color,
) {
    Discord(listOf("discord_"), "D", Color(0xFF5865F2)),
    Telegram(listOf("telegram_"), "T", Color(0xFF26A5E4)),
    WhatsApp(listOf("whatsapp_"), "W", Color(0xFF25D366)),
    Signal(listOf("signal_"), "S", Color(0xFF3A76F0)),
    Slack(listOf("slack_"), "S", Color(0xFFECB22E)),
    Irc(listOf("irc_"), "I", Color(0xFF9E9E9E)),
    Xmpp(listOf("xmpp_"), "X", Color(0xFFE96D1F)),
    ;

    companion object {
        fun fromUserId(userId: String): BlapBridgeNetwork? {
            // "@_discord_puppet_123:server" / "@discord_123:server" -> "discord_puppet_123"
            val localpart = userId.removePrefix("@").substringBefore(":").trimStart('_')
            return entries.firstOrNull { network ->
                network.prefixes.any { localpart.startsWith(it) }
            }
        }
    }
}

/** Bridge network of a DM row, or null for plain Matrix DMs and group rooms. */
fun RoomListRoomSummary.blapBridgeNetwork(): BlapBridgeNetwork? {
    if (!isDm) return null
    return heroes.firstNotNullOfOrNull { BlapBridgeNetwork.fromUserId(it.id) }
        // Fallback: no heroes loaded — the DM's own avatar id is the room id (useless),
        // but the room name of a bridged ghost user is not, so nothing to detect. Skip.
        ?: BlapBridgeNetwork.fromUserId(avatarData.id)
}

/** Small colored network badge overlaid on a DM avatar's bottom-end corner. */
@Composable
fun BlapBridgeBadge(
    network: BlapBridgeNetwork,
    modifier: Modifier = Modifier,
) {
    // Outer circle in the canvas color fakes a cutout ring against the avatar.
    Box(
        modifier = modifier
            .size(17.dp)
            .background(ElementTheme.colors.bgCanvasDefault, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .background(network.color, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = network.letter,
                color = Color.White,
                style = ElementTheme.typography.fontBodyXsMedium.copy(
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
    }
}
