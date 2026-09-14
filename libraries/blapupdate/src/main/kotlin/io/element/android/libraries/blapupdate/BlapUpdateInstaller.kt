/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.blapupdate

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import io.element.android.libraries.core.coroutine.CoroutineDispatchers
import io.element.android.libraries.di.annotations.ApplicationContext
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber
import java.io.File

fun interface BlapUpdateInstaller {
    /**
     * Downloads the APK to cache and hands it to the system installer.
     * The user still confirms the install (and, once, allows Blap to install apps).
     *
     * @param onProgress called with the downloaded fraction (0..1), or null while the
     * total size is unknown; the universal APK is ~370 MB so this matters.
     */
    suspend fun downloadAndInstall(info: BlapUpdateInfo, onProgress: (Float?) -> Unit): Result<Unit>
}

@ContributesBinding(AppScope::class)
@Inject
class DefaultBlapUpdateInstaller(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val coroutineDispatchers: CoroutineDispatchers,
) : BlapUpdateInstaller {
    override suspend fun downloadAndInstall(info: BlapUpdateInfo, onProgress: (Float?) -> Unit): Result<Unit> =
        withContext(coroutineDispatchers.io) {
            runCatching {
                val dir = File(context.cacheDir, "blap-update").apply { mkdirs() }
                // Only ever keep the APK being installed right now.
                dir.listFiles()?.forEach { it.delete() }
                val apk = File(dir, "blap-${info.version}.apk")
                val request = Request.Builder().url(info.apkUrl).build()
                onProgress(null)
                okHttpClient.newCall(request).execute().use { response ->
                    check(response.isSuccessful) { "Download failed: HTTP ${response.code}" }
                    val body = checkNotNull(response.body) { "Empty download response" }
                    val total = body.contentLength().takeIf { it > 0 } ?: info.sizeBytes ?: -1L
                    apk.outputStream().use { output ->
                        val buffer = ByteArray(DOWNLOAD_BUFFER_SIZE)
                        var copied = 0L
                        var lastReported = -1
                        val input = body.byteStream()
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            copied += read
                            if (total > 0) {
                                // Report in whole percents only — the UI doesn't need more.
                                val percent = (copied * 100 / total).toInt()
                                if (percent != lastReported) {
                                    lastReported = percent
                                    onProgress(percent / 100f)
                                }
                            }
                        }
                    }
                }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(intent)
            }.onFailure { Timber.w(it, "Update install failed") }
        }

    private companion object {
        const val DOWNLOAD_BUFFER_SIZE = 64 * 1024
    }
}
