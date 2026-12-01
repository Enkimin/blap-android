/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.attachments.preview

import com.google.common.truth.Truth.assertThat
import io.element.android.libraries.matrix.api.media.AudioInfo
import io.element.android.libraries.matrix.api.media.FileInfo
import io.element.android.libraries.matrix.api.media.ImageInfo
import io.element.android.libraries.mediaupload.api.MediaUploadInfo
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class BlapSpoilerMediaTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val anImageInfo = ImageInfo(null, null, null, null, null, null, null)

    @Test
    fun `marking a file as a spoiler renames it on disk with the SPOILER_ prefix`() {
        val file = temporaryFolder.newFile("cat.png").apply { writeText("content") }
        val thumbnail = temporaryFolder.newFile("thumbnail.jpg")
        val info = MediaUploadInfo.Image(file, anImageInfo, thumbnail)

        val result = info.blapMarkAsSpoiler() as MediaUploadInfo.Image

        assertThat(result.file.name).isEqualTo("SPOILER_cat.png")
        assertThat(result.file.parentFile).isEqualTo(file.parentFile)
        assertThat(result.file.readText()).isEqualTo("content")
        assertThat(file.exists()).isFalse()
        // Everything else about the upload is untouched
        assertThat(result.imageInfo).isSameInstanceAs(anImageInfo)
        assertThat(result.thumbnailFile).isEqualTo(thumbnail)
        assertThat(thumbnail.exists()).isTrue()
    }

    @Test
    fun `every kind of upload keeps its kind`() {
        val audioInfo = AudioInfo(null, null, null)
        val fileInfo = FileInfo(null, null, null, null)
        val uploads = listOf(
            MediaUploadInfo.Audio(temporaryFolder.newFile("a.ogg"), audioInfo),
            MediaUploadInfo.VoiceMessage(temporaryFolder.newFile("v.ogg"), audioInfo, listOf(0.5f)),
            MediaUploadInfo.AnyFile(temporaryFolder.newFile("f.pdf"), fileInfo),
        )
        val results = uploads.map { it.blapMarkAsSpoiler() }
        assertThat(results.map { it::class }).isEqualTo(uploads.map { it::class })
        assertThat(results.map { it.file.name }).containsExactly("SPOILER_a.ogg", "SPOILER_v.ogg", "SPOILER_f.pdf").inOrder()
        assertThat((results[1] as MediaUploadInfo.VoiceMessage).waveform).containsExactly(0.5f)
    }

    @Test
    fun `a file that already has the prefix is left alone, whatever its case`() {
        for (name in listOf("SPOILER_cat.png", "spoiler_dog.png")) {
            val file = temporaryFolder.newFile(name)
            val info = MediaUploadInfo.Image(file, anImageInfo, null)
            assertThat(info.blapMarkAsSpoiler()).isSameInstanceAs(info)
            assertThat(file.exists()).isTrue()
        }
    }

    @Test
    fun `the upload is unchanged when the file cannot be renamed`() {
        val missing = File(temporaryFolder.root, "missing.png")
        val info = MediaUploadInfo.Image(missing, anImageInfo, null)
        assertThat(info.blapMarkAsSpoiler()).isSameInstanceAs(info)
    }
}
