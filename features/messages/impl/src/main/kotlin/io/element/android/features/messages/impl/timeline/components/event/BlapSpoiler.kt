/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.timeline.components.event

import android.text.Spannable
import android.text.SpannableString
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.URLSpan
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import io.element.android.compound.theme.ElementTheme
import io.element.android.wysiwyg.link.Link

/**
 * Blap: MSC2010 spoiler support. The timeline item factory rewrites sanitized
 * `span[data-mx-spoiler]` elements into links with this scheme, so the wysiwyg renderer emits
 * tappable spans for them. [rememberBlapSpoilerText] then obscures those ranges until tapped.
 */
const val BLAP_SPOILER_URL_PREFIX = "blapspoiler://"

class BlapSpoilerText internal constructor(
    val text: CharSequence,
    private val toggle: (Link) -> Boolean,
) {
    /** Wraps a link click listener, consuming taps on spoiler pseudo-links to toggle reveal. */
    fun interceptLinkClick(onLinkClick: (Link) -> Unit): (Link) -> Unit = { link ->
        if (!toggle(link)) onLinkClick(link)
    }

    /** Wraps a link long click listener, swallowing long presses on spoiler pseudo-links. */
    fun interceptLinkLongClick(onLinkLongClick: (Link) -> Unit): (Link) -> Unit = { link ->
        if (!link.url.startsWith(BLAP_SPOILER_URL_PREFIX)) onLinkLongClick(link)
    }
}

/**
 * Obscures spoiler ranges in [text] until revealed by a tap. [key] must be stable across
 * recompositions of the same event content (the resolved [text] instance is not), so the
 * revealed state survives recomposition but resets when the item leaves composition.
 */
@Composable
fun rememberBlapSpoilerText(key: Any?, text: CharSequence): BlapSpoilerText {
    var revealed by remember(key) { mutableStateOf(emptySet<String>()) }
    val spoilerSpans = (text as? Spanned)
        ?.getSpans(0, text.length, URLSpan::class.java)
        ?.filter { it.url.orEmpty().startsWith(BLAP_SPOILER_URL_PREFIX) }
        .orEmpty()
    val hiddenColor = ElementTheme.colors.textSecondary.toArgb()
    val revealedBg = ElementTheme.colors.bgSubtleSecondary.toArgb()
    val display = if (spoilerSpans.isEmpty()) {
        text
    } else {
        SpannableString(text).apply {
            for (span in spoilerSpans) {
                val start = getSpanStart(span)
                val end = getSpanEnd(span)
                if (start == -1 || end == -1 || start >= end) continue
                if (span.url in revealed) {
                    setSpan(BackgroundColorSpan(revealedBg), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                } else {
                    // Same color for text and background = illegible block until tapped.
                    setSpan(BackgroundColorSpan(hiddenColor), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                    setSpan(ForegroundColorSpan(hiddenColor), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
        }
    }
    return BlapSpoilerText(display) { link ->
        if (link.url.startsWith(BLAP_SPOILER_URL_PREFIX)) {
            revealed = if (link.url in revealed) revealed - link.url else revealed + link.url
            true
        } else {
            false
        }
    }
}
