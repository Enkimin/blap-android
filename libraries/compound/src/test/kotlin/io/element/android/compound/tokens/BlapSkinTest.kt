/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.compound.tokens

import com.google.common.truth.Truth.assertThat
import io.element.android.compound.tokens.generated.compoundColorsDark
import org.junit.Test

class BlapSkinTest {
    @Test
    fun `an unknown or missing id falls back to the default skin`() {
        assertThat(BlapSkin.fromId(null)).isEqualTo(BlapSkin.Blap)
        assertThat(BlapSkin.fromId("nope")).isEqualTo(BlapSkin.Blap)
        assertThat(BlapSkin.fromId("cyberpunk")).isEqualTo(BlapSkin.Cyberpunk)
    }

    @Test
    fun `the default skin is the stock dark colour table`() {
        assertThat(BlapSkin.Blap.colors).isSameInstanceAs(compoundColorsDark)
    }

    @Test
    fun `every other skin takes its surfaces, text and accent from its palette`() {
        BlapSkin.entries.filter { it != BlapSkin.Blap }.forEach { skin ->
            val colors = skin.colors
            val palette = skin.palette
            assertThat(colors.bgCanvasDefault).isEqualTo(palette.main)
            assertThat(colors.bgCanvasDefaultLevel1).isEqualTo(palette.composer)
            assertThat(colors.textPrimary).isEqualTo(palette.textPrimary)
            assertThat(colors.bgAccentRest).isEqualTo(palette.accent)
            assertThat(colors.textOnSolidPrimary).isEqualTo(palette.onAccent)
            // reds are Compound's own unless the skin names a danger colour
            assertThat(colors.textCriticalPrimary).isEqualTo(palette.danger ?: compoundColorsDark.textCriticalPrimary)
        }
    }

    @Test
    fun `only Terminal and Cyberpunk are set in monospace`() {
        assertThat(BlapSkin.entries.filter { it.monospace }).containsExactly(BlapSkin.Terminal, BlapSkin.Cyberpunk)
    }
}
