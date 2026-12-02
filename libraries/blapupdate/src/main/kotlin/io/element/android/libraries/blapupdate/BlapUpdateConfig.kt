/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.blapupdate

object BlapUpdateConfig {
    /**
     * GitHub releases of Enkimin/blap-android, the same feed Obtainium uses (moved off
     * git.utn.lol in 1.2.1). The release JSON has the same fields the checker reads from
     * Gitea: tag_name, body, and assets with name / browser_download_url / size.
     */
    const val LATEST_RELEASE_URL: String = "https://api.github.com/repos/Enkimin/blap-android/releases/latest"

    /**
     * The recent releases, pre-releases included: what the dev update channel chooses from.
     * "latest" above never answers with a pre-release, which is what keeps dev builds away
     * from the stable channel.
     */
    const val RECENT_RELEASES_URL: String = "https://api.github.com/repos/Enkimin/blap-android/releases?per_page=30"
}
