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

package com.decfile.uise.emoji

/** The punctuation that is not a part of a word, as in "flag: france". */
private val EDGE_PUNCTUATION = charArrayOf(':', ',', '.', '!', '?', '(', ')', '“', '”', '"', '\'', '’')

/** The lower-case words of a text, without the punctuation around them. */
internal fun uiseEmojiWords(text: String): List<String> =
    text
        .lowercase()
        .split(' ', '\n', '\t', '\u00A0')
        .map { it.trim { char -> char in EDGE_PUNCTUATION } }
        .filter { it.isNotEmpty() }
