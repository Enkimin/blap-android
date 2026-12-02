/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.matrix.api.auth

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.net.URI

/**
 * The homeserver's authentication service refuses to register an OAuth client whose
 * logo, terms and policy links are not https links on the host of its client_uri.
 */
class OAuthConfigTest {
    private val linked = listOf(OAuthConfig.LOGO_URI, OAuthConfig.TOS_URI, OAuthConfig.POLICY_URI)

    @Test
    fun `every registration link is an https link`() {
        (linked + OAuthConfig.CLIENT_URI).forEach { assertThat(URI(it).scheme).isEqualTo("https") }
    }

    @Test
    fun `logo, terms and policy links are on the client_uri host`() {
        val clientHost = URI(OAuthConfig.CLIENT_URI).host
        linked.forEach { link ->
            val host = URI(link).host
            assertThat(host == clientHost || host.endsWith(".$clientHost")).isTrue()
        }
    }
}
