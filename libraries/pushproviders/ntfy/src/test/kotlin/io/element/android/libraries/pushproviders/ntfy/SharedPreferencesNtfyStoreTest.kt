/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.pushproviders.ntfy

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import io.element.android.libraries.matrix.test.A_SESSION_ID
import io.element.android.libraries.matrix.test.A_SESSION_ID_2
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SharedPreferencesNtfyStoreTest {
    private val sharedPreferences = InstrumentationRegistry.getInstrumentation().context
        .getSharedPreferences("ntfy-test", Context.MODE_PRIVATE)
        .also { it.edit().clear().commit() }
    private val store = SharedPreferencesNtfyStore(sharedPreferences)

    @Test
    fun `the default server is used until one is chosen`() {
        assertThat(store.getServerUrl()).isEqualTo(NtfyConfig.DEFAULT_SERVER_URL)
    }

    @Test
    fun `a chosen server is kept without its trailing slash`() {
        store.setServerUrl("https://ntfy.example.org/")
        assertThat(store.getServerUrl()).isEqualTo("https://ntfy.example.org")
    }

    @Test
    fun `clearing the chosen server, or setting an empty one, goes back to the default`() {
        store.setServerUrl("https://ntfy.example.org")
        store.setServerUrl(null)
        assertThat(store.getServerUrl()).isEqualTo(NtfyConfig.DEFAULT_SERVER_URL)
        store.setServerUrl("/")
        assertThat(store.getServerUrl()).isEqualTo(NtfyConfig.DEFAULT_SERVER_URL)
    }

    @Test
    fun `the server a session was registered on is kept per session`() {
        assertThat(store.getRegisteredServerUrl("secret1")).isNull()
        store.setRegisteredServerUrl("secret1", "https://one.example.org")
        store.setRegisteredServerUrl("secret2", "https://two.example.org")
        assertThat(store.getRegisteredServerUrl("secret1")).isEqualTo("https://one.example.org")
        assertThat(store.getRegisteredServerUrl("secret2")).isEqualTo("https://two.example.org")
        store.setRegisteredServerUrl("secret1", null)
        assertThat(store.getRegisteredServerUrl("secret1")).isNull()
    }

    @Test
    fun `a topic can be looked up by session and a session by topic`() {
        store.setTopic("secret1", "upaaa")
        store.setTopic("secret2", "upbbb")
        assertThat(store.getTopic("secret1")).isEqualTo("upaaa")
        assertThat(store.getClientSecretForTopic("upbbb")).isEqualTo("secret2")
        assertThat(store.getAllTopics()).containsExactly("upaaa", "upbbb")
    }

    @Test
    fun `replacing a session's topic forgets the old one`() {
        store.setTopic("secret1", "upold")
        store.setTopic("secret1", "upnew")
        assertThat(store.getTopic("secret1")).isEqualTo("upnew")
        assertThat(store.getClientSecretForTopic("upold")).isNull()
        assertThat(store.getClientSecretForTopic("upnew")).isEqualTo("secret1")
        assertThat(store.getAllTopics()).containsExactly("upnew")
    }

    @Test
    fun `removing a session's topic removes both directions`() {
        store.setTopic("secret1", "upaaa")
        store.setTopic("secret1", null)
        assertThat(store.getTopic("secret1")).isNull()
        assertThat(store.getClientSecretForTopic("upaaa")).isNull()
        assertThat(store.getAllTopics()).isEmpty()
    }

    @Test
    fun `the push method chosen is kept per session`() {
        assertThat(store.getDistributorValue(A_SESSION_ID)).isNull()
        store.setDistributorValue(A_SESSION_ID, "blap-ntfy")
        assertThat(store.getDistributorValue(A_SESSION_ID)).isEqualTo("blap-ntfy")
        assertThat(store.getDistributorValue(A_SESSION_ID_2)).isNull()
        store.setDistributorValue(A_SESSION_ID, null)
        assertThat(store.getDistributorValue(A_SESSION_ID)).isNull()
    }

    @Test
    fun `the time of the last message seen starts at zero and is kept`() {
        assertThat(store.getLastSeenMessageTime()).isEqualTo(0)
        store.setLastSeenMessageTime(1_700_000_000)
        assertThat(store.getLastSeenMessageTime()).isEqualTo(1_700_000_000)
    }

    @Test
    fun `a message is new the first time and a replay after that`() {
        assertThat(store.markMessageSeen("a")).isTrue()
        assertThat(store.markMessageSeen("b")).isTrue()
        assertThat(store.markMessageSeen("a")).isFalse()
        assertThat(store.markMessageSeen("b")).isFalse()
    }

    @Test
    fun `only the last fifty message ids are remembered`() {
        for (i in 1..50) assertThat(store.markMessageSeen("id$i")).isTrue()
        assertThat(store.markMessageSeen("id1")).isFalse()
        // One more pushes the oldest out
        assertThat(store.markMessageSeen("id51")).isTrue()
        assertThat(store.markMessageSeen("id2")).isFalse()
        assertThat(store.markMessageSeen("id1")).isTrue()
    }

    @Test
    fun `what is stored survives a new store on the same preferences`() {
        store.setServerUrl("https://ntfy.example.org")
        store.setTopic("secret1", "upaaa")
        store.markMessageSeen("a")
        val reopened = SharedPreferencesNtfyStore(sharedPreferences)
        assertThat(reopened.getServerUrl()).isEqualTo("https://ntfy.example.org")
        assertThat(reopened.getTopic("secret1")).isEqualTo("upaaa")
        assertThat(reopened.markMessageSeen("a")).isFalse()
    }
}
