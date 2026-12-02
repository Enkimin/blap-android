/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2023-2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.preferences.impl.root

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import dev.zacsweers.metro.Inject
import io.element.android.compound.theme.Theme
import io.element.android.compound.theme.mapToTheme
import io.element.android.features.location.api.LocationService
import io.element.android.features.preferences.impl.account.PreferencesAccountState
import io.element.android.features.preferences.impl.userstatus.UserStatusState
import io.element.android.features.preferences.impl.utils.ShowDeveloperSettingsProvider
import io.element.android.libraries.architecture.Presenter
import io.element.android.libraries.blapupdate.BlapUpdateChannel
import io.element.android.libraries.blapupdate.BlapUpdateChannelStore
import io.element.android.libraries.blapupdate.BlapUpdateChecker
import io.element.android.libraries.blapupdate.BlapUpdateInstaller
import io.element.android.libraries.designsystem.utils.snackbar.SnackbarDispatcher
import io.element.android.libraries.designsystem.utils.snackbar.collectSnackbarMessageAsState
import io.element.android.libraries.di.annotations.SessionCoroutineScope
import io.element.android.libraries.featureflag.api.FeatureFlagService
import io.element.android.libraries.featureflag.api.FeatureFlags
import io.element.android.libraries.matrix.api.MatrixClient
import io.element.android.libraries.matrix.api.MatrixClientProvider
import io.element.android.libraries.matrix.api.core.SessionId
import io.element.android.libraries.matrix.api.user.toMatrixUser
import io.element.android.libraries.matrix.ui.components.switchaccount.OtherAccount
import io.element.android.libraries.preferences.api.store.AppPreferencesStore
import io.element.android.libraries.sessionstorage.api.SessionData
import io.element.android.libraries.sessionstorage.api.SessionStore
import io.element.android.services.analytics.api.AnalyticsService
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@Inject
class PreferencesRootPresenter(
    private val matrixClient: MatrixClient,
    private val analyticsService: AnalyticsService,
    private val versionFormatter: VersionFormatter,
    private val snackbarDispatcher: SnackbarDispatcher,
    private val showDeveloperSettingsProvider: ShowDeveloperSettingsProvider,
    private val featureFlagService: FeatureFlagService,
    private val locationService: LocationService,
    private val sessionStore: SessionStore,
    private val matrixClientProvider: MatrixClientProvider,
    private val appPreferencesStore: AppPreferencesStore,
    private val userStatusPresenter: Presenter<UserStatusState>,
    private val blapUpdateChecker: BlapUpdateChecker,
    private val blapUpdateInstaller: BlapUpdateInstaller,
    private val blapUpdateChannelStore: BlapUpdateChannelStore,
    private val preferencesAccountPresenter: Presenter<PreferencesAccountState>,
    @SessionCoroutineScope
    private val sessionCoroutineScope: CoroutineScope,
) : Presenter<PreferencesRootState> {
    @Composable
    override fun present(): PreferencesRootState {
        val coroutineScope = rememberCoroutineScope()
        val matrixUser = matrixClient.userProfile.collectAsState()
        LaunchedEffect(Unit) {
            // Force a refresh of the profile
            matrixClient.getUserProfile()
        }
        val preferencesAccountState = preferencesAccountPresenter.present()
        val isMultiAccountEnabled by remember {
            featureFlagService.isFeatureEnabledFlow(FeatureFlags.MultiAccount)
        }.collectAsState(initial = false)
        val isOtherAccountsSectionExpanded by remember {
            appPreferencesStore.isOtherAccountsExpandedFlow()
        }.collectAsState(initial = true)
        val isUserStatusSupported by produceState(false) {
            value = matrixClient.isUserStatusSupported().getOrDefault(false)
        }
        val userStatusState = if (isUserStatusSupported) userStatusPresenter.present() else null
        val isBlackThemeAllowed by remember {
            featureFlagService.isFeatureEnabledFlow(FeatureFlags.AllowBlackTheme)
        }.collectAsState(initial = false)
        val theme = remember(isBlackThemeAllowed) {
            appPreferencesStore.getThemeFlow().mapToTheme(isBlackThemeAllowed)
        }.collectAsState(initial = Theme.System)

        val otherSessions by remember {
            sessionStore.sessionsFlow()
                .map { list -> list.filter { it.userId != matrixClient.sessionId.value } }
                .flatMapLatest { sessions ->
                    if (sessions.isEmpty()) {
                        flowOf(persistentListOf())
                    } else {
                        combine(
                            sessions.map { sessionData -> otherAccountFlow(sessionData) }
                        ) { it.toImmutableList() }
                    }
                }
        }.collectAsState(initial = persistentListOf())

        val themeOption by remember {
            derivedStateOf {
                when (theme.value) {
                    Theme.System -> ThemeOption.System
                    Theme.Dark -> ThemeOption.Dark
                    Theme.Black -> ThemeOption.Black
                    Theme.Light -> ThemeOption.Light
                }
            }
        }

        val availableThemeOptions = remember(isBlackThemeAllowed) {
            if (isBlackThemeAllowed) {
                ThemeOption.entries
            } else {
                ThemeOption.entries.filterNot { it == ThemeOption.Black }
            }.toImmutableList()
        }

        val snackbarMessage by snackbarDispatcher.collectSnackbarMessageAsState()
        val hasAnalyticsProviders = remember { analyticsService.getAvailableAnalyticsProviders().isNotEmpty() }

        val showLabsItem = remember { featureFlagService.getAvailableFeatures(isInLabs = true).isNotEmpty() }

        val showDeveloperSettings by showDeveloperSettingsProvider.showDeveloperSettings.collectAsState()

        // Blap: manual update check. The chat-list banner only appears on (re)check
        // timers; this row lets the user ask right now and install from here.
        var blapUpdate by remember { mutableStateOf<BlapUpdateCheckState>(BlapUpdateCheckState.Idle) }
        val blapUpdateChannel by blapUpdateChannelStore.channel.collectAsState()
        val isLocationServiceAvailable by remember { locationService.isServiceAvailable() }.collectAsState()

        fun handleEvent(event: PreferencesRootEvent) {
            when (event) {
                is PreferencesRootEvent.OnVersionInfoClick -> {
                    showDeveloperSettingsProvider.unlockDeveloperSettings(coroutineScope)
                }
                PreferencesRootEvent.ToggleOtherAccountsExpanded -> coroutineScope.launch {
                    appPreferencesStore.setOtherAccountsExpanded(!isOtherAccountsSectionExpanded)
                }
                is PreferencesRootEvent.SetTheme -> sessionCoroutineScope.launch {
                    when (event.theme) {
                        ThemeOption.System -> appPreferencesStore.setTheme(Theme.System.name)
                        ThemeOption.Dark -> appPreferencesStore.setTheme(Theme.Dark.name)
                        ThemeOption.Black -> appPreferencesStore.setTheme(Theme.Black.name)
                        ThemeOption.Light -> appPreferencesStore.setTheme(Theme.Light.name)
                    }
                }
                PreferencesRootEvent.BlapCheckForUpdate -> {
                    if (blapUpdate is BlapUpdateCheckState.Checking || blapUpdate is BlapUpdateCheckState.Downloading) return
                    coroutineScope.launch {
                        blapUpdate = BlapUpdateCheckState.Checking
                        val info = blapUpdateChecker.check()
                        blapUpdate = if (info == null) BlapUpdateCheckState.NoUpdate else BlapUpdateCheckState.Available(info)
                    }
                }
                is PreferencesRootEvent.BlapSetDevUpdates -> {
                    blapUpdateChannelStore.set(if (event.enabled) BlapUpdateChannel.Dev else BlapUpdateChannel.Stable)
                    // What was found on the other channel no longer applies; the row goes back to "Check for updates".
                    if (blapUpdate !is BlapUpdateCheckState.Downloading) blapUpdate = BlapUpdateCheckState.Idle
                }
                PreferencesRootEvent.BlapInstallUpdate -> {
                    val info = when (val current = blapUpdate) {
                        is BlapUpdateCheckState.Available -> current.info
                        is BlapUpdateCheckState.Failed -> current.info
                        else -> return
                    }
                    coroutineScope.launch {
                        blapUpdate = BlapUpdateCheckState.Downloading(info, progress = null)
                        val result = blapUpdateInstaller.downloadAndInstall(info) { progress ->
                            blapUpdate = BlapUpdateCheckState.Downloading(info, progress)
                        }
                        blapUpdate = if (result.isSuccess) BlapUpdateCheckState.Available(info) else BlapUpdateCheckState.Failed(info)
                    }
                }
            }
        }

        return PreferencesRootState(
            myUser = matrixUser.value,
            userStatusState = userStatusState,
            preferencesAccountState = preferencesAccountState,
            theme = themeOption,
            availableThemeOptions = availableThemeOptions,
            version = remember { versionFormatter.get() },
            isMultiAccountEnabled = isMultiAccountEnabled,
            isOtherAccountsSectionExpanded = isOtherAccountsSectionExpanded,
            otherSessions = otherSessions,
            showAnalyticsSettings = hasAnalyticsProviders,
            showDeveloperSettings = showDeveloperSettings,
            showLabsItem = showLabsItem,
            showLocationSettings = isLocationServiceAvailable,
            snackbarMessage = snackbarMessage,
            blapUpdate = blapUpdate,
            blapDevUpdates = blapUpdateChannel == BlapUpdateChannel.Dev,
            eventSink = ::handleEvent,
        )
    }

    /**
     * Build the [OtherAccount] data for a session which is not the current one.
     */
    private fun otherAccountFlow(sessionData: SessionData): Flow<OtherAccount> = flow {
        val user = sessionData.toMatrixUser()
        val client = matrixClientProvider.getOrNull(SessionId(sessionData.userId))
        if (client == null) {
            emit(OtherAccount(user = user, unreadCount = 0))
        } else {
            emitAll(
                combine(client.userProfile, client.totalUnreadCountFlow) { profile, unreadCount ->
                    // Don't use userProfile directly so we don't lose avatarThumbnail
                    OtherAccount(
                        user = user.copy(displayedStatus = profile.displayedStatus, rawStatus = profile.rawStatus),
                        unreadCount = unreadCount.toInt(),
                    )
                }
            )
        }
    }
}
