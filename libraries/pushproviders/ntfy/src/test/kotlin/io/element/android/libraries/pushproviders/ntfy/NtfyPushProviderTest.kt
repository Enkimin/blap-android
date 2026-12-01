/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.pushproviders.ntfy

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.element.android.libraries.matrix.api.MatrixClient
import io.element.android.libraries.matrix.test.AN_EXCEPTION
import io.element.android.libraries.matrix.test.A_SECRET
import io.element.android.libraries.matrix.test.A_SESSION_ID
import io.element.android.libraries.matrix.test.FakeMatrixClient
import io.element.android.libraries.push.test.FakePusherSubscriber
import io.element.android.libraries.pushproviders.api.Config
import io.element.android.libraries.pushproviders.api.PushServerUnreachable
import io.element.android.libraries.pushstore.test.userpushstore.clientsecret.FakePushClientSecret
import io.element.android.tests.testutils.testCoroutineDispatchers
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

private const val DEFAULT = NtfyConfig.DEFAULT_SERVER_URL
private const val OTHER = "https://ntfy.example.org"

@RunWith(AndroidJUnit4::class)
class NtfyPushProviderTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val store = SharedPreferencesNtfyStore(
        context.getSharedPreferences("ntfy-provider-test", Context.MODE_PRIVATE).also { it.edit().clear().commit() }
    )
    private val matrixClient = FakeMatrixClient()

    /** What the homeserver was asked to do, as "register|unregister pushKey gateway". */
    private val pusherCalls = mutableListOf<String>()
    private val healthRequests = mutableListOf<String>()

    @Test
    fun `it is Blap's own provider, with one fixed way to deliver`() = runTest {
        val provider = createProvider()
        assertThat(provider.name).isEqualTo("Blap")
        assertThat(provider.index).isEqualTo(0)
        assertThat(provider.supportMultipleDistributors).isFalse()
        assertThat(provider.canRotateToken()).isFalse()
        assertThat(provider.getDistributors().map { it.value }).containsExactly("blap-ntfy")
        assertThat(provider.defaultServerUrl).isEqualTo(DEFAULT)
        assertThat(provider.getServerUrl()).isEqualTo(DEFAULT)
    }

    @Test
    fun `registering creates a topic on the default server and starts listening`() = runTest {
        val provider = createProvider()
        val result = provider.registerWith(matrixClient, provider.getDistributors().first())
        assertThat(result.isSuccess).isTrue()

        val topic = store.getTopic(A_SECRET)!!
        // "up" then 20 random bytes in hex: within ntfy's 64 character limit
        assertThat(topic).matches("up[0-9a-f]{40}")
        assertThat(pusherCalls).containsExactly("register $DEFAULT/$topic?up=1 $DEFAULT/_matrix/push/v1/notify")
        assertThat(store.getRegisteredServerUrl(A_SECRET)).isEqualTo(DEFAULT)
        assertThat(store.getClientSecretForTopic(topic)).isEqualTo(A_SECRET)
        assertThat(provider.getCurrentDistributorValue(A_SESSION_ID)).isEqualTo("blap-ntfy")
        assertThat(provider.getCurrentDistributor(A_SESSION_ID)).isEqualTo(provider.getDistributors().first())
        assertThat(provider.getPushConfig(A_SESSION_ID))
            .isEqualTo(Config(url = "$DEFAULT/_matrix/push/v1/notify", pushKey = "$DEFAULT/$topic?up=1"))
        assertServiceStarted()
    }

    @Test
    fun `registering again keeps the same topic`() = runTest {
        val provider = createProvider()
        provider.registerWith(matrixClient, provider.getDistributors().first())
        val topic = store.getTopic(A_SECRET)
        provider.registerWith(matrixClient, provider.getDistributors().first())
        assertThat(store.getTopic(A_SECRET)).isEqualTo(topic)
        assertThat(pusherCalls).hasSize(2)
        assertThat(pusherCalls.distinct()).hasSize(1)
    }

    @Test
    fun `nothing is stored and nothing started when the homeserver refuses the registration`() = runTest {
        val provider = createProvider(registerResult = { Result.failure(AN_EXCEPTION) })
        val result = provider.registerWith(matrixClient, provider.getDistributors().first())
        assertThat(result.isFailure).isTrue()
        assertThat(store.getTopic(A_SECRET)).isNull()
        assertThat(store.getAllTopics()).isEmpty()
        assertThat(provider.getCurrentDistributor(A_SESSION_ID)).isNull()
        assertThat(provider.getPushConfig(A_SESSION_ID)).isNull()
        assertThat(shadowOf(context).nextStartedService).isNull()
    }

    @Test
    fun `choosing another server checks it, then moves the session over with a new topic`() = runTest {
        val provider = createProvider()
        provider.registerWith(matrixClient, provider.getDistributors().first())
        val oldTopic = store.getTopic(A_SECRET)!!
        pusherCalls.clear()

        val result = provider.setServerUrl(matrixClient, OTHER)

        assertThat(result.isSuccess).isTrue()
        assertThat(healthRequests).containsExactly("$OTHER/v1/health")
        val newTopic = store.getTopic(A_SECRET)!!
        // A topic is only ever known to one server
        assertThat(newTopic).isNotEqualTo(oldTopic)
        assertThat(pusherCalls).containsExactly(
            "register $OTHER/$newTopic?up=1 $OTHER/_matrix/push/v1/notify",
            "unregister $DEFAULT/$oldTopic?up=1 $DEFAULT/_matrix/push/v1/notify",
        ).inOrder()
        assertThat(provider.getServerUrl()).isEqualTo(OTHER)
        assertThat(store.getRegisteredServerUrl(A_SECRET)).isEqualTo(OTHER)
        assertThat(store.getClientSecretForTopic(oldTopic)).isNull()
        assertThat(provider.getPushConfig(A_SESSION_ID))
            .isEqualTo(Config(url = "$OTHER/_matrix/push/v1/notify", pushKey = "$OTHER/$newTopic?up=1"))
    }

    @Test
    fun `the move still succeeds when the old server's pusher cannot be removed`() = runTest {
        val provider = createProvider(unregisterResult = { Result.failure(AN_EXCEPTION) })
        provider.registerWith(matrixClient, provider.getDistributors().first())
        assertThat(provider.setServerUrl(matrixClient, OTHER).isSuccess).isTrue()
        assertThat(store.getRegisteredServerUrl(A_SECRET)).isEqualTo(OTHER)
    }

    @Test
    fun `a server that does not answer like ntfy is refused and nothing changes`() = runTest {
        for ((code, body) in listOf(200 to "<html>hello</html>", 404 to """{"healthy":true}""", 500 to "")) {
            val provider = createProvider(healthCode = code, healthBody = body)
            provider.registerWith(matrixClient, provider.getDistributors().first())
            val topic = store.getTopic(A_SECRET)
            pusherCalls.clear()

            val result = provider.setServerUrl(matrixClient, OTHER)

            val failure = result.exceptionOrNull()
            assertThat(failure).isInstanceOf(PushServerUnreachable::class.java)
            assertThat((failure as? PushServerUnreachable)?.serverUrl).isEqualTo(OTHER)
            assertThat(pusherCalls).isEmpty()
            assertThat(provider.getServerUrl()).isEqualTo(DEFAULT)
            assertThat(store.getTopic(A_SECRET)).isEqualTo(topic)
        }
    }

    @Test
    fun `a server that cannot be reached is refused`() = runTest {
        val provider = createProvider(networkFails = true)
        val result = provider.setServerUrl(matrixClient, OTHER)
        assertThat(result.exceptionOrNull()).isInstanceOf(PushServerUnreachable::class.java)
        assertThat(provider.getServerUrl()).isEqualTo(DEFAULT)
    }

    @Test
    fun `the previous server stays in use when the homeserver refuses the new one`() = runTest {
        var refuse = false
        val provider = createProvider(registerResult = { if (refuse) Result.failure(AN_EXCEPTION) else Result.success(Unit) })
        provider.registerWith(matrixClient, provider.getDistributors().first())
        val topic = store.getTopic(A_SECRET)
        refuse = true

        val result = provider.setServerUrl(matrixClient, OTHER)

        assertThat(result.isFailure).isTrue()
        assertThat(provider.getServerUrl()).isEqualTo(DEFAULT)
        assertThat(store.getTopic(A_SECRET)).isEqualTo(topic)
        assertThat(store.getRegisteredServerUrl(A_SECRET)).isEqualTo(DEFAULT)
    }

    @Test
    fun `choosing the server already in use does nothing`() = runTest {
        val provider = createProvider()
        assertThat(provider.setServerUrl(matrixClient, null).isSuccess).isTrue()
        assertThat(provider.setServerUrl(matrixClient, DEFAULT).isSuccess).isTrue()
        assertThat(healthRequests).isEmpty()
        assertThat(pusherCalls).isEmpty()
    }

    @Test
    fun `going back to the default server moves the session back`() = runTest {
        val provider = createProvider()
        provider.setServerUrl(matrixClient, OTHER)
        val otherTopic = store.getTopic(A_SECRET)!!
        pusherCalls.clear()

        assertThat(provider.setServerUrl(matrixClient, null).isSuccess).isTrue()

        val topic = store.getTopic(A_SECRET)!!
        assertThat(provider.getServerUrl()).isEqualTo(DEFAULT)
        assertThat(pusherCalls).containsExactly(
            "register $DEFAULT/$topic?up=1 $DEFAULT/_matrix/push/v1/notify",
            "unregister $OTHER/$otherTopic?up=1 $OTHER/_matrix/push/v1/notify",
        ).inOrder()
    }

    @Test
    fun `a session registered before servers could be chosen is treated as on the default server`() = runTest {
        // An older version stored the topic but not which server it was on
        store.setTopic(A_SECRET, "upoldtopic")
        val provider = createProvider()
        assertThat(provider.getPushConfig(A_SESSION_ID))
            .isEqualTo(Config(url = "$DEFAULT/_matrix/push/v1/notify", pushKey = "$DEFAULT/upoldtopic?up=1"))

        provider.setServerUrl(matrixClient, OTHER)

        assertThat(pusherCalls.last()).isEqualTo("unregister $DEFAULT/upoldtopic?up=1 $DEFAULT/_matrix/push/v1/notify")
    }

    @Test
    fun `unregistering removes the pusher from the server the session is on`() = runTest {
        val provider = createProvider()
        provider.setServerUrl(matrixClient, OTHER)
        val topic = store.getTopic(A_SECRET)!!
        pusherCalls.clear()
        shadowOf(context).clearStartedServices()

        assertThat(provider.unregister(matrixClient).isSuccess).isTrue()

        assertThat(pusherCalls).containsExactly("unregister $OTHER/$topic?up=1 $OTHER/_matrix/push/v1/notify")
        assertThat(store.getTopic(A_SECRET)).isNull()
        assertThat(store.getRegisteredServerUrl(A_SECRET)).isNull()
        assertThat(provider.getCurrentDistributorValue(A_SESSION_ID)).isNull()
        assertThat(provider.getPushConfig(A_SESSION_ID)).isNull()
        // The service is told, so it can drop the topic or stop
        assertServiceStarted()
    }

    @Test
    fun `unregistering a session that was never registered is fine`() = runTest {
        val provider = createProvider()
        assertThat(provider.unregister(matrixClient).isSuccess).isTrue()
        assertThat(pusherCalls).isEmpty()
    }

    @Test
    fun `the session stays registered when the homeserver refuses to remove the pusher`() = runTest {
        val provider = createProvider(unregisterResult = { Result.failure(AN_EXCEPTION) })
        provider.registerWith(matrixClient, provider.getDistributors().first())
        val topic = store.getTopic(A_SECRET)
        assertThat(provider.unregister(matrixClient).isFailure).isTrue()
        assertThat(store.getTopic(A_SECRET)).isEqualTo(topic)
    }

    @Test
    fun `a deleted session is forgotten without calling the homeserver`() = runTest {
        val provider = createProvider()
        provider.registerWith(matrixClient, provider.getDistributors().first())
        pusherCalls.clear()
        shadowOf(context).clearStartedServices()

        provider.onSessionDeleted(A_SESSION_ID)

        assertThat(pusherCalls).isEmpty()
        assertThat(store.getAllTopics()).isEmpty()
        assertThat(store.getRegisteredServerUrl(A_SECRET)).isNull()
        assertThat(provider.getCurrentDistributor(A_SESSION_ID)).isNull()
        assertServiceStarted()
    }

    private fun assertServiceStarted() {
        assertThat(shadowOf(context).nextStartedService?.component?.className).isEqualTo(NtfySubscriberService::class.java.name)
    }

    private fun TestScope.createProvider(
        registerResult: () -> Result<Unit> = { Result.success(Unit) },
        unregisterResult: () -> Result<Unit> = { Result.success(Unit) },
        healthCode: Int = 200,
        healthBody: String = """{"healthy":true}""",
        networkFails: Boolean = false,
    ): NtfyPushProvider {
        val interceptor = Interceptor { chain ->
            healthRequests += chain.request().url.toString()
            if (networkFails) throw java.io.IOException("no network")
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(healthCode)
                .message("")
                .body(healthBody.toResponseBody("application/json".toMediaType()))
                .build()
        }
        return NtfyPushProvider(
            context = context,
            ntfyStore = store,
            pushClientSecret = FakePushClientSecret(getSecretForUserResult = { A_SECRET }),
            pusherSubscriber = FakePusherSubscriber(
                registerPusherResult = { _: MatrixClient, pushKey, gateway ->
                    registerResult().also { pusherCalls += "register $pushKey $gateway" }
                },
                unregisterPusherResult = { _: MatrixClient, pushKey, gateway ->
                    unregisterResult().also { pusherCalls += "unregister $pushKey $gateway" }
                },
            ),
            okHttpClient = OkHttpClient.Builder().addInterceptor(interceptor).build(),
            dispatchers = testCoroutineDispatchers(),
        )
    }
}
