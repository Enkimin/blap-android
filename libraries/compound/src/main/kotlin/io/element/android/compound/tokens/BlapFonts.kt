/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.compound.tokens

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import io.element.android.compound.R

/**
 * Blap brand fonts, matching the desktop client (`--yap-font-sans: "Hanken Grotesk"`).
 * Hanken Grotesk ships as a variable font; weight instances are selected via the wght
 * axis on API 26+ and fall back to the default instance below that.
 */
object BlapFonts {
    private fun sansFont(weight: FontWeight, style: FontStyle = FontStyle.Normal) = Font(
        resId = if (style == FontStyle.Italic) R.font.hanken_grotesk_italic else R.font.hanken_grotesk,
        weight = weight,
        style = style,
        variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
    )

    val sans: FontFamily = FontFamily(
        sansFont(FontWeight.W400),
        sansFont(FontWeight.W500),
        sansFont(FontWeight.W600),
        sansFont(FontWeight.W700),
        sansFont(FontWeight.W400, FontStyle.Italic),
        sansFont(FontWeight.W500, FontStyle.Italic),
        sansFont(FontWeight.W600, FontStyle.Italic),
        sansFont(FontWeight.W700, FontStyle.Italic),
    )
}
