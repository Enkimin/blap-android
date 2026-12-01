/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.blapsearch

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** The same cases as the desktop client's Links tab. */
class BlapHasLinkTest {
    @Test
    fun `http, https and www addresses are links`() {
        assertThat(blapHasLink("see https://example.org/cat")).isTrue()
        assertThat(blapHasLink("http://example.org")).isTrue()
        assertThat(blapHasLink("try www.example.org today")).isTrue()
        assertThat(blapHasLink("HTTPS://EXAMPLE.ORG")).isTrue()
        assertThat(blapHasLink("first line\nhttps://example.org")).isTrue()
        assertThat(blapHasLink("(https://example.org)")).isTrue()
    }

    @Test
    fun `file names, bare domains and plain words are not links`() {
        assertThat(blapHasLink("cat.pdf")).isFalse()
        assertThat(blapHasLink("notes.txt")).isFalse()
        assertThat(blapHasLink("IMG_1234.jpg")).isFalse()
        assertThat(blapHasLink("hello.world")).isFalse()
        assertThat(blapHasLink("example.com")).isFalse()
        assertThat(blapHasLink("plain words")).isFalse()
        assertThat(blapHasLink("http is a protocol")).isFalse()
        assertThat(blapHasLink("xhttps://example.org")).isFalse()
        assertThat(blapHasLink("")).isFalse()
    }
}
