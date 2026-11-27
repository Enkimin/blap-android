/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.compound.tokens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import io.element.android.compound.tokens.generated.SemanticColors
import io.element.android.compound.tokens.generated.compoundColorsDark
import io.element.android.compound.tokens.generated.compoundColorsLight

/**
 * The handful of colours a Blap skin is made of. Same values as the desktop client's
 * `--yap-*` tokens in `res/css/yap/_skins.pcss`.
 */
data class BlapPalette(
    /** Chat and screen background. */
    val main: Color,
    /** Sidebars and recessed areas. */
    val roomList: Color,
    /** Raised surfaces: the composer, cards. */
    val composer: Color,
    val textPrimary: Color,
    val accent: Color,
    /** Text and icons drawn on top of the accent colour. */
    val onAccent: Color,
    /** Second accent, used by the preset card's drawing. */
    val accent2: Color,
    /** Warnings and mentions, when the skin's accent would clash with Compound's red. */
    val danger: Color? = null,
)

/**
 * Compound's grey, alpha-grey and accent ramps derived from a palette, with the same
 * mixing percentages the desktop client uses, so a skin looks the same on both.
 */
private class BlapRamps(private val p: BlapPalette) {
    private val grayMix = mapOf(
        100 to 0.02f, 200 to 0.04f, 300 to 0.06f, 400 to 0.10f, 500 to 0.15f, 600 to 0.20f, 700 to 0.27f,
        800 to 0.41f, 900 to 0.54f, 1000 to 0.61f, 1100 to 0.68f, 1200 to 0.79f, 1300 to 0.89f, 1400 to 1f,
    )
    private val accentTowardsSurface = mapOf(
        100 to 0.05f, 200 to 0.09f, 300 to 0.15f, 400 to 0.22f, 500 to 0.32f, 600 to 0.45f, 700 to 0.62f,
        800 to 0.82f, 900 to 1f,
    )
    private val accentTowardsText = mapOf(1000 to 0.86f, 1100 to 0.70f, 1200 to 0.52f, 1300 to 0.34f, 1400 to 0.18f)

    fun gray(step: Int): Color = lerp(p.main, p.textPrimary, grayMix.getValue(step))

    fun alphaGray(step: Int): Color = p.textPrimary.copy(alpha = if (step == 1400) 0.95f else grayMix.getValue(step))

    fun accent(step: Int): Color = accentTowardsSurface[step]?.let { lerp(p.main, p.accent, it) }
        ?: lerp(p.textPrimary, p.accent, accentTowardsText.getValue(step))
}

/** The colour table for a skin's palette, built on Blap's dark table or on Compound's light one. */
internal fun blapSkinColors(p: BlapPalette, light: Boolean): SemanticColors =
    if (light) blapLightSkinColors(p) else blapDarkSkinColors(p)

/**
 * Blap's dark colour table with every grey, accent and surface taken from [p].
 * The list of fields mirrors `SemanticColorsDark.kt`: each one that reads a grey,
 * alpha-grey, green (Blap's accent ramp) or theme-background token there is set here.
 * Reds, blues and the decorative colours are left as they are.
 */
private fun blapDarkSkinColors(p: BlapPalette): SemanticColors {
    val r = BlapRamps(p)
    val colors = compoundColorsDark.copy(
        bgAccentHovered = r.accent(1000),
        bgAccentPressed = r.accent(1100),
        bgAccentRest = r.accent(900),
        bgAccentSubtle = r.accent(200),
        bgActionPrimaryDisabled = r.gray(700),
        bgActionPrimaryHovered = r.gray(1200),
        bgActionPrimaryPressed = r.gray(1100),
        bgActionPrimaryRest = r.gray(1400),
        bgActionSecondaryHovered = r.alphaGray(200),
        bgActionSecondaryPressed = r.alphaGray(300),
        bgActionSecondaryRest = p.main,
        bgActionTertiaryHovered = r.gray(300),
        bgActionTertiaryRest = p.main,
        bgActionTertiarySelected = r.gray(400),
        bgBadgeAccent = r.accent(400),
        bgBadgeDefault = p.main,
        bgBadgePrimary = r.gray(1400),
        bgBadgeSecondary = r.gray(400),
        bgSubtleTertiary = r.gray(100),
        bgSuccessHovered = r.accent(1000),
        bgSuccessPressed = r.accent(1100),
        bgSuccessRest = r.accent(900),
        bgSuccessSubtle = r.accent(200),
        borderAccentPrimary = r.accent(900),
        borderAccentSubtle = r.accent(700),
        borderDisabled = r.gray(500),
        borderInteractiveHovered = r.gray(1100),
        borderInteractivePrimary = r.gray(800),
        borderInteractiveSecondary = r.gray(600),
        borderSuccessPrimary = r.accent(900),
        borderSuccessSubtle = r.accent(500),
        gradientActionStop1 = r.accent(1100),
        gradientActionStop2 = r.accent(900),
        gradientActionStop3 = r.accent(700),
        gradientActionStop4 = r.accent(500),
        gradientCriticalStop2 = p.main,
        gradientInfoStop2 = p.main,
        iconAccentPrimary = r.accent(900),
        iconAccentTertiary = r.accent(800),
        iconDisabled = r.gray(700),
        iconOnSolidPrimary = p.main,
        iconPrimary = r.gray(1400),
        iconPrimaryAlpha = r.alphaGray(1400),
        iconQuaternary = r.gray(700),
        iconQuaternaryAlpha = r.alphaGray(700),
        iconSecondary = r.gray(900),
        iconSecondaryAlpha = r.alphaGray(900),
        iconSuccessPrimary = r.accent(900),
        iconTertiary = r.gray(800),
        iconTertiaryAlpha = r.alphaGray(800),
        separatorPrimary = r.gray(400),
        separatorSecondary = r.gray(300),
        textActionAccent = r.accent(900),
        textActionPrimary = r.gray(1400),
        textActionSuccess = r.accent(900),
        textBadgeAccent = r.accent(1100),
        textDisabled = r.gray(800),
        textOnSolidPrimary = p.main,
        textPrimary = r.gray(1400),
        textSecondary = r.gray(900),
        textSuccessPrimary = r.accent(900),
    ).copy(
        // Blap's own surface overrides in SemanticColorsDark.kt
        bgCanvasDefault = p.main,
        bgCanvasDefaultLevel1 = p.composer,
        bgCanvasDisabled = p.roomList,
        bgSubtlePrimary = r.gray(400),
        bgSubtleSecondary = if (p.roomList == p.main) r.gray(200) else p.roomList,
        bgSubtleSecondaryLevel0 = if (p.roomList == p.main) r.gray(200) else p.roomList,
        textOnSolidPrimary = p.onAccent,
        iconOnSolidPrimary = p.onAccent,
    )
    val danger = p.danger ?: return colors
    return colors.copy(
        textCriticalPrimary = danger,
        iconCriticalPrimary = danger,
        borderCriticalPrimary = danger,
    )
}

/**
 * Compound's light colour table with every grey, accent and surface taken from [p].
 * The list of fields mirrors `SemanticColorsLight.kt`, the same way the dark one mirrors
 * `SemanticColorsDark.kt`. Reds, blues and the decorative colours stay Compound's light ones.
 */
private fun blapLightSkinColors(p: BlapPalette): SemanticColors {
    val r = BlapRamps(p)
    val colors = compoundColorsLight.copy(
        bgAccentHovered = r.accent(1000),
        bgAccentPressed = r.accent(1100),
        bgAccentRest = r.accent(900),
        bgAccentSubtle = r.accent(200),
        bgActionPrimaryDisabled = r.gray(700),
        bgActionPrimaryHovered = r.gray(1200),
        bgActionPrimaryPressed = r.gray(1100),
        bgActionPrimaryRest = r.gray(1400),
        bgActionSecondaryHovered = r.alphaGray(200),
        bgActionSecondaryPressed = r.alphaGray(300),
        bgActionSecondaryRest = p.main,
        bgActionTertiaryHovered = r.gray(300),
        bgActionTertiaryRest = p.main,
        bgActionTertiarySelected = r.gray(400),
        bgBadgeAccent = r.accent(400),
        bgBadgeDefault = p.main,
        bgBadgePrimary = r.gray(1400),
        bgBadgeSecondary = r.gray(400),
        bgCanvasDefault = p.main,
        bgCanvasDefaultLevel1 = p.main,
        bgCanvasDisabled = r.gray(200),
        bgSubtlePrimary = r.gray(400),
        bgSubtleSecondary = r.gray(300),
        bgSubtleSecondaryLevel0 = r.gray(300),
        bgSubtleTertiary = r.gray(100),
        bgSuccessHovered = r.accent(1000),
        bgSuccessPressed = r.accent(1100),
        bgSuccessRest = r.accent(900),
        bgSuccessSubtle = r.accent(200),
        borderAccentPrimary = r.accent(900),
        borderAccentSubtle = r.accent(700),
        borderDisabled = r.gray(500),
        borderInteractiveHovered = r.gray(1100),
        borderInteractivePrimary = r.gray(800),
        borderInteractiveSecondary = r.gray(600),
        borderSuccessPrimary = r.accent(900),
        borderSuccessSubtle = r.accent(500),
        gradientActionStop1 = r.accent(500),
        gradientActionStop2 = r.accent(700),
        gradientActionStop3 = r.accent(900),
        gradientActionStop4 = r.accent(1100),
        gradientCriticalStop2 = p.main,
        gradientInfoStop2 = p.main,
        iconAccentPrimary = r.accent(900),
        iconAccentTertiary = r.accent(800),
        iconDisabled = r.gray(700),
        iconOnSolidPrimary = p.main,
        iconPrimary = r.gray(1400),
        iconPrimaryAlpha = r.alphaGray(1400),
        iconQuaternary = r.gray(700),
        iconQuaternaryAlpha = r.alphaGray(700),
        iconSecondary = r.gray(900),
        iconSecondaryAlpha = r.alphaGray(900),
        iconSuccessPrimary = r.accent(900),
        iconTertiary = r.gray(800),
        iconTertiaryAlpha = r.alphaGray(800),
        separatorPrimary = r.gray(400),
        separatorSecondary = r.gray(300),
        textActionAccent = r.accent(900),
        textActionPrimary = r.gray(1400),
        textActionSuccess = r.accent(900),
        textBadgeAccent = r.accent(1100),
        textDisabled = r.gray(800),
        textOnSolidPrimary = p.main,
        textPrimary = r.gray(1400),
        textSecondary = r.gray(900),
        textSuccessPrimary = r.accent(900),
    ).copy(
        bgCanvasDefault = p.main,
        bgCanvasDefaultLevel1 = p.composer,
        bgCanvasDisabled = p.roomList,
        bgSubtleSecondary = p.roomList,
        bgSubtleSecondaryLevel0 = p.roomList,
        textOnSolidPrimary = p.onAccent,
        iconOnSolidPrimary = p.onAccent,
    )
    val danger = p.danger ?: return colors
    return colors.copy(
        textCriticalPrimary = danger,
        iconCriticalPrimary = danger,
        borderCriticalPrimary = danger,
    )
}
