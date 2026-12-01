/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.featureflag.impl

import com.google.common.truth.Truth.assertThat
import io.element.android.libraries.featureflag.api.FeatureFlags
import io.element.android.libraries.matrix.test.core.aBuildMeta
import org.junit.Test

/** The feature flags Blap sets differently from Element. */
class BlapFeatureFlagDefaultsTest {
    private val buildMeta = aBuildMeta()

    @Test
    fun `threads are on by default and can be switched off in Labs`() {
        assertThat(FeatureFlags.Threads.defaultValue(buildMeta)).isTrue()
        assertThat(FeatureFlags.Threads.isInLabs).isTrue()
    }

    @Test
    fun `the new event renderer is on by default and can be switched off in Labs`() {
        assertThat(FeatureFlags.NewTimelineEventRenderer.defaultValue(buildMeta)).isTrue()
        assertThat(FeatureFlags.NewTimelineEventRenderer.isInLabs).isTrue()
    }

    @Test
    fun `Element's own search screen is off and not offered in developer options`() {
        assertThat(FeatureFlags.BlapUpstreamGlobalSearch.defaultValue(buildMeta)).isFalse()
        assertThat(FeatureFlags.BlapUpstreamGlobalSearch.isFinished).isTrue()
        assertThat(FeatureFlags.BlapUpstreamGlobalSearch.isInLabs).isFalse()
    }

    @Test
    fun `native calls are off and not offered in developer options`() {
        assertThat(FeatureFlags.NativeCall.defaultValue(buildMeta)).isFalse()
        assertThat(FeatureFlags.NativeCall.isFinished).isTrue()
        assertThat(FeatureFlags.NativeCall.isInLabs).isFalse()
    }
}
