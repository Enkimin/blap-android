/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.pushproviders.ntfy

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.util.Base64
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Inject
import io.element.android.libraries.architecture.bindings
import io.element.android.libraries.core.log.logger.LoggerTag
import io.element.android.libraries.di.annotations.AppCoroutineScope
import io.element.android.libraries.push.api.push.FetchPushForegroundServiceManager
import io.element.android.libraries.pushproviders.api.PushHandler
import io.element.android.libraries.pushproviders.unifiedpush.UnifiedPushParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import timber.log.Timber
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

private val loggerTag = LoggerTag("NtfySubscriberService", LoggerTag.PushLoggerTag)

@ContributesTo(AppScope::class)
interface NtfySubscriberServiceBindings {
    fun inject(service: NtfySubscriberService)
}

/**
 * Foreground service holding a single websocket subscription to every registered ntfy
 * topic (`wss://<server>/<t1>,<t2>/ws`). Messages relayed by the ntfy Matrix gateway are
 * parsed like UnifiedPush payloads and handed to [PushHandler].
 */
class NtfySubscriberService : Service() {
    @Inject lateinit var ntfyStore: NtfyStore
    @Inject lateinit var pushParser: UnifiedPushParser
    @Inject lateinit var pushHandler: PushHandler
    @Inject lateinit var fetchPushForegroundServiceManager: FetchPushForegroundServiceManager

    @AppCoroutineScope
    @Inject lateinit var appCoroutineScope: CoroutineScope

    private var serviceScope: CoroutineScope? = null
    private var connectionJob: Job? = null
    private var currentWebSocket: WebSocket? = null

    // Fired when the default network (re)appears, so the connect loop skips whatever is
    // left of its backoff delay — a Doze exit or wifi↔cellular switch otherwise leaves
    // push dead for up to the maximum backoff (5 minutes).
    private val reconnectKick = Channel<Unit>(Channel.CONFLATED)
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private val json = Json { ignoreUnknownKeys = true }
    private val okHttpClient by lazy {
        OkHttpClient.Builder()
            .pingInterval(60, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        bindings<NtfySubscriberServiceBindings>().inject(this)
        serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                reconnectKick.trySend(Unit)
                // A socket that survived the network change keeps working; a half-dead one
                // gets torn down here so the loop reconnects immediately (since= resumes).
                currentWebSocket?.close(NORMAL_CLOSURE, "network changed")
            }
        }
        runCatching {
            getSystemService<ConnectivityManager>()?.registerDefaultNetworkCallback(callback)
            networkCallback = callback
        }.onFailure {
            Timber.tag(loggerTag.value).w("Could not register network callback: ${it.message}")
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startAsForeground()
        if (connectionJob?.isActive == true) {
            // Topic set or server may have changed: drop the socket, the loop reconnects.
            // The kick makes that reconnect immediate: this close is ours, not a server problem.
            reconnectKick.trySend(Unit)
            currentWebSocket?.close(NORMAL_CLOSURE, "refresh")
        } else {
            connectionJob = serviceScope?.launch { connectLoop() }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        networkCallback?.let { callback ->
            runCatching { getSystemService<ConnectivityManager>()?.unregisterNetworkCallback(callback) }
        }
        currentWebSocket?.close(NORMAL_CLOSURE, "service destroyed")
        serviceScope?.cancel()
        super.onDestroy()
    }

    private suspend fun connectLoop() {
        val backoff = NtfyReconnectBackoff()
        while (serviceScope?.isActive == true) {
            val topics = ntfyStore.getAllTopics()
            if (topics.isEmpty()) {
                Timber.tag(loggerTag.value).d("No topics registered, stopping")
                stopSelf()
                return
            }
            val url = buildString {
                append(ntfyStore.getServerUrl().replaceFirst("http", "ws"))
                append("/")
                append(topics.joinToString(","))
                append("/ws")
                val lastSeen = ntfyStore.getLastSeenMessageTime()
                if (lastSeen > 0) append("?since=$lastSeen")
            }
            Timber.tag(loggerTag.value).d("Connecting to ntfy (${topics.size} topics)")
            val connection = runWebSocket(url)
            updateNotification("Reconnecting…")
            // The delay only starts over once a connection proved healthy. A server that
            // accepts the socket and drops it right away keeps backing off, instead of
            // being hit every few seconds forever.
            val backoffMs = backoff.nextDelayMs(
                openDurationMs = connection.openDurationMs,
                receivedData = connection.receivedData,
            )
            Timber.tag(loggerTag.value).d("Reconnecting in $backoffMs ms")
            // A network-available kick cuts the wait short so Doze exits reconnect instantly.
            withTimeoutOrNull(backoffMs) { reconnectKick.receive() }
        }
    }

    /** How a connection went: [openDurationMs] is null when the socket never opened. */
    private data class NtfyConnection(val openDurationMs: Long?, val receivedData: Boolean)

    /** Connects and suspends until the socket dies. */
    private suspend fun runWebSocket(url: String): NtfyConnection = suspendCancellableCoroutine { continuation ->
        var openedAtMs: Long? = null
        var receivedData = false
        fun finish() {
            if (!continuation.isActive) return
            val openDurationMs = openedAtMs?.let { SystemClock.elapsedRealtime() - it }
            continuation.resume(NtfyConnection(openDurationMs = openDurationMs, receivedData = receivedData))
        }
        val request = Request.Builder().url(url).build()
        val webSocket = okHttpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                openedAtMs = SystemClock.elapsedRealtime()
                Timber.tag(loggerTag.value).d("Connected")
                updateNotification("Connected to ${ntfyStore.getServerUrl().removePrefix("https://").removePrefix("http://")}")
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                // ntfy greets every new socket with an "open" frame and replays the last message
                // (since= is inclusive), so neither says anything about the connection's health.
                if (onFrame(text)) receivedData = true
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Timber.tag(loggerTag.value).d("Connection failed: ${t.message}")
                finish()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                Timber.tag(loggerTag.value).d("Connection closed: $code $reason")
                finish()
            }
        })
        currentWebSocket = webSocket
        continuation.invokeOnCancellation { webSocket.cancel() }
    }

    /**
     * Handles one frame. Returns true when it shows that the connection is live: a keepalive,
     * or a message that was not a replay.
     */
    private fun onFrame(text: String): Boolean {
        val frame = runCatching { json.decodeFromString<NtfyFrame>(text) }.getOrNull() ?: return false
        if (frame.event == "keepalive") return true
        if (frame.event != "message" || frame.topic == null || frame.message == null) return false
        if (frame.time > 0) ntfyStore.setLastSeenMessageTime(frame.time)
        // ntfy's since= filter is INCLUSIVE with whole-second resolution, so every reconnect
        // replays at least the last delivered message (and we reconnect on every app open and
        // network change). Deduplicate by ntfy message id instead of risking a gap with since+1.
        if (frame.id != null && !ntfyStore.markMessageSeen(frame.id)) {
            Timber.tag(loggerTag.value).d("Skipping replayed message")
            return false
        }
        val clientSecret = frame.topic.split(",").firstNotNullOfOrNull { ntfyStore.getClientSecretForTopic(it) }
        if (clientSecret == null) {
            Timber.tag(loggerTag.value).w("Message for unknown topic")
            return true
        }
        // ntfy delivers UnifiedPush payloads base64-encoded over the JSON/websocket API
        // (they are binary POST bodies to the topic). Without decoding, every push fails
        // to parse and is dropped.
        val payload = if (frame.encoding == "base64") {
            runCatching { Base64.decode(frame.message, Base64.DEFAULT) }.getOrNull() ?: run {
                Timber.tag(loggerTag.value).w("Failed to base64-decode push payload")
                return true
            }
        } else {
            frame.message.toByteArray()
        }
        // Keep the device awake while the push is processed, like the UnifiedPush receiver does.
        // Unlike the UnifiedPush BroadcastReceiver we have NO background-FGS-start exemption
        // here (websocket thread), so on Android 12+ this throws when the app is backgrounded —
        // and a crash here kills push delivery entirely. Our own remoteMessaging FGS already
        // keeps the process alive, so it is safe to continue without the fetch service.
        val fetchServiceStarted = runCatching { fetchPushForegroundServiceManager.start() }
            .onFailure { Timber.tag(loggerTag.value).w("Could not start fetch service: ${it.message}") }
            .isSuccess
        appCoroutineScope.launch {
            val pushData = pushParser.parse(payload, clientSecret)
            if (pushData == null) {
                pushHandler.handleInvalid(providerInfo = NtfyConfig.NAME, data = frame.message)
                if (fetchServiceStarted) fetchPushForegroundServiceManager.stop()
            } else {
                val handled = pushHandler.handle(pushData = pushData, providerInfo = NtfyConfig.NAME)
                if (!handled && fetchServiceStarted) {
                    fetchPushForegroundServiceManager.stop()
                }
            }
        }
        return true
    }

    private fun buildNotification(contentText: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_blap_push)
            .setContentTitle("Blap")
            .setContentText(contentText)
            .setOngoing(true)
            .setShowWhen(false)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()
    }

    /** Surfaces the socket state in the (minimized) FGS notification — the only way to see
     * on-device whether push is actually connected without pulling logs. */
    private fun updateNotification(contentText: String) {
        getSystemService<NotificationManager>()?.notify(NOTIFICATION_ID, buildNotification(contentText))
    }

    private fun startAsForeground() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Background connection",
            NotificationManager.IMPORTANCE_MIN,
        ).apply {
            description = "Keeps the push connection alive"
            setShowBadge(false)
        }
        getSystemService<NotificationManager>()?.createNotificationChannel(channel)
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification("Connecting…"), type)
    }

    companion object {
        private const val CHANNEL_ID = "blap_push_connection"
        private const val NOTIFICATION_ID = 5150
        private const val NORMAL_CLOSURE = 1000

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, NtfySubscriberService::class.java))
        }
    }
}

@Serializable
internal data class NtfyFrame(
    @SerialName("id") val id: String? = null,
    @SerialName("event") val event: String? = null,
    @SerialName("topic") val topic: String? = null,
    @SerialName("message") val message: String? = null,
    @SerialName("encoding") val encoding: String? = null,
    @SerialName("time") val time: Long = 0,
)
