/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.blapupdate

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class BlapReleaseSummaryTest {
    @Test
    fun `the first paragraph under the title is the summary`() {
        assertThat(blapReleaseSummary("# Blap 1.2.0\n\nThis update adds themes.\n\n## What's new\n- Themes"))
            .isEqualTo("This update adds themes.")
    }

    @Test
    fun `notes that open with the paragraph need no title`() {
        assertThat(blapReleaseSummary("This update adds themes.\nMore text.")).isEqualTo("This update adds themes.")
    }

    @Test
    fun `a second-level title counts as the title too`() {
        assertThat(blapReleaseSummary("## Blap 1.2.0\nFixes for calls.")).isEqualTo("Fixes for calls.")
    }

    @Test
    fun `code marks and bold marks are removed`() {
        assertThat(blapReleaseSummary("Adds **themes** and the `/spoiler` command.")).isEqualTo("Adds themes and the /spoiler command.")
    }

    @Test
    fun `blank lines and surrounding spaces are skipped`() {
        assertThat(blapReleaseSummary("\n\n   \n  A fix for push.  \n")).isEqualTo("A fix for push.")
        assertThat(blapReleaseSummary("# Title\r\n\r\nA fix for push.\r\n")).isEqualTo("A fix for push.")
    }

    @Test
    fun `there is no summary when a section starts before any paragraph`() {
        assertThat(blapReleaseSummary("# Blap 1.2.0\n## What's new\nA line in a section")).isNull()
        assertThat(blapReleaseSummary("### Fixes\nA line in a section")).isNull()
    }

    @Test
    fun `there is no summary when the notes open with a list`() {
        assertThat(blapReleaseSummary("# Blap 1.2.0\n- one\n- two")).isNull()
        assertThat(blapReleaseSummary("* one\n* two")).isNull()
    }

    @Test
    fun `there is no summary without notes`() {
        assertThat(blapReleaseSummary(null)).isNull()
        assertThat(blapReleaseSummary("")).isNull()
        assertThat(blapReleaseSummary("   \n\n")).isNull()
        assertThat(blapReleaseSummary("# Only a title")).isNull()
    }
}
