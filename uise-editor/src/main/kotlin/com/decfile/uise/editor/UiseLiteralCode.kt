/*
 * Copyright 2026 Evgeny Sidorov (decfile.com)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.decfile.uise.editor

/**
 * Inline code typed as backticks, from [start] (the first opening backtick) to [end] (after the last closing one);
 * [ticks] is the length of both runs of backticks. Offsets count from the start of the line, or, from
 * [uiseLiteralCodeOf], of the whole text.
 */
internal class UiseLiteralCode(val start: Int, val end: Int, val ticks: Int)

/**
 * The inline code typed as backticks on one [line], by the rule of CommonMark kept to one line: a run of N backticks
 * opens it, the next run of exactly N closes it, and between them there is more than spaces. A run that nothing closes
 * is text, as a lone fence is. Desktop `literalCodeSpans`.
 */
internal fun uiseLiteralCodeSpans(line: String): List<UiseLiteralCode> {
    val found = ArrayList<UiseLiteralCode>()
    var i = 0
    while (i < line.length) {
        if (line[i] != '`') {
            i++
            continue
        }
        var n = 0
        while (i + n < line.length && line[i + n] == '`') n++

        var close = -1
        var j = i + n
        while (j < line.length) {
            if (line[j] != '`') {
                j++
                continue
            }
            var m = 0
            while (j + m < line.length && line[j + m] == '`') m++
            if (m == n) {
                close = j
                break
            }
            j += m
        }
        if (close < 0) {
            // Nothing closes this run; a shorter one later on the line may still open a span of its own.
            i += n
            continue
        }
        if (line.substring(i + n, close).isBlank()) {
            // Nothing between the backticks, or spaces: not a span, and the closing run may open the next.
            i = close
            continue
        }
        found += UiseLiteralCode(i, close + n, n)
        i = close + n
    }
    return found
}

/** Whether a line of this kind holds text that is read as markdown (a kept table and a divider do not). */
private fun readsInline(kind: UiseLineKind): Boolean = kind != UiseLineKind.Raw && kind != UiseLineKind.Divider

/**
 * The inline code of [rich] typed as backticks, in offsets of its text. Not in a block of code or on its fences, not on
 * a line kept as it is, and not where the text is already code, a link or a mention: there the backticks are text.
 */
internal fun uiseLiteralCodeOf(
    rich: UiseRichText,
    roles: List<UiseFenceRole> = uiseFenceRoles(rich),
): List<UiseLiteralCode> {
    if ('`' !in rich.text) return emptyList()
    val found = ArrayList<UiseLiteralCode>()
    var start = 0
    for ((index, line) in rich.text.split('\n').withIndex()) {
        if (roles[index] == UiseFenceRole.None && readsInline(rich.lines[index].kind) && '`' in line) {
            for (code in uiseLiteralCodeSpans(line)) {
                val from = start + code.start
                val to = start + code.end
                val taken =
                    rich.spans.any { span ->
                        (span.style == UiseRichStyle.Code || span.style is UiseRichStyle.Link || span.style is UiseRichStyle.Mention) &&
                            span.start < to &&
                            from < span.end
                    }
                if (!taken) found += UiseLiteralCode(from, to, code.ticks)
            }
        }
        start += line.length + 1
    }
    return found
}

/**
 * [rich] with the inline code typed as backticks made code: the backticks are taken out and the text between them has
 * the [UiseRichStyle.Code] style, so that it is written as a span of code instead of with escaped backticks. The
 * other spans move with the text they are on. Desktop `convertLiteralCodeSpansForExport`.
 */
internal fun withLiteralCodeSpans(
    rich: UiseRichText,
    roles: List<UiseFenceRole> = uiseFenceRoles(rich),
): UiseRichText {
    val literal = uiseLiteralCodeOf(rich, roles)
    if (literal.isEmpty()) return rich

    // The text that goes, as ranges in order.
    val removed = ArrayList<IntRange>()
    for (code in literal) {
        removed += code.start until code.start + code.ticks
        removed += code.end - code.ticks until code.end
    }

    fun mapped(offset: Int): Int {
        var shift = 0
        for (range in removed) {
            if (offset >= range.last + 1) {
                shift += range.last + 1 - range.first
            } else if (offset > range.first) {
                shift += offset - range.first
            }
        }
        return offset - shift
    }

    val text = StringBuilder()
    var at = 0
    for (range in removed) {
        text.append(rich.text, at, range.first)
        at = range.last + 1
    }
    text.append(rich.text, at, rich.text.length)

    val spans =
        rich.spans.map { UiseRichSpan(it.style, mapped(it.start), mapped(it.end)) }.filter { it.start < it.end } +
            literal.map { UiseRichSpan(UiseRichStyle.Code, mapped(it.start + it.ticks), mapped(it.end - it.ticks)) }
    return UiseRichText(text.toString(), spans, rich.lines)
}
