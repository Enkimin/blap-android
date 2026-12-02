/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.blapupdate

/**
 * Which releases the app offers as updates. Same rules as the desktop client
 * (apps/desktop/src/update-channel.ts there).
 */
enum class BlapUpdateChannel {
    /** Full releases only (the default). */
    Stable,

    /** Pre-release builds cut from the dev branch as well, e.g. "1.2.5-dev.2". */
    Dev,
}

/** True for a pre-release version such as "1.2.5-dev.2" or "1.2.4-devtest1". */
fun isBlapPrerelease(version: String): Boolean = version.contains('-')

private fun numbersOf(version: String): List<Int>? =
    version.substringBefore('-').split('.').map { it.toIntOrNull() ?: return null }

/**
 * Orders two versions the way semver does: negative when [a] is older than [b], positive
 * when newer, 0 when equal. "1.2.5-dev.2" is older than "1.2.5" and newer than
 * "1.2.5-dev.1" and "1.2.4"; "dev.10" is newer than "dev.9".
 * Null when either version is malformed, so a malformed version is never treated as newer.
 */
fun compareBlapVersions(a: String, b: String): Int? {
    val x = numbersOf(a) ?: return null
    val y = numbersOf(b) ?: return null
    for (i in 0 until maxOf(x.size, y.size)) {
        val diff = x.getOrElse(i) { 0 } - y.getOrElse(i) { 0 }
        if (diff != 0) return diff
    }
    val p = if (isBlapPrerelease(a)) a.substringAfter('-').split('.') else emptyList()
    val q = if (isBlapPrerelease(b)) b.substringAfter('-').split('.') else emptyList()
    // Same numbers: a full release is newer than any pre-release of it.
    if (p.isEmpty() || q.isEmpty()) return q.size - p.size
    for (i in 0 until maxOf(p.size, q.size)) {
        val left = p.getOrNull(i) ?: return -1
        val right = q.getOrNull(i) ?: return 1
        val leftNumber = left.toIntOrNull()
        val rightNumber = right.toIntOrNull()
        when {
            leftNumber != null && rightNumber != null -> if (leftNumber != rightNumber) return leftNumber - rightNumber
            // numeric identifiers sort before words
            leftNumber != null -> return -1
            rightNumber != null -> return 1
            left != right -> return left.compareTo(right)
        }
    }
    return 0
}

/**
 * The version to offer as an update to an app running [current], out of the published
 * [versions], or null when there is nothing to offer.
 *
 * On the stable channel only full releases count. On the dev channel the newest release of
 * any kind counts, with one exception: someone running a dev build is not offered the full
 * release with the same numbers. That release is the last dev build renamed, and being asked
 * to reinstall it is the interruption the dev channel exists to avoid. They move on with the
 * next dev build.
 */
fun blapVersionToOffer(versions: List<String>, current: String, channel: BlapUpdateChannel): String? {
    val newest = versions
        .filter { channel == BlapUpdateChannel.Dev || !isBlapPrerelease(it) }
        .filter { numbersOf(it) != null }
        .maxWithOrNull { a, b -> compareBlapVersions(a, b) ?: 0 }
        ?: return null
    val order = compareBlapVersions(newest, current) ?: return null
    if (order <= 0) return null
    val renamedDevBuild = channel == BlapUpdateChannel.Dev &&
        isBlapPrerelease(current) &&
        !isBlapPrerelease(newest) &&
        numbersOf(newest) == numbersOf(current)
    return newest.takeUnless { renamedDevBuild }
}
