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
import dev.zacsweers.metro.binding
import io.element.android.libraries.core.coroutine.CoroutineDispatchers
import io.element.android.libraries.core.extensions.runCatchingExceptions
import io.element.android.libraries.core.log.logger.LoggerTag
import io.element.android.libraries.di.annotations.ApplicationContext
import io.element.android.libraries.matrix.api.MatrixClient
import io.element.android.libraries.matrix.api.core.SessionId
import io.element.android.libraries.pushproviders.api.Config
import io.element.android.libraries.pushproviders.api.Distributor
import io.element.android.libraries.pushproviders.api.PushProvider
import io.element.android.libraries.pushproviders.api.PushServerConfigurable
import io.element.android.libraries.pushproviders.api.PushServerUnreachable
import io.element.android.libraries.pushproviders.api.PusherSubscriber
import io.element.android.libraries.pushstore.api.clientsecret.PushClientSecret
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber
import java.security.SecureRandom

private val loggerTag = LoggerTag("NtfyPushProvider", LoggerTag.PushLoggerTag)

/**
 * Blap's built-in push provider: subscribes to a random per-session topic on an ntfy
 * server over a persistent websocket ([NtfySubscriberService]) and registers the
 * homeserver pusher against the ntfy server's built-in Matrix push gateway.
 * No Google services, no separate distributor app.
 */
@ContributesIntoSet(AppScope::class, binding = binding<PushProvider>())
class NtfyPushProvider(
    @ApplicationContext private val context: Context,
    private val ntfyStore: NtfyStore,
    private val pushClientSecret: PushClientSecret,
    private val pusherSubscriber: PusherSubscriber,
    private val okHttpClient: OkHttpClient,
    private val dispatchers: CoroutineDispatchers,
) : PushProvider, PushServerConfigurable {
    override val index = NtfyConfig.INDEX
    override val name = NtfyConfig.NAME
    override val supportMultipleDistributors = false
    override val defaultServerUrl = NtfyConfig.DEFAULT_SERVER_URL

    private val distributor = Distributor(NtfyConfig.DISTRIBUTOR_VALUE, NtfyConfig.DISTRIBUTOR_LABEL)

    override fun getDistributors(): List<Distributor> = listOf(distributor)

    override fun getServerUrl(): String = ntfyStore.getServerUrl()

    override suspend fun setServerUrl(matrixClient: MatrixClient, serverUrl: String?): Result<Unit> {
        val previous = ntfyStore.getServerUrl()
        val target = serverUrl ?: defaultServerUrl
        if (target == previous) return Result.success(Unit)
        checkIsNtfyServer(target).onFailure { return Result.failure(it) }
        ntfyStore.setServerUrl(serverUrl)
        return registerWith(matrixClient, distributor)
            .onFailure {
                // Keep using the server that works.
                ntfyStore.setServerUrl(previous.takeIf { it != defaultServerUrl })
            }
    }

    /** ntfy answers `{"healthy":true}` on /v1/health; anything else is not a server we can use. */
    private suspend fun checkIsNtfyServer(serverUrl: String): Result<Unit> = withContext(dispatchers.io) {
        runCatchingExceptions {
            val request = Request.Builder().url("$serverUrl/v1/health").build()
            okHttpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                check(response.isSuccessful && body.contains("\"healthy\"")) { "HTTP ${response.code}" }
            }
        }.fold(
            onSuccess = { Result.success(Unit) },
            onFailure = {
                Timber.tag(loggerTag.value).w("$serverUrl is not a usable ntfy server: ${it.message}")
                Result.failure(PushServerUnreachable(serverUrl, it))
            },
        )
    }

    override suspend fun registerWith(matrixClient: MatrixClient, distributor: Distributor): Result<Unit> {
        val clientSecret = pushClientSecret.getSecretForUser(matrixClient.sessionId)
        val serverUrl = ntfyStore.getServerUrl()
        val existingTopic = ntfyStore.getTopic(clientSecret)
        // Registrations made before the server could be chosen all went to the default one.
        val registeredServer = existingTopic?.let { ntfyStore.getRegisteredServerUrl(clientSecret) ?: defaultServerUrl }
        val serverChanged = registeredServer != null && registeredServer != serverUrl
        // A topic is only ever known to one server.
        val topic = existingTopic?.takeIf { !serverChanged } ?: generateTopic()
        val endpoint = endpoint(serverUrl, topic)
        val gateway = gateway(serverUrl)
        Timber.tag(loggerTag.value).d("Registering pusher on $gateway")
        return pusherSubscriber.registerPusher(matrixClient, endpoint, gateway)
            .onSuccess {
                if (serverChanged && existingTopic != null && registeredServer != null) {
                    // Stop the homeserver from sending this session's events to the old server.
                    pusherSubscriber.unregisterPusher(matrixClient, endpoint(registeredServer, existingTopic), gateway(registeredServer))
                        .onFailure { Timber.tag(loggerTag.value).w(it, "Could not remove the pusher on the previous server") }
                }
                ntfyStore.setTopic(clientSecret, topic)
                ntfyStore.setRegisteredServerUrl(clientSecret, serverUrl)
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
        val serverUrl = registeredServerUrl(clientSecret)
        val topic = ntfyStore.getTopic(clientSecret)
            ?: return Result.success(Unit).also {
                Timber.tag(loggerTag.value).d("No topic to unregister")
            }
        return pusherSubscriber.unregisterPusher(matrixClient, endpoint(serverUrl, topic), gateway(serverUrl))
            .onSuccess {
                ntfyStore.setTopic(clientSecret, null)
                ntfyStore.setRegisteredServerUrl(clientSecret, null)
                ntfyStore.setDistributorValue(matrixClient.sessionId, null)
                // The service reloads its topic list, and stops itself if none remain.
                NtfySubscriberService.start(context)
            }
    }

    override suspend fun onSessionDeleted(sessionId: SessionId) {
        val clientSecret = pushClientSecret.getSecretForUser(sessionId)
        ntfyStore.setTopic(clientSecret, null)
        ntfyStore.setRegisteredServerUrl(clientSecret, null)
        ntfyStore.setDistributorValue(sessionId, null)
        NtfySubscriberService.start(context)
    }

    override suspend fun getPushConfig(sessionId: SessionId): Config? {
        val clientSecret = pushClientSecret.getSecretForUser(sessionId)
        val serverUrl = registeredServerUrl(clientSecret)
        val topic = ntfyStore.getTopic(clientSecret) ?: return null
        return Config(url = gateway(serverUrl), pushKey = endpoint(serverUrl, topic))
    }

    override fun canRotateToken(): Boolean = false

    /**
     * Where this session's pusher points: the server it was registered on, not necessarily the
     * chosen one. Registrations made before the server could be chosen went to the default one.
     */
    private fun registeredServerUrl(clientSecret: String) = ntfyStore.getRegisteredServerUrl(clientSecret) ?: defaultServerUrl

    private fun endpoint(serverUrl: String, topic: String) = "$serverUrl/$topic?up=1"

    private fun gateway(serverUrl: String) = "$serverUrl/_matrix/push/v1/notify"

    private fun generateTopic(): String {
        val bytes = ByteArray(20).also { SecureRandom().nextBytes(it) }
        return NtfyConfig.TOPIC_PREFIX + bytes.joinToString("") { "%02x".format(it) }
    }
}
