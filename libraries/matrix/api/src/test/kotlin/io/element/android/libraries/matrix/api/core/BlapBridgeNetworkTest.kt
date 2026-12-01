/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.matrix.api.core

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class BlapBridgeNetworkTest {
    @Test
    fun `a bridge ghost is matched to its network by the start of its user id`() {
        assertThat(BlapBridgeNetwork.fromUserId("@discord_1234:example.org")).isEqualTo(BlapBridgeNetwork.Discord)
        assertThat(BlapBridgeNetwork.fromUserId("@telegram_1234:example.org")).isEqualTo(BlapBridgeNetwork.Telegram)
        assertThat(BlapBridgeNetwork.fromUserId("@whatsapp_4915112345:example.org")).isEqualTo(BlapBridgeNetwork.WhatsApp)
        assertThat(BlapBridgeNetwork.fromUserId("@signal_abcdef:example.org")).isEqualTo(BlapBridgeNetwork.Signal)
        assertThat(BlapBridgeNetwork.fromUserId("@slack_T1-U2:example.org")).isEqualTo(BlapBridgeNetwork.Slack)
        assertThat(BlapBridgeNetwork.fromUserId("@irc_nick:example.org")).isEqualTo(BlapBridgeNetwork.Irc)
        assertThat(BlapBridgeNetwork.fromUserId("@xmpp_someone:example.org")).isEqualTo(BlapBridgeNetwork.Xmpp)
    }

    @Test
    fun `leading underscores used by some bridges are ignored`() {
        assertThat(BlapBridgeNetwork.fromUserId("@_discord_1234:example.org")).isEqualTo(BlapBridgeNetwork.Discord)
        assertThat(BlapBridgeNetwork.fromUserId("@__telegram_1234:example.org")).isEqualTo(BlapBridgeNetwork.Telegram)
    }

    @Test
    fun `an ordinary user is on no bridged network`() {
        assertThat(BlapBridgeNetwork.fromUserId("@alice:example.org")).isNull()
        assertThat(BlapBridgeNetwork.fromUserId("@discord:example.org")).isNull()
        assertThat(BlapBridgeNetwork.fromUserId("@mydiscord_1234:example.org")).isNull()
        assertThat(BlapBridgeNetwork.fromUserId("")).isNull()
    }

    @Test
    fun `the server name does not decide the network`() {
        assertThat(BlapBridgeNetwork.fromUserId("@alice:discord_bridge.example.org")).isNull()
        assertThat(BlapBridgeNetwork.fromUserId("@alice:telegram_.org")).isNull()
    }

    @Test
    fun `matching is case sensitive, as user ids are lower case`() {
        assertThat(BlapBridgeNetwork.fromUserId("@Discord_1234:example.org")).isNull()
    }
}
