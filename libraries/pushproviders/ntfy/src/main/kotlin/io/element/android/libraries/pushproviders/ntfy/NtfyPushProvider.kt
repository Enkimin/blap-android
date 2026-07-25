/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.pushproviders.ntfy

import android.content.Context
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import io.element.android.libraries.core.log.logger.LoggerTag
import io.element.android.libraries.di.annotations.ApplicationContext
import io.element.android.libraries.matrix.api.MatrixClient
import io.element.android.libraries.matrix.api.core.SessionId
import io.element.android.libraries.pushproviders.api.Config
import io.element.android.libraries.pushproviders.api.Distributor
import io.element.android.libraries.pushproviders.api.PushProvider
import io.element.android.libraries.pushproviders.api.PusherSubscriber
import io.element.android.libraries.pushstore.api.clientsecret.PushClientSecret
import timber.log.Timber
import java.security.SecureRandom

private val loggerTag = LoggerTag("NtfyPushProvider", LoggerTag.PushLoggerTag)

/**
 * Blap's built-in push provider: subscribes to a random per-session topic on an ntfy
 * server over a persistent websocket ([NtfySubscriberService]) and registers the
 * homeserver pusher against the ntfy server's built-in Matrix push gateway.
 * No Google services, no separate distributor app.
 */
@ContributesIntoSet(AppScope::class)
class NtfyPushProvider(
    @ApplicationContext private val context: Context,
    private val ntfyStore: NtfyStore,
    private val pushClientSecret: PushClientSecret,
    private val pusherSubscriber: PusherSubscriber,
) : PushProvider {
    override val index = NtfyConfig.INDEX
    override val name = NtfyConfig.NAME
    override val supportMultipleDistributors = false

    private val distributor = Distributor(NtfyConfig.DISTRIBUTOR_VALUE, NtfyConfig.DISTRIBUTOR_LABEL)

    override fun getDistributors(): List<Distributor> = listOf(distributor)

    override suspend fun registerWith(matrixClient: MatrixClient, distributor: Distributor): Result<Unit> {
        val clientSecret = pushClientSecret.getSecretForUser(matrixClient.sessionId)
        val serverUrl = ntfyStore.getServerUrl()
        val topic = ntfyStore.getTopic(clientSecret) ?: generateTopic()
        val endpoint = endpoint(serverUrl, topic)
        val gateway = gateway(serverUrl)
        Timber.tag(loggerTag.value).d("Registering pusher on $gateway")
        return pusherSubscriber.registerPusher(matrixClient, endpoint, gateway)
            .onSuccess {
                ntfyStore.setTopic(clientSecret, topic)
                ntfyStore.setDistributorValue(matrixClient.sessionId, distributor.value)
                NtfySubscriberService.start(context)
            }
            .onFailure {
                Timber.tag(loggerTag.value).e(it, "Failed to register ntfy pusher")
            }
    }

    override suspend fun getCurrentDistributorValue(sessionId: SessionId): String? {
        return ntfyStore.getDistributorValue(sessionId)
    }

    override suspend fun getCurrentDistributor(sessionId: SessionId): Distributor? {
        return distributor.takeIf { ntfyStore.getDistributorValue(sessionId) == it.value }
    }

    override suspend fun unregister(matrixClient: MatrixClient): Result<Unit> {
        val clientSecret = pushClientSecret.getSecretForUser(matrixClient.sessionId)
        val serverUrl = ntfyStore.getServerUrl()
        val topic = ntfyStore.getTopic(clientSecret)
            ?: return Result.success(Unit).also {
                Timber.tag(loggerTag.value).d("No topic to unregister")
            }
        return pusherSubscriber.unregisterPusher(matrixClient, endpoint(serverUrl, topic), gateway(serverUrl))
            .onSuccess {
                ntfyStore.setTopic(clientSecret, null)
                ntfyStore.setDistributorValue(matrixClient.sessionId, null)
                // The service reloads its topic list, and stops itself if none remain.
                NtfySubscriberService.start(context)
            }
    }

    override suspend fun onSessionDeleted(sessionId: SessionId) {
        val clientSecret = pushClientSecret.getSecretForUser(sessionId)
        ntfyStore.setTopic(clientSecret, null)
        ntfyStore.setDistributorValue(sessionId, null)
        NtfySubscriberService.start(context)
    }

    override suspend fun getPushConfig(sessionId: SessionId): Config? {
        val clientSecret = pushClientSecret.getSecretForUser(sessionId)
        val serverUrl = ntfyStore.getServerUrl()
        val topic = ntfyStore.getTopic(clientSecret) ?: return null
        return Config(url = gateway(serverUrl), pushKey = endpoint(serverUrl, topic))
    }

    override fun canRotateToken(): Boolean = false

    private fun endpoint(serverUrl: String, topic: String) = "$serverUrl/$topic?up=1"

    private fun gateway(serverUrl: String) = "$serverUrl/_matrix/push/v1/notify"

    private fun generateTopic(): String {
        val bytes = ByteArray(20).also { SecureRandom().nextBytes(it) }
        return NtfyConfig.TOPIC_PREFIX + bytes.joinToString("") { "%02x".format(it) }
    }
}
