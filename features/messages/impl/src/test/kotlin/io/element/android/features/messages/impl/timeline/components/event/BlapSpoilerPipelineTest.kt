/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

@file:OptIn(ExperimentalTestApi::class)

package io.element.android.features.messages.impl.timeline.components.event

import android.text.Spanned
import android.text.style.URLSpan
import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runAndroidComposeUiTest
import androidx.core.text.getSpans
import com.google.common.truth.Truth.assertThat
import io.element.android.libraries.matrix.api.timeline.item.event.FormattedBody
import io.element.android.libraries.matrix.api.timeline.item.event.MessageFormat
import io.element.android.libraries.matrix.test.permalink.FakePermalinkParser
import io.element.android.libraries.matrix.ui.messages.toHtmlDocument
import io.element.android.tests.testutils.robolectric.RobolectricTest
import io.element.android.wysiwyg.compose.RichTextEditorDefaults
import io.element.android.wysiwyg.compose.StyledHtmlConverter
import io.element.android.wysiwyg.display.MentionDisplayHandler
import io.element.android.wysiwyg.display.TextDisplay
import org.junit.Test

/**
 * Blap: end-to-end proof that a `data-mx-spoiler` span survives sanitization, the factory's
 * pseudo-link rewrite, and the real wysiwyg HTML→spans conversion as a tappable URLSpan.
 */
class BlapSpoilerPipelineTest : RobolectricTest() {
    @Test
    fun `spoiler html converts to a tappable blapspoiler link span`() = runAndroidComposeUiTest<ComponentActivity> {
        var spanned: Spanned? = null
        setContent {
            val context = LocalContext.current
            val converter = StyledHtmlConverter(
                context = context,
                mentionDisplayHandler = object : MentionDisplayHandler {
                    override fun resolveAtRoomMentionDisplay(): TextDisplay = TextDisplay.Plain
                    override fun resolveMentionDisplay(text: String, url: String): TextDisplay = TextDisplay.Plain
                },
                isEditor = false,
                isMention = { _, _ -> false },
            ).apply {
                configureWith(RichTextEditorDefaults.style())
            }

            val formatted = FormattedBody(
                format = MessageFormat.HTML,
                body = """killer: <span data-mx-spoiler>butler</span> plus <span data-mx-color="#ff0000">red</span>""",
            )
            val document = formatted.toHtmlDocument(permalinkParser = FakePermalinkParser())!!
            // Same transformation as TimelineItemContentMessageFactory.parseHtml
            document.select("span[data-mx-spoiler]").forEachIndexed { index, element ->
                element.removeAttr("data-mx-spoiler")
                element.tagName("a")
                element.attr("href", "$BLAP_SPOILER_URL_PREFIX$index")
            }
            document.select("span").forEach { it.unwrap() }

            spanned = converter.fromDocumentToSpans(document) as Spanned
        }
        waitForIdle()

        val result = requireNotNull(spanned)
        assertThat(result.toString()).contains("butler")
        assertThat(result.toString()).contains("red")
        val spoilerSpans = result.getSpans<URLSpan>(0, result.length)
            .filter { it.url.orEmpty().startsWith(BLAP_SPOILER_URL_PREFIX) }
        assertThat(spoilerSpans).hasSize(1)
        val start = result.getSpanStart(spoilerSpans.single())
        val end = result.getSpanEnd(spoilerSpans.single())
        assertThat(result.substring(start, end)).isEqualTo("butler")
    }
}
