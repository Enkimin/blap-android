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
    // Blap: the OAuth client_uri is URL_WEBSITE with no path suffix.
    val OAUTH_CLIENT_URL_PATH: String? = null
    // Blap: URL_WEBSITE, URL_LOGO, URL_ACCEPTABLE_USE and URL_POLICY are sent to the homeserver's
    // authentication service when registering as an OAuth client. It refuses the registration
    // unless all four are https URLs on one host, and that host reversed is the start of
    // METADATA_HOST_REVERSED (the sign-in redirect scheme). Change them only as a set.
    val URL_WEBSITE: String? = "https://blap.utn.lol"
    val URL_LOGO: String? = "https://blap.utn.lol/icon.png"
    val URL_COPYRIGHT: String? = "https://github.com/Enkimin/blap/blob/main/LICENSE-AGPL-3.0"
    val URL_ACCEPTABLE_USE: String? = "https://blap.utn.lol/terms.html"
    val URL_PRIVACY: String? = "https://blap.utn.lol/privacy.html"
    val URL_POLICY: String? = "https://blap.utn.lol/privacy.html"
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
