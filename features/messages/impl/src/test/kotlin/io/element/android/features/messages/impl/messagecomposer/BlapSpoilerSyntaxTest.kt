/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.messagecomposer

import com.google.common.truth.Truth.assertThat
import io.element.android.libraries.textcomposer.model.Message
import org.junit.Test

class BlapSpoilerSyntaxTest {
    @Test
    fun `plain text spoiler creates a formatted body`() {
        val message = Message(html = null, markdown = "the killer is ||the butler|| obviously", intentionalMentions = emptyList())
        val result = message.blapApplySpoilerSyntax()
        assertThat(result.html).isEqualTo("the killer is <span data-mx-spoiler>the butler</span> obviously")
        assertThat(result.markdown).isEqualTo(message.markdown)
    }

    @Test
    fun `html body spoiler is rewritten in place`() {
        val message = Message(
            html = "<strong>hey</strong> ||secret|| end",
            markdown = "**hey** ||secret|| end",
            intentionalMentions = emptyList(),
        )
        val result = message.blapApplySpoilerSyntax()
        assertThat(result.html).contains("<span data-mx-spoiler")
        assertThat(result.html).contains(">secret</span>")
        assertThat(result.html).contains("<strong>hey</strong>")
    }

    @Test
    fun `spoiler syntax inside code is left alone`() {
        val message = Message(
            html = "<code>a ||b|| c</code>",
            markdown = "`a ||b|| c`",
            intentionalMentions = emptyList(),
        )
        val result = message.blapApplySpoilerSyntax()
        assertThat(result.html).doesNotContain("data-mx-spoiler")
    }

    @Test
    fun `message without spoilers is untouched`() {
        val message = Message(html = "hi", markdown = "hi", intentionalMentions = emptyList())
        assertThat(message.blapApplySpoilerSyntax()).isSameInstanceAs(message)
    }

    @Test
    fun `plain text spoiler escapes html`() {
        val message = Message(html = null, markdown = "||a <b> & c||", intentionalMentions = emptyList())
        val result = message.blapApplySpoilerSyntax()
        assertThat(result.html).isEqualTo("<span data-mx-spoiler>a &lt;b&gt; &amp; c</span>")
    }
}
