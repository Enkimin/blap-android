/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2023-2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.preferences.impl.root

import io.element.android.features.logout.api.direct.DirectLogoutState
import io.element.android.features.preferences.impl.userstatus.UserStatusState
import io.element.android.libraries.blapupdate.BlapUpdateInfo
import io.element.android.libraries.designsystem.utils.snackbar.SnackbarMessage
import io.element.android.libraries.matrix.api.core.DeviceId
import io.element.android.libraries.matrix.api.user.MatrixUser
import kotlinx.collections.immutable.ImmutableList

data class PreferencesRootState(
    val myUser: MatrixUser,
    val userStatusState: UserStatusState?,
    val version: String,
    val deviceId: DeviceId?,
    val isMultiAccountEnabled: Boolean,
    val otherSessions: ImmutableList<MatrixUser>,
    val showSecureBackup: Boolean,
    val showSecureBackupBadge: Boolean,
    val accountManagementUrl: String?,
    val canReportBug: Boolean,
    val showLinkNewDevice: Boolean,
    val showAnalyticsSettings: Boolean,
    val showDeveloperSettings: Boolean,
    val canDeactivateAccount: Boolean,
    val nbOfBlockedUsers: Int,
    val showLabsItem: Boolean,
    val directLogoutState: DirectLogoutState,
    val snackbarMessage: SnackbarMessage?,
    // Blap: manual "Check for updates" row
    val blapUpdate: BlapUpdateCheckState = BlapUpdateCheckState.Idle,
    val eventSink: (PreferencesRootEvent) -> Unit,
) {
    val showBlockedUsersItem = nbOfBlockedUsers > 0
}

/** Blap: state of the manual update check in Settings. */
sealed interface BlapUpdateCheckState {
    data object Idle : BlapUpdateCheckState
    data object Checking : BlapUpdateCheckState

    /** No newer release found (or the forge couldn't be reached). */
    data object NoUpdate : BlapUpdateCheckState
    data class Available(val info: BlapUpdateInfo) : BlapUpdateCheckState
    data class Downloading(val info: BlapUpdateInfo, val progress: Float?) : BlapUpdateCheckState
    data class Failed(val info: BlapUpdateInfo) : BlapUpdateCheckState
}
