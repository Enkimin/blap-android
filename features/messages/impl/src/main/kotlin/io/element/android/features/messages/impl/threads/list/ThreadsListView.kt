/*
 * Copyright (c) 2026 Element Creations Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.threads.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.tokens.generated.CompoundIcons
import io.element.android.features.messages.impl.timeline.components.BlapThreadSummaryPill
import io.element.android.features.messages.impl.topbars.BlapThreadTopBarTitle
import io.element.android.libraries.designsystem.atomic.atoms.UnreadIndicatorAtom
import io.element.android.libraries.designsystem.atomic.molecules.IconTitleSubtitleMolecule
import io.element.android.libraries.designsystem.components.BigIcon
import io.element.android.libraries.designsystem.components.avatar.Avatar
import io.element.android.libraries.designsystem.components.avatar.AvatarData
import io.element.android.libraries.designsystem.components.avatar.AvatarSize
import io.element.android.libraries.designsystem.components.avatar.AvatarType
import io.element.android.libraries.designsystem.components.button.BackButton
import io.element.android.libraries.designsystem.preview.ElementPreview
import io.element.android.libraries.designsystem.preview.PreviewsDayNight
import io.element.android.libraries.designsystem.preview.USER_NAME_ALICE
import io.element.android.libraries.designsystem.theme.components.CircularProgressIndicator
import io.element.android.libraries.designsystem.theme.components.Icon
import io.element.android.libraries.designsystem.theme.components.Scaffold
import io.element.android.libraries.designsystem.theme.components.Text
import io.element.android.libraries.designsystem.theme.components.TopAppBar
import io.element.android.libraries.designsystem.utils.lazyColumnContentPadding
import io.element.android.libraries.designsystem.utils.scaffoldScrollableContentInsets
import io.element.android.libraries.matrix.api.core.ThreadId
import io.element.android.libraries.matrix.api.core.UserId
import io.element.android.libraries.matrix.api.core.asEventId
import io.element.android.libraries.matrix.api.room.threads.ThreadListItem
import io.element.android.libraries.matrix.api.room.threads.ThreadListItemEvent
import io.element.android.libraries.matrix.api.timeline.item.event.EventContent
import io.element.android.libraries.matrix.api.timeline.item.event.MessageContent
import io.element.android.libraries.matrix.api.timeline.item.event.ProfileDetails
import io.element.android.libraries.matrix.api.timeline.item.event.TextMessageType
import io.element.android.libraries.matrix.api.timeline.item.event.getAvatarUrl
import io.element.android.libraries.matrix.api.timeline.item.event.getDisambiguatedDisplayName
import io.element.android.libraries.ui.strings.CommonStrings
import kotlinx.coroutines.delay

@Composable
fun ThreadsListView(
    state: ThreadsListState,
    onThreadClick: (ThreadId) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    BlapThreadTopBarTitle(
                        title = stringResource(CommonStrings.common_threads),
                        roomName = state.roomName,
                        isRoomNamePlaceholder = false,
                        contentDescription = stringResource(CommonStrings.a11y_threads_in_room, state.roomName),
                    )
                },
                navigationIcon = {
                    BackButton(onBackClick)
                },
                windowInsets = scaffoldScrollableContentInsets,
            )
        }
    ) { padding ->
        val lazyListState = rememberLazyListState()
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding + lazyColumnContentPadding,
            state = lazyListState,
        ) {
            items(state.threads, key = { row -> row.item.threadId }) { row ->
                ThreadListItemRow(
                    threadItem = row,
                    onClick = onThreadClick,
                )
            }
        }

        // Blap: say so when the room has no threads, and show progress while the first page loads.
        if (state.threads.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 32.dp, vertical = 48.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator()
                } else {
                    IconTitleSubtitleMolecule(
                        title = stringResource(CommonStrings.blap_threads_empty_title),
                        subTitle = stringResource(CommonStrings.blap_threads_empty_subtitle),
                        iconStyle = BigIcon.Style.Default(CompoundIcons.Threads()),
                    )
                }
            }
        }

        ScrollHelper(lazyListState) {
            state.eventSink(ThreadsListEvent.Paginate)
        }
    }
}

@Composable
private fun ScrollHelper(
    listState: LazyListState,
    onPaginate: () -> Unit,
) {
    val updatedOnPaginate by rememberUpdatedState(onPaginate)
    val lastVisibleItemIndex by remember {
        derivedStateOf { listState.firstVisibleItemIndex + listState.layoutInfo.visibleItemsInfo.size - 1 }
    }
    val shouldPaginate by remember {
        derivedStateOf {
            val canLoadNewItems = listState.isScrollInProgress || listState.layoutInfo.totalItemsCount == 0
            canLoadNewItems && lastVisibleItemIndex >= listState.layoutInfo.totalItemsCount - 1
        }
    }
    LaunchedEffect(shouldPaginate, lastVisibleItemIndex) {
        if (shouldPaginate) {
            updatedOnPaginate()
            delay(400L)
        }
    }
}

// Blap: laid out like a room list row (no dividers), with the replies shown in the same pill as under a message in the timeline.
@Composable
private fun ThreadListItemRow(
    threadItem: ThreadListRowItem,
    onClick: (ThreadId) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clickable { onClick(threadItem.item.threadId) }
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        val rootEvent = threadItem.item.rootEvent
        val senderProfile = rootEvent.senderProfile
        Avatar(
            avatarData = AvatarData(
                id = rootEvent.senderId.value,
                name = senderProfile.getDisambiguatedDisplayName(rootEvent.senderId),
                url = senderProfile.getAvatarUrl(),
                size = AvatarSize.ThreadsListItem,
            ),
            avatarType = AvatarType.User,
            contentDescription = null,
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.fillMaxWidth()) {
            // TODO actually compute these values based on the thread state (not available yet)
            val hasMentions = false
            val hasUnreadNotifications = false

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    modifier = Modifier.weight(1f),
                    text = senderProfile.getDisambiguatedDisplayName(rootEvent.senderId),
                    style = ElementTheme.typography.fontBodyLgMedium,
                    color = ElementTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = threadItem.formattedTimestamp,
                    style = ElementTheme.typography.fontBodySmRegular,
                    color = if (hasUnreadNotifications || hasMentions) ElementTheme.colors.textActionAccent else ElementTheme.colors.textSecondary,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    modifier = Modifier.weight(1f),
                    text = threadItem.rootEventText.orEmpty(),
                    style = ElementTheme.typography.fontBodyMdRegular,
                    color = ElementTheme.colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (hasMentions) {
                    Icon(
                        modifier = Modifier.size(14.dp),
                        imageVector = CompoundIcons.Mention(),
                        contentDescription = null,
                        tint = ElementTheme.colors.textActionAccent,
                    )
                }

                if (hasUnreadNotifications) {
                    UnreadIndicatorAtom(
                        dotIndicatorSize = 14.dp,
                        count = 0,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            val latestEvent = threadItem.item.latestEvent
            BlapThreadSummaryPill(
                numberOfReplies = threadItem.item.numberOfReplies,
                latestSenderAvatar = latestEvent?.let {
                    AvatarData(
                        id = it.senderId.value,
                        name = it.senderProfile.getDisambiguatedDisplayName(it.senderId),
                        url = it.senderProfile.getAvatarUrl(),
                        size = AvatarSize.TimelineThreadLatestEventSender,
                    )
                },
                latestSenderName = latestEvent?.let { it.senderProfile.getDisambiguatedDisplayName(it.senderId) },
                latestEventText = threadItem.latestEventText.takeIf { latestEvent != null },
                onClick = null,
            )
        }
    }
}

@PreviewsDayNight
@Composable
internal fun ThreadsListViewPreview(@PreviewParameter(ThreadsListStatePreviewParam::class) state: ThreadsListState) {
    ElementPreview {
        ThreadsListView(
            state = state,
            onThreadClick = {},
            onBackClick = {},
        )
    }
}

@PreviewsDayNight
@Composable
internal fun ThreadListItemRowPreview() {
    ElementPreview {
        ThreadListItemRow(
            threadItem = aThreadListRowItem(),
            onClick = {},
        )
    }
}

fun aThreadListRowItem(
    threadId: ThreadId = ThreadId("\$a-thread-id"),
    rootEvent: ThreadListItemEvent = aThreadListItemEvent(threadId = threadId),
    latestEvent: ThreadListItemEvent? = aThreadListItemEvent(threadId = threadId),
    numberOfReplies: Long = 42,
    rootEventText: String? = "Hello world!",
    latestEventText: String? = "Hello again!",
    formattedTimestamp: String = "12:34",
) = ThreadListRowItem(
    item = aThreadListItem(
        threadId = threadId,
        rootEvent = rootEvent,
        latestEvent = latestEvent,
        numberOfReplies = numberOfReplies,
    ),
    rootEventText = rootEventText,
    latestEventText = latestEventText,
    formattedTimestamp = formattedTimestamp,
)

fun aThreadListItem(
    threadId: ThreadId = ThreadId("\$a-thread-id"),
    rootEvent: ThreadListItemEvent = aThreadListItemEvent(threadId = threadId),
    latestEvent: ThreadListItemEvent? = aThreadListItemEvent(threadId = threadId),
    numberOfReplies: Long = 42,
) = ThreadListItem(
    rootEvent = rootEvent,
    latestEvent = latestEvent,
    numberOfReplies = numberOfReplies,
)

fun aThreadListItemEvent(
    threadId: ThreadId = ThreadId("\$a-thread-id"),
    senderId: UserId = UserId("@a-user-id:server"),
    senderProfile: ProfileDetails = ProfileDetails.Ready(
        displayName = USER_NAME_ALICE,
        displayNameAmbiguous = false,
        avatarUrl = null,
        displayedStatus = null,
    ),
    isOwn: Boolean = false,
    content: EventContent = MessageContent(
        body = "Hello world!",
        inReplyTo = null,
        isEdited = false,
        threadInfo = null,
        type = TextMessageType("Hello world!", null),
    ),
    timestamp: Long = 0L,
) = ThreadListItemEvent(
    eventId = threadId.asEventId(),
    senderId = senderId,
    senderProfile = senderProfile,
    isOwn = isOwn,
    content = content,
    timestamp = timestamp,
)
