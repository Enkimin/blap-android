/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2024, 2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

import config.AnalyticsConfig
import config.BuildTimeConfig
import config.PushProvidersConfig

object ModulesConfig {
    val pushProvidersConfig = PushProvidersConfig(
        includeFirebase = BuildTimeConfig.PUSH_CONFIG_INCLUDE_FIREBASE,
        includeUnifiedPush = BuildTimeConfig.PUSH_CONFIG_INCLUDE_UNIFIED_PUSH,
    )

    // Blap: telemetry ripped out. Upstream's non-enterprise branch hardcoded
    // Posthog+Sentry ON (Element's endpoints compiled into the APK, opt-in prompt
    // at onboarding). Blap always builds the no-op analytics service instead —
    // the provider modules never enter the dependency graph.
    @Suppress("UNUSED_PARAMETER")
    fun analyticsConfig(isEnterpriseBuild: Boolean): AnalyticsConfig = AnalyticsConfig.Disabled
}
