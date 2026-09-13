/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.matrix.api.core

/**
 * Blap: which bridged network a user/room belongs to, detected from the bridge ghost's
 * mxid localpart conventions (mautrix/mx-puppet/heisenbridge naming). Purely a visual
 * cue — used for avatar badges in the room list and for labelling notifications.
 *
 * Lives in matrix/api (not a feature module) so both the room list and the push
 * pipeline can use it. Color is a raw ARGB value to keep this module Compose-free.
 */
enum class BlapBridgeNetwork(
    val prefixes: List<String>,
    val letter: String,
    val displayName: String,
    val colorArgb: Long,
) {
    Discord(listOf("discord_"), "D", "Discord", 0xFF5865F2),
    Telegram(listOf("telegram_"), "T", "Telegram", 0xFF26A5E4),
    WhatsApp(listOf("whatsapp_"), "W", "WhatsApp", 0xFF25D366),
    Signal(listOf("signal_"), "S", "Signal", 0xFF3A76F0),
    Slack(listOf("slack_"), "S", "Slack", 0xFFECB22E),
    Irc(listOf("irc_"), "I", "IRC", 0xFF9E9E9E),
    Xmpp(listOf("xmpp_"), "X", "XMPP", 0xFFE96D1F),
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
