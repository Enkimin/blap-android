/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package config

object BuildTimeConfig {
    const val APPLICATION_ID = "lol.utn.blap"
    const val APPLICATION_NAME = "Blap"

    val METADATA_HOST_REVERSED: String? = "lol.utn.blap"
    // Blap: keep the OAuth client_uri equal to URL_WEBSITE (no path suffix), as registered so far
    val OAUTH_CLIENT_URL_PATH: String? = null
    val URL_WEBSITE: String? = "https://git.utn.lol/enki/blap"
    val URL_LOGO: String? = "https://git.utn.lol/enki/blap/raw/branch/main/apps/desktop/build/icon.png"
    val URL_COPYRIGHT: String? = "https://git.utn.lol/enki/blap/src/branch/main/LICENSE-AGPL-3.0"
    val URL_ACCEPTABLE_USE: String? = "https://git.utn.lol/enki/blap"
    val URL_PRIVACY: String? = "https://git.utn.lol/enki/blap"
    val URL_POLICY: String? = null
    val SERVICES_MAPTILER_BASE_URL: String? = null
    val SERVICES_MAPTILER_APIKEY: String? = null
    val SERVICES_MAPTILER_LIGHT_MAPID: String? = null
    val SERVICES_MAPTILER_DARK_MAPID: String? = null
    val SERVICES_POSTHOG_HOST: String? = null
    val SERVICES_POSTHOG_APIKEY: String? = null
    val SERVICES_SENTRY_DSN: String? = null
    val SERVICES_SENTRY_DSN_RUST: String? = null
    val BUG_REPORT_URL: String? = null
    val BUG_REPORT_APP_NAME: String? = null
    const val PUSH_CONFIG_INCLUDE_FIREBASE: Boolean = false
    const val PUSH_CONFIG_INCLUDE_UNIFIED_PUSH: Boolean = true
    // Blap: pusher app id (was appconfig PushConfig.PUSHER_APP_ID before upstream moved it here)
    val PUSHER_APP_ID_RELEASE: String? = "lol.utn.blap.android"
    val PUSHER_APP_ID_DEBUG: String? = "lol.utn.blap.android"
    val PUSHER_APP_ID_NIGHTLY: String? = "lol.utn.blap.android"
    // Blap: unchanged from before the v26.11.1 merge (the element.io link filters were always
    // declared; upstream only made them switchable). Set to false to stop claiming them.
    const val ELEMENT_LINKS_ENABLED: Boolean = true
    const val ELEMENT_MOBILE_LINK_PATH: String = "/element/"
}
