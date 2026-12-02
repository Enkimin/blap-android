/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.blapupdate

import android.content.Context
import android.net.ConnectivityManager
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import io.element.android.libraries.matrix.test.core.aBuildMeta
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
import org.robolectric.util.ReflectionHelpers
import java.io.IOException

// The network types are deprecated, but they are what Robolectric's fake network is set with
@Suppress("DEPRECATION")
@RunWith(AndroidJUnit4::class)
class DefaultBlapUpdateCheckerTest {
    private val context = InstrumentationRegistry.getInstrumentation().context
    private val requestedUrls = mutableListOf<String>()

    @Test
    fun `a newer release is offered with the APK for this device`() = runTest {
        useNetwork(ConnectivityManager.TYPE_WIFI)
        val result = createChecker(installed = "1.2.0", release = aRelease(tag = "v1.2.1")).check()
        assertThat(result).isEqualTo(
            BlapUpdateInfo(
                version = "1.2.1",
                apkUrl = "https://example.org/blap-arm64-v8a.apk",
                sizeBytes = 100,
                metered = false,
                summary = null,
            )
        )
        assertThat(requestedUrls).containsExactly(BlapUpdateConfig.LATEST_RELEASE_URL)
    }

    @Test
    fun `the update says when the phone is on mobile data`() = runTest {
        useNetwork(ConnectivityManager.TYPE_MOBILE)
        assertThat(createChecker(installed = "1.2.0", release = aRelease(tag = "v1.2.1")).check()?.metered).isTrue()
        useNetwork(ConnectivityManager.TYPE_WIFI)
        assertThat(createChecker(installed = "1.2.0", release = aRelease(tag = "v1.2.1")).check()?.metered).isFalse()
    }

    @Test
    fun `nothing is offered when the installed version is the latest or newer`() = runTest {
        assertThat(createChecker(installed = "1.2.1", release = aRelease(tag = "v1.2.1")).check()).isNull()
        assertThat(createChecker(installed = "1.3.0", release = aRelease(tag = "v1.2.9")).check()).isNull()
        assertThat(createChecker(installed = "2.0.0", release = aRelease(tag = "v1.9.9")).check()).isNull()
    }

    @Test
    fun `versions are compared as numbers, part by part`() = runTest {
        assertThat(createChecker(installed = "1.2.9", release = aRelease(tag = "v1.2.10")).check()?.version).isEqualTo("1.2.10")
        assertThat(createChecker(installed = "1.9.9", release = aRelease(tag = "v1.10.0")).check()?.version).isEqualTo("1.10.0")
        assertThat(createChecker(installed = "1.2", release = aRelease(tag = "v1.2.1")).check()?.version).isEqualTo("1.2.1")
        assertThat(createChecker(installed = "1.2.0", release = aRelease(tag = "v1.2")).check()).isNull()
        assertThat(createChecker(installed = "1.2.1", release = aRelease(tag = "1.2.2")).check()?.version).isEqualTo("1.2.2")
    }

    @Test
    fun `a test build is offered the full release of the same version`() = runTest {
        assertThat(createChecker(installed = "1.2.1-devtest2", release = aRelease(tag = "v1.2.1")).check()?.version).isEqualTo("1.2.1")
    }

    @Test
    fun `a full release is not offered a test build of the same version, nor an older one`() = runTest {
        assertThat(createChecker(installed = "1.2.1", release = aRelease(tag = "v1.2.1-devtest2")).check()).isNull()
        assertThat(createChecker(installed = "1.2.1-devtest2", release = aRelease(tag = "v1.2.1-devtest3")).check()).isNull()
        assertThat(createChecker(installed = "1.2.1-devtest2", release = aRelease(tag = "v1.2.0")).check()).isNull()
    }

    @Test
    fun `anything after a space in the installed version name is ignored`() = runTest {
        assertThat(createChecker(installed = "1.2.1 (debug)", release = aRelease(tag = "v1.2.1")).check()).isNull()
        assertThat(createChecker(installed = "1.2.0 (debug)", release = aRelease(tag = "v1.2.1")).check()?.version).isEqualTo("1.2.1")
    }

    @Test
    fun `a version that is not numbers is never treated as newer`() = runTest {
        assertThat(createChecker(installed = "1.2.0", release = aRelease(tag = "nightly")).check()).isNull()
        assertThat(createChecker(installed = "1.2.0", release = aRelease(tag = "v2.x.0")).check()).isNull()
        assertThat(createChecker(installed = "unknown", release = aRelease(tag = "v1.2.1")).check()).isNull()
    }

    @Test
    fun `the universal APK is used when there is none for this device`() = runTest {
        val release = aRelease(
            tag = "v1.2.1",
            assets = listOf(anAsset("blap-x86_64.apk"), anAsset("blap-universal.apk", size = 0)),
        )
        val result = createChecker(installed = "1.2.0", release = release).check()
        assertThat(result?.apkUrl).isEqualTo("https://example.org/blap-universal.apk")
        // A size of zero is not a size
        assertThat(result?.sizeBytes).isNull()
    }

    @Test
    fun `nothing is offered when the release has no APK this device can use`() = runTest {
        val release = aRelease(tag = "v1.2.1", assets = listOf(anAsset("blap-x86_64.apk"), anAsset("notes.txt")))
        assertThat(createChecker(installed = "1.2.0", release = release).check()).isNull()
        assertThat(createChecker(installed = "1.2.0", release = aRelease(tag = "v1.2.1", assets = emptyList())).check()).isNull()
    }

    @Test
    fun `the first line of the release notes comes along as the summary`() = runTest {
        val release = aRelease(tag = "v1.2.1", body = "# Blap 1.2.1\\n\\nThis update adds themes.\\n\\n## Fixes\\n- one")
        assertThat(createChecker(installed = "1.2.0", release = release).check()?.summary).isEqualTo("This update adds themes.")
    }

    @Test
    fun `nothing is offered when the server answers with an error`() = runTest {
        assertThat(createChecker(installed = "1.2.0", release = aRelease(tag = "v1.2.1"), code = 403).check()).isNull()
        assertThat(createChecker(installed = "1.2.0", release = aRelease(tag = "v1.2.1"), code = 500).check()).isNull()
    }

    @Test
    fun `nothing is offered when the answer cannot be read`() = runTest {
        assertThat(createChecker(installed = "1.2.0", release = "not json").check()).isNull()
        assertThat(createChecker(installed = "1.2.0", release = "{}").check()).isNull()
        assertThat(createChecker(installed = "1.2.0", release = "").check()).isNull()
    }

    @Test
    fun `nothing is offered when the network fails`() = runTest {
        assertThat(createChecker(installed = "1.2.0", release = aRelease(tag = "v1.2.1"), networkFails = true).check()).isNull()
    }

    @Test
    fun `the dev channel reads the release list and offers the newest dev build`() = runTest {
        val list = "[${aRelease(tag = "v1.2.4")},${aRelease(tag = "v1.2.5-dev.2")},${aRelease(tag = "v1.2.5-dev.1")}]"
        val result = createChecker(installed = "1.2.4", release = list, channel = BlapUpdateChannel.Dev).check()
        assertThat(result?.version).isEqualTo("1.2.5-dev.2")
        assertThat(requestedUrls).containsExactly(BlapUpdateConfig.RECENT_RELEASES_URL)
    }

    @Test
    fun `the dev channel does not offer a dev build the full release with the same numbers`() = runTest {
        val list = "[${aRelease(tag = "v1.2.5")},${aRelease(tag = "v1.2.5-dev.2")}]"
        assertThat(createChecker(installed = "1.2.5-dev.2", release = list, channel = BlapUpdateChannel.Dev).check()).isNull()
        assertThat(createChecker(installed = "1.2.4", release = list, channel = BlapUpdateChannel.Dev).check()?.version).isEqualTo("1.2.5")
    }

    @Test
    fun `the dev channel ignores a draft`() = runTest {
        val draft = aRelease(tag = "v1.2.5-dev.1").replace("\"draft\":false", "\"draft\":true")
        val list = "[$draft,${aRelease(tag = "v1.2.4")}]"
        assertThat(createChecker(installed = "1.2.4", release = list, channel = BlapUpdateChannel.Dev).check()).isNull()
    }

    @Test
    fun `the stable channel never offers a pre-release, even one the forge calls latest`() = runTest {
        assertThat(createChecker(installed = "1.2.4", release = aRelease(tag = "v1.2.5-dev.1")).check()).isNull()
    }

    private fun useNetwork(type: Int) {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        shadowOf(connectivityManager).setActiveNetworkInfo(connectivityManager.getNetworkInfo(type))
    }

    private fun anAsset(name: String, size: Long = 100) =
        """{"name":"$name","browser_download_url":"https://example.org/$name","size":$size,"other":true}"""

    private fun aRelease(
        tag: String,
        assets: List<String> = listOf(anAsset("blap-universal.apk", size = 300), anAsset("blap-arm64-v8a.apk")),
        body: String? = null,
    ) = """{"tag_name":"$tag","draft":false,"assets":[${assets.joinToString(",")}]${body?.let { ""","body":"$it"""" }.orEmpty()}}"""

    private fun TestScope.createChecker(
        installed: String,
        release: String,
        code: Int = 200,
        networkFails: Boolean = false,
        channel: BlapUpdateChannel = BlapUpdateChannel.Stable,
    ): DefaultBlapUpdateChecker {
        ReflectionHelpers.setStaticField(Build::class.java, "SUPPORTED_ABIS", arrayOf("arm64-v8a", "armeabi-v7a"))
        val interceptor = Interceptor { chain ->
            requestedUrls += chain.request().url.toString()
            if (networkFails) throw IOException("no network")
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("")
                .body(release.toResponseBody("application/json".toMediaType()))
                .build()
        }
        return DefaultBlapUpdateChecker(
            context = context,
            okHttpClient = OkHttpClient.Builder().addInterceptor(interceptor).build(),
            buildMeta = aBuildMeta(versionName = installed),
            coroutineDispatchers = testCoroutineDispatchers(),
            channelStore = FakeBlapUpdateChannelStore(channel),
        )
    }
}
