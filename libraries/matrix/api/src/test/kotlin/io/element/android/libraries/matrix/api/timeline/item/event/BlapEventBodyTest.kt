/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.matrix.api.timeline.item.event

import com.google.common.truth.Truth.assertThat
import io.element.android.libraries.matrix.api.media.ImageInfo
import io.element.android.libraries.matrix.test.media.aMediaSource
import io.element.android.libraries.matrix.test.timeline.aMessageContent
import io.element.android.libraries.matrix.test.timeline.aRedactedContent
import io.element.android.libraries.matrix.test.timeline.aStickerContent
import org.junit.Test

class BlapEventBodyTest {
    private val anImageInfo = ImageInfo(
        height = null,
        width = null,
        mimetype = null,
        size = null,
        thumbnailInfo = null,
        thumbnailSource = null,
        blurhash = null,
    )

    @Test
    fun `text-like messages show their body`() {
        assertThat(aMessageContent(messageType = TextMessageType("hello", null)).blapPlainBody()).isEqualTo("hello")
        assertThat(aMessageContent(messageType = NoticeMessageType("a notice", null)).blapPlainBody()).isEqualTo("a notice")
        assertThat(aMessageContent(messageType = EmoteMessageType("waves", null)).blapPlainBody()).isEqualTo("waves")
        assertThat(aMessageContent(messageType = LocationMessageType("a place", "geo:1,2", null, null)).blapPlainBody()).isEqualTo("a place")
        assertThat(aMessageContent(messageType = OtherMessageType("org.example.custom", "custom")).blapPlainBody()).isEqualTo("custom")
    }

    @Test
    fun `an attachment shows its caption when it has one`() {
        val image = ImageMessageType("cat.png", "look at this cat", null, aMediaSource(), null)
        assertThat(aMessageContent(messageType = image).blapPlainBody()).isEqualTo("look at this cat")
    }

    @Test
    fun `an attachment without a caption shows its file name`() {
        val image = ImageMessageType("cat.png", null, null, aMediaSource(), null)
        val video = VideoMessageType("cat.mp4", null, null, aMediaSource(), null)
        val file = FileMessageType("cat.pdf", null, null, aMediaSource(), null)
        val audio = AudioMessageType("cat.ogg", null, null, aMediaSource(), null)
        assertThat(aMessageContent(messageType = image).blapPlainBody()).isEqualTo("cat.png")
        assertThat(aMessageContent(messageType = video).blapPlainBody()).isEqualTo("cat.mp4")
        assertThat(aMessageContent(messageType = file).blapPlainBody()).isEqualTo("cat.pdf")
        assertThat(aMessageContent(messageType = audio).blapPlainBody()).isEqualTo("cat.ogg")
    }

    @Test
    fun `a message of a kind with no text of its own falls back to the event body`() {
        val gallery = GalleryMessageType("ignored", null, emptyList())
        assertThat(aMessageContent(body = "the event body", messageType = gallery).blapPlainBody()).isEqualTo("the event body")
    }

    @Test
    fun `a sticker shows its body, or its file name when it has none`() {
        assertThat(
            aStickerContent(filename = "wave.png", body = "a waving cat", info = anImageInfo, mediaSource = aMediaSource()).blapPlainBody()
        ).isEqualTo("a waving cat")
        assertThat(
            aStickerContent(filename = "wave.png", body = null, info = anImageInfo, mediaSource = aMediaSource()).blapPlainBody()
        ).isEqualTo("wave.png")
    }

    @Test
    fun `events that are not messages have no text`() {
        assertThat(aRedactedContent().blapPlainBody()).isNull()
        assertThat(UnknownContent.blapPlainBody()).isNull()
    }
}
