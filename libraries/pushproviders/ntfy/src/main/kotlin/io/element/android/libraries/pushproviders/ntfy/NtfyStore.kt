/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.pushproviders.ntfy

import android.content.SharedPreferences
import androidx.core.content.edit
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ContributesTo
import io.element.android.libraries.matrix.api.core.SessionId

/** Read access to the store for components outside the DI graph (MainActivity's service kick). */
@ContributesTo(AppScope::class)
interface NtfyStoreBindings {
    fun ntfyStore(): NtfyStore
}

interface NtfyStore {
    fun getServerUrl(): String
    fun setServerUrl(url: String?)

    /** The server the pusher of this client secret was last registered on, if recorded. */
    fun getRegisteredServerUrl(clientSecret: String): String?
    fun setRegisteredServerUrl(clientSecret: String, url: String?)
    fun getTopic(clientSecret: String): String?
    fun setTopic(clientSecret: String, topic: String?)
    fun getClientSecretForTopic(topic: String): String?
    fun getAllTopics(): List<String>
    fun getDistributorValue(sessionId: SessionId): String?
    fun setDistributorValue(sessionId: SessionId, value: String?)
    fun getLastSeenMessageTime(): Long
    fun setLastSeenMessageTime(time: Long)

    /**
     * Records a delivered ntfy message id. Returns false if the id was already recorded,
     * i.e. the message is a replay and must not be delivered again.
     */
    fun markMessageSeen(id: String): Boolean
}

@ContributesBinding(AppScope::class)
class SharedPreferencesNtfyStore(
    private val sharedPreferences: SharedPreferences,
) : NtfyStore {
    override fun getServerUrl(): String {
        return sharedPreferences.getString(PREFS_SERVER, null)
            ?.trimEnd('/')
            ?.takeIf { it.isNotEmpty() }
            ?: NtfyConfig.DEFAULT_SERVER_URL
    }

    override fun setServerUrl(url: String?) {
        sharedPreferences.edit { putString(PREFS_SERVER, url?.trimEnd('/')) }
    }

    override fun getRegisteredServerUrl(clientSecret: String): String? {
        return sharedPreferences.getString(PREFS_REGISTERED_SERVER + clientSecret, null)
    }

    override fun setRegisteredServerUrl(clientSecret: String, url: String?) {
        sharedPreferences.edit { putString(PREFS_REGISTERED_SERVER + clientSecret, url) }
    }

    override fun getTopic(clientSecret: String): String? {
        return sharedPreferences.getString(PREFS_TOPIC + clientSecret, null)
    }

    override fun setTopic(clientSecret: String, topic: String?) {
        sharedPreferences.edit {
            // Keep the reverse mapping in sync so incoming messages can be routed to a session.
            getTopic(clientSecret)?.let { remove(PREFS_SECRET + it) }
            if (topic == null) {
                remove(PREFS_TOPIC + clientSecret)
            } else {
                putString(PREFS_TOPIC + clientSecret, topic)
                putString(PREFS_SECRET + topic, clientSecret)
            }
        }
    }

    override fun getClientSecretForTopic(topic: String): String? {
        return sharedPreferences.getString(PREFS_SECRET + topic, null)
    }

    override fun getAllTopics(): List<String> {
        return sharedPreferences.all.keys
            .filter { it.startsWith(PREFS_TOPIC) }
            .mapNotNull { sharedPreferences.getString(it, null) }
            .distinct()
    }

    override fun getDistributorValue(sessionId: SessionId): String? {
        return sharedPreferences.getString(PREFS_DISTRIBUTOR + sessionId, null)
    }

    override fun setDistributorValue(sessionId: SessionId, value: String?) {
        sharedPreferences.edit { putString(PREFS_DISTRIBUTOR + sessionId, value) }
    }

    override fun getLastSeenMessageTime(): Long {
        return sharedPreferences.getLong(PREFS_LAST_SEEN, 0L)
    }

    override fun setLastSeenMessageTime(time: Long) {
        sharedPreferences.edit { putLong(PREFS_LAST_SEEN, time) }
    }

    @Synchronized
    override fun markMessageSeen(id: String): Boolean {
        val ids = sharedPreferences.getString(PREFS_SEEN_IDS, null)
            ?.split(',')
            ?.filter { it.isNotEmpty() }
            .orEmpty()
        if (id in ids) return false
        // Small persisted ring: since= only ever replays messages around the last-seen
        // second, so a short history is plenty.
        val updated = (ids + id).takeLast(SEEN_IDS_MAX)
        sharedPreferences.edit { putString(PREFS_SEEN_IDS, updated.joinToString(",")) }
        return true
    }

    companion object {
        private const val PREFS_SERVER = "NTFY_SERVER"
        private const val PREFS_REGISTERED_SERVER = "NTFY_REGISTERED_SERVER_"
        private const val PREFS_TOPIC = "NTFY_TOPIC_"
        private const val PREFS_SECRET = "NTFY_SECRET_"
        private const val PREFS_DISTRIBUTOR = "NTFY_DISTRIBUTOR_"
        private const val PREFS_LAST_SEEN = "NTFY_LAST_SEEN"
        private const val PREFS_SEEN_IDS = "NTFY_SEEN_IDS"
        private const val SEEN_IDS_MAX = 50
    }
}
