import extension.setupDependencyInjection
import extension.testCommonDependencies

/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */
plugins {
    id("io.element.android-library")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "io.element.android.libraries.pushproviders.ntfy"
}

setupDependencyInjection()

dependencies {
    implementation(projects.libraries.androidutils)
    implementation(projects.libraries.core)
    implementation(projects.libraries.matrix.api)
    implementation(projects.libraries.push.api)
    implementation(projects.libraries.uiStrings)

    implementation(projects.libraries.pushstore.api)
    implementation(projects.libraries.pushproviders.api)
    // Reused for parsing the Matrix push gateway payload, which ntfy relays verbatim.
    implementation(projects.libraries.pushproviders.unifiedpush)
    implementation(projects.libraries.architecture)
    implementation(projects.services.toolbox.api)

    implementation(libs.androidx.corektx)
    implementation(platform(libs.network.okhttp.bom))
    implementation(libs.network.okhttp.okhttp)

    implementation(libs.serialization.json)

    testCommonDependencies(libs)
    testImplementation(projects.libraries.matrix.test)
    testImplementation(projects.libraries.push.test)
    testImplementation(projects.libraries.pushstore.test)
}
