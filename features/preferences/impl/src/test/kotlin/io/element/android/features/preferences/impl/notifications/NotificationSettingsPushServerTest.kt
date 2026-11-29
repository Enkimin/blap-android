/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.preferences.impl.notifications

import com.google.common.truth.Truth.assertThat
import io.element.android.libraries.architecture.AsyncAction
import io.element.android.libraries.matrix.api.MatrixClient
import io.element.android.libraries.pushproviders.api.PushProvider
import io.element.android.libraries.pushproviders.api.PushServerConfigurable
import io.element.android.libraries.pushproviders.api.PushServerUnreachable
import io.element.android.libraries.pushproviders.api.normalizePushServerUrl
import io.element.android.libraries.pushproviders.test.FakePushProvider
import org.junit.Test

class NotificationSettingsPushServerTest {
    @Test
    fun `a plain https address is accepted and tidied`() {
        assertThat(normalizePushServerUrl("https://ntfy.example.org")).isEqualTo("https://ntfy.example.org")
        assertThat(normalizePushServerUrl("  https://NTFY.example.org/  ")).isEqualTo("https://ntfy.example.org")
        assertThat(normalizePushServerUrl("https://example.org:8443/ntfy/")).isEqualTo("https://example.org:8443/ntfy")
    }

    @Test
    fun `anything that is not a plain https address is refused`() {
        assertThat(normalizePushServerUrl("")).isNull()
        assertThat(normalizePushServerUrl("ntfy.example.org")).isNull()
        assertThat(normalizePushServerUrl("http://ntfy.example.org")).isNull()
        assertThat(normalizePushServerUrl("https://")).isNull()
        assertThat(normalizePushServerUrl("https://user:pass@ntfy.example.org")).isNull()
        assertThat(normalizePushServerUrl("https://ntfy.example.org/?a=b")).isNull()
        assertThat(normalizePushServerUrl("https://ntfy.example.org/#top")).isNull()
        assertThat(normalizePushServerUrl("https://ntfy example.org")).isNull()
    }
}

/** A push provider with a server the user can choose, recording what it was asked to switch to. */
class FakeConfigurablePushProvider(
    override val defaultServerUrl: String = "https://default.example.org",
    private val setServerUrlResult: (String?) -> Result<Unit> = { Result.success(Unit) },
    delegate: PushProvider = FakePushProvider(),
) : PushProvider by delegate, PushServerConfigurable {
    private var serverUrl: String? = null
    val requestedServerUrls = mutableListOf<String?>()

    override fun getServerUrl(): String = serverUrl ?: defaultServerUrl

    override suspend fun setServerUrl(matrixClient: MatrixClient, serverUrl: String?): Result<Unit> {
        requestedServerUrls += serverUrl
        return setServerUrlResult(serverUrl).onSuccess { this.serverUrl = serverUrl }
    }
}

fun aPushServerFailure(): Result<Unit> = Result.failure(PushServerUnreachable("https://down.example.org"))

fun NotificationSettingsState.pushServerAction(): AsyncAction<Unit>? = pushServer?.changeAction
