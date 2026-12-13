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

package com.decfile.uise.markdown

private const val MAX_LARGE_EMOJI = 3
private const val TEXT_SELECTOR = 0xFE0E
private const val EMOJI_SELECTOR = 0xFE0F

/**
 * The emoji of [text] if it is one line of one to three emoji and white space, otherwise an empty list. Every
 * emoji is returned in the form that is drawn as emoji. Joined emoji (families and the like), skin tones,
 * flags and keycaps are sequences of code points and do not count.
 */
internal fun uiseLargeEmoji(text: String): List<String> {
    val line = text.trim(::isBlank)
    val found = mutableListOf<String>()
    var index = 0
    while (index < line.length) {
        val codePoint = line.codePointAt(index)
        index += Character.charCount(codePoint)
        if (codePoint <= 0xFFFF && isBlank(codePoint.toChar())) {
            if (isLineEnd(codePoint.toChar())) return emptyList()
            continue
        }
        if (!isEmoji(codePoint) || found.size == MAX_LARGE_EMOJI) return emptyList()
        if (index < line.length && line[index].code.let { it == TEXT_SELECTOR || it == EMOJI_SELECTOR }) index++
        found += presentation(codePoint)
    }
    return found
}

private fun isBlank(c: Char) = Character.isWhitespace(c) || Character.isSpaceChar(c)

private fun isLineEnd(c: Char) = c == '\n' || c == '\r' || c == '\u2028' || c == '\u2029'

private fun isEmoji(codePoint: Int): Boolean {
    val ranges = UiseEmojiTable.ranges
    var low = 0
    var high = ranges.size / 2 - 1
    while (low <= high) {
        val middle = (low + high) / 2
        when {
            codePoint < ranges[middle * 2] -> high = middle - 1
            codePoint > ranges[middle * 2 + 1] -> low = middle + 1
            else -> return true
        }
    }
    return false
}

private fun presentation(codePoint: Int): String {
    val emoji = String(Character.toChars(codePoint))
    return if (UiseEmojiTable.needsSelector.binarySearch(codePoint) >= 0) emoji + '\uFE0F' else emoji
}
