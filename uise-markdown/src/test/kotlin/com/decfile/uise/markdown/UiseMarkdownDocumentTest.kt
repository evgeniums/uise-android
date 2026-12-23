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

import org.junit.Assert.assertEquals
import org.junit.Test

/** A markdown file is read as a document, not as a chat message. */
class UiseMarkdownDocumentTest {
    private fun paragraph(source: String, hard: Boolean) =
        (uiseParseMarkdown(source, options = UiseMarkdownOptions(hardLineBreaks = hard)).blocks.single()
            as UiseMarkdownBlock.Paragraph).content.text

    @Test
    fun aSingleNewLineIsASpaceInADocumentAndABreakInAChat() {
        assertEquals("one\ntwo", paragraph("one\ntwo", hard = true))
        assertEquals("one two", paragraph("one\ntwo", hard = false))
    }

    @Test
    fun aHardBreakStaysOneInBoth() {
        assertEquals("one\ntwo", paragraph("one\\\ntwo", hard = false))
        assertEquals("one\ntwo", paragraph("one  \ntwo", hard = false))
    }
}
