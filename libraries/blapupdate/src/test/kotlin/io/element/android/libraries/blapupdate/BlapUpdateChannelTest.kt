/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.blapupdate

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class BlapUpdateChannelTest {
    private val published = listOf("1.2.4", "1.2.5-dev.1", "1.2.5-dev.2")

    @Test
    fun `a release line is ordered from oldest to newest`() {
        val ordered = listOf("1.2.4", "1.2.5-dev.1", "1.2.5-dev.2", "1.2.5-dev.10", "1.2.5", "1.2.6-dev.1", "1.3.0")
        ordered.zipWithNext().forEach { (older, newer) ->
            assertThat(compareBlapVersions(older, newer)).isLessThan(0)
            assertThat(compareBlapVersions(newer, older)).isGreaterThan(0)
        }
    }

    @Test
    fun `equal versions are equal, and a malformed one cannot be compared`() {
        assertThat(compareBlapVersions("1.2.5", "1.2.5")).isEqualTo(0)
        assertThat(compareBlapVersions("1.2", "1.2.0")).isEqualTo(0)
        assertThat(compareBlapVersions("1.2.5-dev.3", "1.2.5-dev.3")).isEqualTo(0)
        assertThat(compareBlapVersions("banana", "1.2.5")).isNull()
        assertThat(compareBlapVersions("1.2.5", "1.x.0")).isNull()
    }

    @Test
    fun `the stable channel offers only full releases`() {
        assertThat(blapVersionToOffer(published, "1.2.3", BlapUpdateChannel.Stable)).isEqualTo("1.2.4")
        assertThat(blapVersionToOffer(published, "1.2.4", BlapUpdateChannel.Stable)).isNull()
    }

    @Test
    fun `the dev channel offers the newest dev build`() {
        assertThat(blapVersionToOffer(published, "1.2.4", BlapUpdateChannel.Dev)).isEqualTo("1.2.5-dev.2")
        assertThat(blapVersionToOffer(published, "1.2.5-dev.1", BlapUpdateChannel.Dev)).isEqualTo("1.2.5-dev.2")
        assertThat(blapVersionToOffer(published, "1.2.5-dev.2", BlapUpdateChannel.Dev)).isNull()
    }

    @Test
    fun `the dev channel offers a full release when that is the newest thing published`() {
        assertThat(blapVersionToOffer(listOf("1.2.4", "1.2.3-dev.1"), "1.2.3", BlapUpdateChannel.Dev)).isEqualTo("1.2.4")
    }

    @Test
    fun `a dev build is not offered the full release with the same numbers`() {
        val afterRelease = listOf("1.2.4", "1.2.5-dev.2", "1.2.5")
        assertThat(blapVersionToOffer(afterRelease, "1.2.5-dev.2", BlapUpdateChannel.Dev)).isNull()
        // someone on a full release, or on an older line, still gets it
        assertThat(blapVersionToOffer(afterRelease, "1.2.4", BlapUpdateChannel.Dev)).isEqualTo("1.2.5")
        assertThat(blapVersionToOffer(afterRelease, "1.2.4-dev.1", BlapUpdateChannel.Dev)).isEqualTo("1.2.5")
    }

    @Test
    fun `a dev build moves on with the next line's first dev build`() {
        assertThat(blapVersionToOffer(listOf("1.2.5", "1.2.6-dev.1"), "1.2.5-dev.2", BlapUpdateChannel.Dev)).isEqualTo("1.2.6-dev.1")
    }

    @Test
    fun `back on the stable channel a dev build is offered the full release`() {
        assertThat(blapVersionToOffer(listOf("1.2.5", "1.2.5-dev.2"), "1.2.5-dev.2", BlapUpdateChannel.Stable)).isEqualTo("1.2.5")
    }

    @Test
    fun `nothing older, equal or malformed is offered`() {
        assertThat(blapVersionToOffer(listOf("1.2.4"), "1.2.6-dev.1", BlapUpdateChannel.Stable)).isNull()
        assertThat(blapVersionToOffer(emptyList(), "1.2.4", BlapUpdateChannel.Dev)).isNull()
        assertThat(blapVersionToOffer(listOf("banana"), "1.2.4", BlapUpdateChannel.Dev)).isNull()
        assertThat(blapVersionToOffer(listOf("1.2.5"), "banana", BlapUpdateChannel.Stable)).isNull()
    }
}
