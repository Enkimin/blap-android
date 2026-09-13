/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.matrix.api.timeline.item.event

/**
 * Blap: plain display text for a message-like event, for search result rows.
 * Attachments show their caption (or filename); text-likes show their body.
 * Returns null for non-message events.
 */
fun EventContent.blapPlainBody(): String? = when (this) {
    is MessageContent -> when (val messageType = type) {
        is MessageTypeWithAttachment -> messageType.caption ?: messageType.filename
        is TextMessageType -> messageType.body
        is NoticeMessageType -> messageType.body
        is EmoteMessageType -> messageType.body
        is LocationMessageType -> messageType.body
        is OtherMessageType -> messageType.body
        else -> body
    }
    is StickerContent -> body ?: filename
    else -> null
}
