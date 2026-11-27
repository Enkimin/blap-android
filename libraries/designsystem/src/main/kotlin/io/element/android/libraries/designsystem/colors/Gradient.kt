/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.designsystem.colors

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import io.element.android.compound.theme.ElementTheme

@Composable
@ReadOnlyComposable
fun gradientActionColors(): List<Color> = listOf(
    ElementTheme.colors.gradientActionStop1,
    ElementTheme.colors.gradientActionStop2,
    ElementTheme.colors.gradientActionStop3,
    ElementTheme.colors.gradientActionStop4,
)

@Composable
@ReadOnlyComposable
fun gradientSubtleColors(): List<Color> {
    // Blap: a tint of the current skin's accent, fading out. Compound's own stops are a
    // translucent green ramp that no skin sets, so the top of the home screen stayed
    // Element-green on every theme.
    val accent = ElementTheme.colors.bgAccentRest
    return listOf(0.16f, 0.12f, 0.08f, 0.04f, 0.015f, 0f).map { accent.copy(alpha = it) }
}

@Composable
@ReadOnlyComposable
fun gradientInfoColors(): List<Color> = listOf(
    ElementTheme.colors.gradientInfoStop1,
    ElementTheme.colors.gradientInfoStop2,
)

@Composable
@ReadOnlyComposable
fun gradientCriticalColors(): List<Color> = listOf(
    ElementTheme.colors.gradientCriticalStop1,
    ElementTheme.colors.gradientCriticalStop2,
)
