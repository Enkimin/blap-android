/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.attachments.preview

import io.element.android.libraries.mediaupload.api.MediaUploadInfo
import java.io.File

private const val BLAP_SPOILER_FILE_PREFIX = "SPOILER_"

/**
 * Blap: media spoilers use the Discord-style `SPOILER_` filename prefix — the only convention
 * that survives the Rust SDK building the event content (no custom keys can be attached), and
 * that desktop, Android and bridges can all read from the wire filename.
 */
fun MediaUploadInfo.blapMarkAsSpoiler(): MediaUploadInfo {
    if (file.name.startsWith(BLAP_SPOILER_FILE_PREFIX, ignoreCase = true)) return this
    val renamed = File(file.parentFile, BLAP_SPOILER_FILE_PREFIX + file.name)
    if (!file.renameTo(renamed)) return this
    return when (this) {
        is MediaUploadInfo.Image -> copy(file = renamed)
        is MediaUploadInfo.Video -> copy(file = renamed)
        is MediaUploadInfo.Audio -> copy(file = renamed)
        is MediaUploadInfo.VoiceMessage -> copy(file = renamed)
        is MediaUploadInfo.AnyFile -> copy(file = renamed)
    }
}
