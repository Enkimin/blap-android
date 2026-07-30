/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.pushproviders.ntfy

object NtfyConfig {
    /**
     * Default ntfy server. Any ntfy instance with the built-in Matrix push gateway works;
     * this is the dedicated Blap push instance. Overridable at runtime via
     * [NtfyStore.setServerUrl]. (ntfy.sh is NOT usable — it blocks Matrix gateway traffic.)
     */
    const val DEFAULT_SERVER_URL: String = "https://blappush.utn.lol"

    /**
     * ntfy tops out at 64 chars per topic; "up" prefix matches the ntfy UnifiedPush
     * ACL convention so `deny-all + up*` server configs work unchanged.
     */
    const val TOPIC_PREFIX: String = "up"

    const val INDEX = 0
    const val NAME = "Blap"

    const val DISTRIBUTOR_VALUE = "blap-ntfy"
    const val DISTRIBUTOR_LABEL = "Blap built-in push"
}
