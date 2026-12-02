/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2023-2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.preferences.impl.root

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import io.element.android.compound.tokens.BlapSkins
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.tokens.generated.CompoundIcons
import io.element.android.features.preferences.impl.R
import io.element.android.features.preferences.impl.account.PreferencesAccountView
import io.element.android.features.preferences.impl.user.UserPreferences
import io.element.android.features.preferences.impl.userstatus.UserStatusState
import io.element.android.features.preferences.impl.userstatus.UserStatusView
import io.element.android.libraries.architecture.AsyncAction
import io.element.android.libraries.architecture.coverage.ExcludeFromCoverage
import io.element.android.libraries.designsystem.components.async.AsyncActionIndicator
import io.element.android.libraries.designsystem.components.async.AsyncIndicator
import io.element.android.libraries.designsystem.components.list.ListItemContent
import io.element.android.libraries.designsystem.components.preferences.PreferenceCategory
import io.element.android.libraries.designsystem.components.preferences.PreferencePage
import io.element.android.libraries.designsystem.preview.ElementPreviewDark
import io.element.android.libraries.designsystem.preview.ElementPreviewLight
import io.element.android.libraries.designsystem.preview.PreviewWithLargeHeight
import io.element.android.libraries.designsystem.theme.components.HorizontalDivider
import io.element.android.libraries.designsystem.theme.components.IconSource
import io.element.android.libraries.designsystem.theme.components.ListItem
import io.element.android.libraries.designsystem.theme.components.Text
import io.element.android.libraries.designsystem.utils.CommonDrawables
import io.element.android.libraries.designsystem.utils.snackbar.SnackbarHost
import io.element.android.libraries.designsystem.utils.snackbar.rememberSnackbarHostState
import io.element.android.libraries.emoji.api.picker.EmojiPickerRenderer
import io.element.android.libraries.emoji.api.picker.NoOpEmojiPickerRenderer
import io.element.android.libraries.matrix.api.core.SessionId
import io.element.android.libraries.matrix.api.user.MatrixUser
import io.element.android.libraries.matrix.ui.components.switchaccount.AccountSwitchSection
import io.element.android.libraries.testtags.TestTags
import io.element.android.libraries.testtags.testTag
import io.element.android.libraries.ui.strings.CommonStrings

@Composable
fun PreferencesRootView(
    state: PreferencesRootState,
    emojiPickerRenderer: EmojiPickerRenderer,
    onBackClick: () -> Unit,
    onAddAccountClick: () -> Unit,
    onSwitchToSession: (SessionId) -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenLockScreenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenDeveloperSettings: () -> Unit,
    onOpenMediaSettings: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onOpenLabs: () -> Unit,
    onEditProfileClick: (MatrixUser) -> Unit,
    onSecureBackupClick: () -> Unit,
    onManageAccountClick: (url: String) -> Unit,
    onLinkNewDeviceClick: () -> Unit,
    onOpenRageShake: () -> Unit,
    onModerationAndSafetyClick: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onSignOutClick: () -> Unit,
    onDeactivateClick: () -> Unit,
    modifier: Modifier = Modifier,
    // Blap: opens the Themes screen
    onOpenThemes: () -> Unit = {},
) {
    val snackbarHostState = rememberSnackbarHostState(snackbarMessage = state.snackbarMessage)

    Box(modifier = modifier) {
        // Include pref from other modules
        PreferencePage(
            onBackClick = onBackClick,
            title = stringResource(id = CommonStrings.common_settings),
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) {
            UserPreferences(
                modifier = Modifier
                    .testTag(TestTags.settingsUserProfile)
                    .clickable {
                        onEditProfileClick(state.myUser)
                    },
                matrixUser = state.myUser,
            )
            if (state.userStatusState != null) {
                UserStatusSection(
                    userStatusState = state.userStatusState,
                    emojiPickerRenderer = emojiPickerRenderer,
                )
            }
            if (state.isMultiAccountEnabled) {
                MultiAccountSection(
                    state = state,
                    onAddAccountClick = onAddAccountClick,
                    onSwitchToSession = onSwitchToSession,
                )
            }
            HorizontalDivider(
                thickness = 8.dp,
                color = ElementTheme.colors.bgSubtleSecondary,
            )
            // Account settings section
            PreferencesAccountView(
                state = state.preferencesAccountState,
                onSecureBackupClick = onSecureBackupClick,
                onManageAccountClick = onManageAccountClick,
                onLinkNewDeviceClick = onLinkNewDeviceClick,
                onOpenRageShake = onOpenRageShake,
                onModerationAndSafetyClick = onModerationAndSafetyClick,
                onOpenNotificationSettings = onOpenNotificationSettings,
                onSignOutClick = onSignOutClick,
                onDeactivateClick = onDeactivateClick,
            )
            // 'App settings' section
            AppSettingsSection(
                state = state,
                onOpenLockScreenSettings = onOpenLockScreenSettings,
                onOpenMediaSettings = onOpenMediaSettings,
                onOpenLocationSettings = onOpenLocationSettings,
                onOpenThemes = onOpenThemes,
            )
            // General section
            GeneralSection(
                state = state,
                onOpenAbout = onOpenAbout,
                onOpenAnalytics = onOpenAnalytics,
                onOpenDeveloperSettings = onOpenDeveloperSettings,
                onOpenLabs = onOpenLabs,
            )
            // Version
            Footer(
                version = state.version,
                onClick = if (!state.showDeveloperSettings) {
                    { state.eventSink(PreferencesRootEvent.OnVersionInfoClick) }
                } else {
                    null
                }
            )
        }
        state.userStatusState?.let {
            UserStatusUpdateIndicator(it.updateStatusAction)
        }
    }
}

@Composable
private fun BoxScope.UserStatusUpdateIndicator(updateStatusAction: AsyncAction<Unit>) {
    AsyncActionIndicator(
        asyncAction = updateStatusAction,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .statusBarsPadding(),
        loading = { AsyncIndicator.Loading(text = stringResource(CommonStrings.common_saving)) },
        failure = { _ -> AsyncIndicator.Failure(text = stringResource(CommonStrings.common_failed)) },
    )
}

@Composable
private fun ColumnScope.UserStatusSection(
    userStatusState: UserStatusState,
    emojiPickerRenderer: EmojiPickerRenderer,
) {
    HorizontalDivider(
        thickness = 1.dp,
        color = ElementTheme.colors.bgSubtleSecondary,
    )
    UserStatusView(
        state = userStatusState,
        emojiPickerRenderer = emojiPickerRenderer,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ColumnScope.MultiAccountSection(
    state: PreferencesRootState,
    onAddAccountClick: () -> Unit,
    onSwitchToSession: (SessionId) -> Unit,
) {
    HorizontalDivider(
        thickness = 8.dp,
        color = ElementTheme.colors.bgSubtleSecondary,
    )
    AccountSwitchSection(
        otherAccounts = state.otherSessions,
        isExpanded = state.isOtherAccountsSectionExpanded,
        canAddAccount = true,
        onToggleExpand = { state.eventSink(PreferencesRootEvent.ToggleOtherAccountsExpanded) },
        onSelectAccount = onSwitchToSession,
        onAddAccountClick = onAddAccountClick,
    )
}

@Composable
private fun AppSettingsSection(
    state: PreferencesRootState,
    onOpenLockScreenSettings: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onOpenMediaSettings: () -> Unit,
    onOpenThemes: () -> Unit,
) {
    PreferenceCategory(
        title = stringResource(CommonStrings.common_app_settings),
    ) {
        // Blap: the Themes screen replaces upstream's System / Light / Dark dropdown.
        // Blap is dark-only until its light themes are done.
        val skin by BlapSkins.current.collectAsState()
        ListItem(
            content = { Text("Themes") },
            supportingContent = { Text(skin.title) },
            leadingContent = ListItemContent.Icon(IconSource.Vector(CompoundIcons.DarkMode())),
            onClick = onOpenThemes,
        )
        ListItem(
            content = { Text(stringResource(id = CommonStrings.common_media_upload_quality)) },
            // Blap: one line saying what is behind the row
            supportingContent = { Text("How much photos and videos are shrunk before they are sent.") },
            leadingContent = ListItemContent.Icon(IconSource.Vector(CompoundIcons.Image())),
            onClick = onOpenMediaSettings,
        )
        ListItem(
            content = { Text(stringResource(id = CommonStrings.common_screen_lock)) },
            // Blap: one line saying what is behind the row
            supportingContent = { Text("Ask for a PIN or fingerprint when Blap opens.") },
            leadingContent = ListItemContent.Icon(IconSource.Vector(CompoundIcons.Lock())),
            onClick = onOpenLockScreenSettings,
        )
        if (state.showLocationSettings) {
            ListItem(
                content = { Text(stringResource(id = CommonStrings.common_location_sharing)) },
                // Blap: one line saying what is behind the row
                supportingContent = { Text("How precisely and how often your live location is shared in a chat.") },
                leadingContent = ListItemContent.Icon(IconSource.Vector(CompoundIcons.LocationPin())),
                onClick = onOpenLocationSettings,
            )
        }
    }
}

@Composable
private fun ColumnScope.GeneralSection(
    state: PreferencesRootState,
    onOpenAbout: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenLabs: () -> Unit,
    onOpenDeveloperSettings: () -> Unit,
) {
    HorizontalDivider(
        thickness = 1.dp,
        color = ElementTheme.colors.bgSubtleSecondary,
    )
    if (state.showAnalyticsSettings) {
        ListItem(
            content = { Text(stringResource(id = CommonStrings.common_analytics)) },
            leadingContent = ListItemContent.Icon(IconSource.Vector(CompoundIcons.Chart())),
            onClick = onOpenAnalytics,
        )
    }
    if (state.showLabsItem) {
        ListItem(
            content = { Text(stringResource(id = R.string.screen_labs_title)) },
            // Blap: one line saying what is behind the row
            supportingContent = { Text("Unfinished features. Turning one on can break things.") },
            leadingContent = ListItemContent.Icon(IconSource.Vector(CompoundIcons.Labs())),
            onClick = onOpenLabs,
        )
    }
    ListItem(
        content = { Text(stringResource(id = CommonStrings.common_about)) },
        // Blap: one line saying what is behind the row
        supportingContent = { Text("Version, licences and legal notices.") },
        leadingContent = ListItemContent.Icon(IconSource.Vector(CompoundIcons.Info())),
        onClick = onOpenAbout,
    )
    BlapUpdateRow(state = state.blapUpdate, eventSink = state.eventSink)
    // Blap: which releases the row above (and the chat-list banner) offer
    ListItem(
        content = { Text("Get dev builds") },
        supportingContent = { Text("Test builds as they are made, before they are released. Expect rough edges.") },
        leadingContent = ListItemContent.Icon(IconSource.Vector(CompoundIcons.Labs())),
        trailingContent = ListItemContent.Switch(checked = state.blapDevUpdates),
        onClick = { state.eventSink(PreferencesRootEvent.BlapSetDevUpdates(!state.blapDevUpdates)) },
    )
    // Put developer settings at the end, so nothing bad happens if the user clicks 8 times to enable the entry
    AnimatedVisibility(
        visible = state.showDeveloperSettings,
    ) {
        DeveloperPreferencesView(onOpenDeveloperSettings)
    }
}

/**
 * Blap: one row that walks through check → result → install. Tapping it checks, or
 * installs when an update was found; it is inert while checking or downloading.
 */
@Composable
private fun BlapUpdateRow(
    state: BlapUpdateCheckState,
    eventSink: (PreferencesRootEvent) -> Unit,
) {
    val size = (state as? BlapUpdateCheckState.Available)?.info?.sizeBytes
        ?: (state as? BlapUpdateCheckState.Failed)?.info?.sizeBytes
    val sizeText = size?.let { "${(it + 500_000) / 1_000_000} MB" }
    val headline = when (state) {
        BlapUpdateCheckState.Idle, BlapUpdateCheckState.NoUpdate, BlapUpdateCheckState.Checking -> "Check for updates"
        is BlapUpdateCheckState.Available -> "Install Blap ${state.info.version}"
        is BlapUpdateCheckState.Downloading -> "Downloading Blap ${state.info.version}…" +
            (state.progress?.let { " ${(it * 100).toInt()}%" } ?: "")
        is BlapUpdateCheckState.Failed -> "Retry download of Blap ${state.info.version}"
    }
    val supporting = when (state) {
        BlapUpdateCheckState.Idle -> null
        BlapUpdateCheckState.Checking -> "Checking…"
        BlapUpdateCheckState.NoUpdate -> "No update found"
        is BlapUpdateCheckState.Available -> listOfNotNull(
            // what the update is, in the words of the release notes
            state.info.summary,
            listOfNotNull(
                sizeText,
                "you're on mobile data".takeIf { state.info.metered },
                "the system installer opens after download",
            ).joinToString(" · "),
        ).joinToString("\n")
        is BlapUpdateCheckState.Downloading -> null
        is BlapUpdateCheckState.Failed -> "Download failed — check your connection"
    }
    val busy = state is BlapUpdateCheckState.Checking || state is BlapUpdateCheckState.Downloading
    ListItem(
        content = { Text(headline) },
        supportingContent = supporting?.let { { Text(it) } },
        leadingContent = ListItemContent.Icon(IconSource.Vector(CompoundIcons.Download())),
        enabled = !busy,
        onClick = {
            when (state) {
                is BlapUpdateCheckState.Available, is BlapUpdateCheckState.Failed -> eventSink(PreferencesRootEvent.BlapInstallUpdate)
                else -> eventSink(PreferencesRootEvent.BlapCheckForUpdate)
            }
        },
    )
}

@Composable
private fun ColumnScope.Footer(
    version: String,
    onClick: (() -> Unit)?,
) {
    Text(
        modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .clickable(enabled = onClick != null, onClick = onClick ?: {})
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        textAlign = TextAlign.Center,
        text = version,
        style = ElementTheme.typography.fontBodySmRegular,
        color = ElementTheme.colors.textSecondary,
    )
}

@Composable
private fun DeveloperPreferencesView(onOpenDeveloperSettings: () -> Unit) {
    ListItem(
        content = { Text(stringResource(id = CommonStrings.common_developer_options)) },
        leadingContent = ListItemContent.Icon(IconSource.Vector(CompoundIcons.Code())),
        onClick = onOpenDeveloperSettings
    )
}

@PreviewWithLargeHeight
@Composable
internal fun PreferencesRootViewLightPreview(@PreviewParameter(PreferencesRootStatePreviewParam::class) state: PreferencesRootState) =
    ElementPreviewLight(
        drawableFallbackForImages = CommonDrawables.sample_avatar,
    ) { ContentToPreview(state) }

@PreviewWithLargeHeight
@Composable
internal fun PreferencesRootViewDarkPreview(@PreviewParameter(PreferencesRootStatePreviewParam::class) state: PreferencesRootState) =
    ElementPreviewDark(
        drawableFallbackForImages = CommonDrawables.sample_avatar,
    ) { ContentToPreview(state) }

@ExcludeFromCoverage
@Composable
private fun ContentToPreview(state: PreferencesRootState) {
    PreferencesRootView(
        state = state,
        emojiPickerRenderer = NoOpEmojiPickerRenderer,
        onBackClick = {},
        onAddAccountClick = {},
        onSwitchToSession = {},
        onOpenAnalytics = {},
        onOpenDeveloperSettings = {},
        onOpenLocationSettings = {},
        onOpenMediaSettings = {},
        onOpenLabs = {},
        onOpenAbout = {},
        onOpenLockScreenSettings = {},
        onEditProfileClick = {},
        onSecureBackupClick = {},
        onManageAccountClick = {},
        onLinkNewDeviceClick = {},
        onOpenRageShake = {},
        onModerationAndSafetyClick = {},
        onOpenNotificationSettings = {},
        onSignOutClick = {},
        onDeactivateClick = {},
    )
}
