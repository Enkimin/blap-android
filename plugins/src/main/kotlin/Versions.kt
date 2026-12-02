/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2022-2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

import org.gradle.api.JavaVersion
import org.gradle.jvm.toolchain.JavaLanguageVersion

/**
 * Version codes are quite sensitive, because there is a mix between bundle and APKs.
 * Max versionCode allowed by the PlayStore (for information):
 * 2_100_000_000
 *
 * Also note that the versionCode is multiplied by 10 in app/build.gradle.kts:
 * ```
 * output.versionCode.set((output.versionCode.orNull ?: 0) * 10 + abiCode)
 * ```
 * We are using a CalVer-like approach to version the application. The version code is calculated as follows:
 * - 2 digits for the year
 * - 2 digits for the month
 * - 1 (or 2) digits for the release number
 * Note that the version codes need to be greater than the ones calculated for the previous releases, so we use
 * year on 4 digits for this internal value.
 * So for instance, the first release of Jan 2025 will have:
 * - the version name: 25.01.0
 * - the version code: 20250100a (202_501_00a) where `a` stands for the architecture code
 */

/**
 * Blap Android versions INDEPENDENTLY of desktop (upstream's CalVer scheme is gone,
 * and lockstep with desktop was explicitly rejected — auto-update tooling needs this
 * repo's own monotonic version line). Bump per Android release; versionCode derives
 * from these and must only grow (max 2 digits for minor/patch).
 */
private const val versionMajor = 1
private const val versionMinor = 2
private const val versionPatch = 4

/**
 * Blap: 0 for a full release. For a dev build cut from the dev branch, its number (1..98):
 * the version name becomes e.g. "1.2.5-dev.2", which only apps set to the dev update
 * channel are offered. Set the three numbers above to the release being worked TOWARDS.
 */
private const val versionDev = 0

// Dev-test suffix for pre-release sideload builds; set to "" for real releases.
private const val versionSuffix = ""

object Versions {
    /**
     * Base version code that will be set in the Android Manifest.
     * The value will be modified at build time to add the ABI code when APK are build.
     * AAB will have a ABI code of 0.
     * NOTE: this is a one-time DOWNGRADE from the upstream CalVer codes (2026xxxxx) —
     * installs from before 1.0.4 must be uninstalled once; sideloads update in place after.
     *
     * Blap: the last two digits number the dev builds of a version (01..98) and are 99 for
     * its full release, so every dev build installs over the previous release and the
     * previous dev build, and the full release installs over all of them. With the ABI
     * digit appended, 1.2.5-dev.1 is 10205010 and 1.2.5 is 10205990. Codes before this
     * scheme were six digits (1.2.4 = 102040), so everything installs over those too.
     * One-way: going back to shorter codes would read as a downgrade.
     */
    val VERSION_CODE =
        (versionMajor * 10_000 + versionMinor * 100 + versionPatch) * 100 + (if (versionDev > 0) versionDev else 99)
    val VERSION_NAME =
        "$versionMajor.$versionMinor.$versionPatch" + (if (versionDev > 0) "-dev.$versionDev" else "") + versionSuffix

    /**
     * Compile SDK version. Must be updated when a new Android version is released.
     * When updating COMPILE_SDK, please also update BUILD_TOOLS_VERSION.
     */
    const val COMPILE_SDK = 37

    /**
     * Build tools version. Must be kept in sync with COMPILE_SDK.
     * The value is used by the release script.
     */
    @Suppress("unused")
    private const val BUILD_TOOLS_VERSION = "37.0.0"

    /**
     * Target SDK version. Should be kept up to date with COMPILE_SDK.
     */
    const val TARGET_SDK = 37

    /**
     * Minimum SDK version for FOSS builds.
     */
    private const val MIN_SDK_FOSS = 24

    /**
     * Minimum SDK version for Enterprise builds.
     */
    private const val MIN_SDK_ENTERPRISE = 33

    /**
     * minSdkVersion that will be set in the Android Manifest.
     */
    fun minSdk(isEnterpriseBuild: Boolean) = if (isEnterpriseBuild) MIN_SDK_ENTERPRISE else MIN_SDK_FOSS

    /**
     * Java version used for compilation.
     * Update this value when you want to use a newer Java version.
     */
    private const val JAVA_VERSION = 21

    val javaVersion: JavaVersion = JavaVersion.toVersion(JAVA_VERSION)
    val javaLanguageVersion: JavaLanguageVersion = JavaLanguageVersion.of(JAVA_VERSION)

    // Perform some checks on the values to avoid releasing with bad values
    init {
        require(versionMinor in 0..99) { "versionMinor must be in [0,99]" }
        require(versionPatch in 0..99) { "versionPatch must be in [0,99]" }
        require(BUILD_TOOLS_VERSION.startsWith(COMPILE_SDK.toString())) { "When updating COMPILE_SDK, please also update BUILD_TOOLS_VERSION" }
    }
}
