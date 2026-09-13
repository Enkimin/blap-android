/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.blapsearch

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.tokens.generated.CompoundIcons
import io.element.android.libraries.designsystem.components.button.BackButton
import io.element.android.libraries.designsystem.theme.components.CircularProgressIndicator
import io.element.android.libraries.designsystem.theme.components.FilledTextField
import io.element.android.libraries.designsystem.theme.components.Icon
import io.element.android.libraries.designsystem.theme.components.IconButton
import io.element.android.libraries.designsystem.theme.components.Scaffold
import io.element.android.libraries.designsystem.theme.components.Text
import io.element.android.libraries.designsystem.theme.components.TopAppBar
import io.element.android.libraries.matrix.api.core.EventId
import io.element.android.libraries.ui.strings.CommonStrings

/**
 * Blap: Discord-style in-chat search overlay — query field, Text / Images / Links
 * tabs, results scoped to the current room; tapping a result jumps the timeline.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BlapRoomSearchView(
    state: BlapRoomSearchState,
    onResultClick: (EventId) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = state.isActive) {
        state.eventSink(BlapRoomSearchEvent.Toggle)
    }
    AnimatedVisibility(
        visible = state.isActive,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        BackButton(onClick = { state.eventSink(BlapRoomSearchEvent.Toggle) })
                    },
                    title = {
                        val focusRequester = remember { FocusRequester() }
                        FilledTextField(
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                            state = state.query,
                            lineLimits = TextFieldLineLimits.SingleLine,
                            placeholder = { Text(text = stringResource(CommonStrings.action_search)) },
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                disabledIndicatorColor = Color.Transparent,
                                errorIndicatorColor = Color.Transparent,
                            ),
                            trailingIcon = if (state.query.text.isNotEmpty()) {
                                @Composable {
                                    IconButton(onClick = { state.eventSink(BlapRoomSearchEvent.ClearQuery) }) {
                                        Icon(
                                            imageVector = CompoundIcons.Close(),
                                            contentDescription = stringResource(CommonStrings.a11y_clear_search_field),
                                        )
                                    }
                                }
                            } else {
                                null
                            },
                        )
                        LaunchedEffect(Unit) {
                            focusRequester.requestFocus()
                        }
                    },
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .background(ElementTheme.colors.bgCanvasDefault),
            ) {
                TabRow(selectedTabIndex = state.selectedTab.ordinal) {
                    BlapRoomSearchTab.entries.forEach { tab ->
                        Tab(
                            selected = state.selectedTab == tab,
                            onClick = { state.eventSink(BlapRoomSearchEvent.SelectTab(tab)) },
                            text = {
                                Text(
                                    text = when (tab) {
                                        BlapRoomSearchTab.Text -> stringResource(CommonStrings.blap_room_search_tab_text)
                                        BlapRoomSearchTab.Images -> stringResource(CommonStrings.blap_room_search_tab_images)
                                        BlapRoomSearchTab.Links -> stringResource(CommonStrings.blap_room_search_tab_links)
                                    },
                                )
                            },
                        )
                    }
                }
                if (state.results.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (state.query.text.isBlank()) {
                                stringResource(CommonStrings.blap_room_search_hint)
                            } else {
                                stringResource(CommonStrings.blap_room_search_no_results)
                            },
                            style = ElementTheme.typography.fontBodyMdRegular,
                            color = ElementTheme.colors.textSecondary,
                        )
                    }
                } else if (state.selectedTab == BlapRoomSearchTab.Images) {
                    // Discord-style media grid: previews only, no names.
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 96.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        gridItems(
                            items = state.results,
                            contentType = { "blap_media_cell" },
                        ) { result ->
                            BlapMediaGridCell(
                                item = result,
                                onClick = { onResultClick(result.eventId) },
                            )
                        }
                        if (state.canPaginate) {
                            item(
                                span = { GridItemSpan(maxLineSpan) },
                                contentType = "blap_room_search_paginate",
                            ) {
                                LaunchedEffect(Unit) {
                                    state.eventSink(BlapRoomSearchEvent.Paginate)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(
                            items = state.results,
                            contentType = { "blap_room_search_result" },
                        ) { result ->
                            BlapRoomSearchResultRow(
                                item = result,
                                onClick = { onResultClick(result.eventId) },
                            )
                        }
                        if (state.canPaginate) {
                            item(contentType = "blap_room_search_paginate") {
                                LaunchedEffect(Unit) {
                                    state.eventSink(BlapRoomSearchEvent.Paginate)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BlapMediaGridCell(
    item: BlapRoomSearchResultItem,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .background(ElementTheme.colors.bgSubtleSecondary)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (item.thumbnail != null) {
            AsyncImage(
                model = item.thumbnail,
                contentDescription = item.body,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            // No thumbnail available (e.g. a video without one) — placeholder.
            Icon(
                imageVector = CompoundIcons.Image(),
                contentDescription = item.body,
                tint = ElementTheme.colors.iconSecondary,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun BlapRoomSearchResultRow(
    item: BlapRoomSearchResultItem,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (item.isMedia) {
                Icon(
                    imageVector = CompoundIcons.Image(),
                    contentDescription = null,
                    tint = ElementTheme.colors.iconSecondary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = item.senderName,
                style = ElementTheme.typography.fontBodyMdMedium,
                color = ElementTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = item.timestamp,
                style = ElementTheme.typography.fontBodySmRegular,
                color = ElementTheme.colors.textSecondary,
            )
        }
        Text(
            text = item.body,
            style = ElementTheme.typography.fontBodyMdRegular,
            color = ElementTheme.colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
