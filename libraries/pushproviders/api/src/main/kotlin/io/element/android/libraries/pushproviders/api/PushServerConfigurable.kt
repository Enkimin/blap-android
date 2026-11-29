/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.pushproviders.api

import io.element.android.libraries.matrix.api.MatrixClient
import java.net.URI

/**
 * A [PushProvider] whose server the user can choose, such as Blap's built-in ntfy provider.
 */
interface PushServerConfigurable {
    /** The server used when the user has not chosen one. */
    val defaultServerUrl: String

    /** The server new registrations go to. */
    fun getServerUrl(): String

    /**
     * Switch to [serverUrl], or back to [defaultServerUrl] when it is null, and move the pusher
     * of [matrixClient]'s session over. Nothing changes if the new server cannot be used.
     */
    suspend fun setServerUrl(matrixClient: MatrixClient, serverUrl: String?): Result<Unit>
}

/** The new server did not answer like the kind of push server the provider needs. */
class PushServerUnreachable(val serverUrl: String, cause: Throwable? = null) : Exception("Push server unreachable: $serverUrl", cause)

/**
 * Tidy a push server address typed by the user: `https://host[:port][/path]`, without a trailing
 * slash. Returns null when it is not a plain https address (no query, fragment or credentials).
 */
fun normalizePushServerUrl(input: String): String? {
    val trimmed = input.trim().trimEnd('/')
    val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
    if (!uri.scheme.equals("https", ignoreCase = true)) return null
    if (uri.host.isNullOrEmpty() || uri.userInfo != null || uri.query != null || uri.fragment != null) return null
    val port = if (uri.port == -1) "" else ":${uri.port}"
    return "https://${uri.host.lowercase()}$port${uri.path.orEmpty().trimEnd('/')}"
}
