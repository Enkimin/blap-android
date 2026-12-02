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
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import io.element.android.libraries.core.coroutine.CoroutineDispatchers
import io.element.android.libraries.core.meta.BuildMeta
import io.element.android.libraries.di.annotations.ApplicationContext
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber

data class BlapUpdateInfo(
    val version: String,
    val apkUrl: String,
    /** APK size as reported by the forge, if known (for "123 MB" hints). */
    val sizeBytes: Long? = null,
    /** True when the active network was metered (mobile data) at check time. */
    val metered: Boolean = false,
    /** One line saying what the update is, from the release notes; null when they do not open with one. */
    val summary: String? = null,
)

/**
 * The first plain paragraph of a release's Markdown notes, before any section heading
 * other than the title. Same rule as the desktop client, so one line written at the top
 * of a release ("This update adds themes.") shows up in both apps.
 */
fun blapReleaseSummary(notes: String?): String? {
    var titles = 0
    for (raw in notes.orEmpty().lineSequence()) {
        val line = raw.trim()
        if (line.isEmpty()) continue
        if (line.startsWith("#")) {
            val level = line.takeWhile { it == '#' }.length
            if (level > 2 || ++titles > 1) return null
            continue
        }
        if (line.startsWith("- ") || line.startsWith("* ")) return null
        return line.replace("`", "").replace("**", "")
    }
    return null
}

fun interface BlapUpdateChecker {
    /** Returns the newer release to offer, or null when up to date (or on any error). */
    suspend fun check(): BlapUpdateInfo?
}

@ContributesBinding(AppScope::class)
class DefaultBlapUpdateChecker(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val buildMeta: BuildMeta,
    private val coroutineDispatchers: CoroutineDispatchers,
    private val channelStore: BlapUpdateChannelStore,
) : BlapUpdateChecker {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun check(): BlapUpdateInfo? = withContext(coroutineDispatchers.io) {
        val channel = channelStore.channel.value
        val releases = fetchReleases(channel) ?: return@withContext null
        val localVersion = buildMeta.versionName.substringBefore(" ")
        val remoteVersion = blapVersionToOffer(releases.map { it.tagName.removePrefix("v") }, localVersion, channel)
            ?: return@withContext null
        val release = releases.first { it.tagName.removePrefix("v") == remoteVersion }
        // Prefer the APK matching the device's primary ABI, fall back to universal.
        val abi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
        val asset = release.assets.firstOrNull { abi.isNotEmpty() && it.name.contains(abi) }
            ?: release.assets.firstOrNull { it.name.contains("universal") }
            ?: return@withContext null
        BlapUpdateInfo(
            version = remoteVersion,
            apkUrl = asset.downloadUrl,
            sizeBytes = asset.size?.takeIf { it > 0 },
            metered = isOnMeteredNetwork(),
            summary = blapReleaseSummary(release.body),
        )
    }

    private fun isOnMeteredNetwork(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        return runCatching { cm.isActiveNetworkMetered }.getOrDefault(false)
    }

    /**
     * The releases [channel] chooses from, or null when the forge can't be reached. Stable
     * asks for the one "latest" release; dev reads the list of recent ones, drafts left out.
     */
    private fun fetchReleases(channel: BlapUpdateChannel): List<GiteaRelease>? {
        return runCatching {
            val dev = channel == BlapUpdateChannel.Dev
            val url = if (dev) BlapUpdateConfig.RECENT_RELEASES_URL else BlapUpdateConfig.LATEST_RELEASE_URL
            okHttpClient.newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string().orEmpty()
                if (dev) {
                    json.decodeFromString<List<GiteaRelease>>(body).filterNot { it.draft }
                } else {
                    listOf(json.decodeFromString<GiteaRelease>(body))
                }
            }
        }
            .onFailure { Timber.w("Update check failed: ${it.message}") }
            .getOrNull()
    }
}

@Serializable
internal data class GiteaRelease(
    @SerialName("tag_name") val tagName: String,
    @SerialName("assets") val assets: List<GiteaAsset> = emptyList(),
    @SerialName("body") val body: String? = null,
    @SerialName("draft") val draft: Boolean = false,
)

@Serializable
internal data class GiteaAsset(
    @SerialName("name") val name: String,
    @SerialName("browser_download_url") val downloadUrl: String,
    @SerialName("size") val size: Long? = null,
)
