/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.messagecomposer

import io.element.android.libraries.textcomposer.model.Message
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import org.jsoup.select.NodeVisitor

/**
 * Blap: Discord-style `||spoiler||` syntax for outgoing messages (MSC2010). Neither the rich
 * text editor nor the Rust markdown parser knows the syntax, so matches are rewritten into
 * `<span data-mx-spoiler>` in the formatted body at send time. The plain-text body keeps the
 * `||…||` markers as a readable fallback.
 */
private val SPOILER_PATTERN = Regex("""\|\|(.+?)\|\|""", RegexOption.DOT_MATCHES_ALL)

fun Message.blapApplySpoilerSyntax(): Message {
    if (!SPOILER_PATTERN.containsMatchIn(markdown)) return this
    return if (html != null) {
        val document = Jsoup.parseBodyFragment(html.orEmpty())
        var changed = false
        val textNodes = mutableListOf<TextNode>()
        document.body().traverse(object : NodeVisitor {
            override fun head(node: Node, depth: Int) {
                if (node is TextNode && !node.isInsideCode()) {
                    textNodes.add(node)
                }
            }

            override fun tail(node: Node, depth: Int) = Unit
        })
        for (textNode in textNodes) {
            val text = textNode.wholeText
            if (!SPOILER_PATTERN.containsMatchIn(text)) continue
            changed = true
            var consumedUpTo = 0
            val replacements = mutableListOf<Node>()
            for (match in SPOILER_PATTERN.findAll(text)) {
                if (match.range.first > consumedUpTo) {
                    replacements.add(TextNode(text.substring(consumedUpTo, match.range.first)))
                }
                replacements.add(
                    Element("span").apply {
                        attr("data-mx-spoiler", "")
                        appendText(match.groupValues[1])
                    }
                )
                consumedUpTo = match.range.last + 1
            }
            if (consumedUpTo < text.length) {
                replacements.add(TextNode(text.substring(consumedUpTo)))
            }
            replacements.forEach { textNode.before(it) }
            textNode.remove()
        }
        if (changed) copy(html = document.body().html()) else this
    } else {
        // Plain-text composer: there is no formatted body, so build one. Other markdown syntax
        // in the message will render literally in clients preferring the formatted body —
        // acceptable for the rare spoiler + markdown combination.
        val escaped = markdown
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
        val formatted = SPOILER_PATTERN
            .replace(escaped) { match -> "<span data-mx-spoiler>${match.groupValues[1]}</span>" }
            .replace("\n", "<br/>")
        copy(html = formatted)
    }
}

private fun TextNode.isInsideCode(): Boolean {
    return generateSequence<Node>(parent()) { it.parent() }
        .filterIsInstance<Element>()
        .any { it.tagName() == "code" || it.tagName() == "pre" }
}
