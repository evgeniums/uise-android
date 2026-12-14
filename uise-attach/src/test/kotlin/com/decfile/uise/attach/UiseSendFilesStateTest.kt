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

package com.decfile.uise.attach

import android.net.Uri
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class UiseSendFilesStateTest {
    private fun item(id: Int, type: String = "application/pdf") =
        UiseAttachItem(Uri.parse("content://test/$id"), "$id.pdf", type, id.toLong())

    private fun state(vararg items: UiseAttachItem, limits: UiseSendLimits = UiseSendLimits(maxItems = 3)) =
        UiseSendFilesState(limits, UiseSendOptions(), TextFieldValue()).apply { add(items.toList()) }

    private fun UiseSendFilesState.names() = items.map { it.name }

    @Test
    fun anAdditionOverTheLimitIsRefusedWhole() {
        val state = state(item(1), item(2))

        val result = state.add(listOf(item(3), item(4)))

        assertEquals(UiseAddResult.TooMany(2), result)
        assertEquals(2, state.rejected)
        assertEquals(listOf("1.pdf", "2.pdf"), state.names())
    }

    @Test
    fun anAdditionUpToTheLimitIsTaken() {
        val state = state(item(1))

        assertEquals(UiseAddResult.Added(2), state.add(listOf(item(2), item(3))))
        assertNull(state.rejected)
        assertEquals(0, state.remaining)
    }

    @Test
    fun noLimitTakesEverything() {
        val state = state(limits = UiseSendLimits(maxItems = 0))

        assertEquals(UiseAddResult.Added(50), state.add((1..50).map { item(it) }))
    }

    @Test
    fun aListedUriIsNotAddedAgainAndDoesNotCount() {
        val state = state(item(1), item(2))

        assertEquals(UiseAddResult.Added(1), state.add(listOf(item(1), item(3), item(3))))
        assertEquals(listOf("1.pdf", "2.pdf", "3.pdf"), state.names())
    }

    @Test
    fun removeAndRename() {
        val state = state(item(1), item(2))

        state.remove(item(1).key)
        assertTrue(state.rename(item(2).key, "  summary.pdf "))

        assertEquals(listOf("summary.pdf"), state.names())
    }

    @Test
    fun aNameThatIsNoFileNameIsRefused() {
        val state = state(item(1))

        listOf("", "  ", "a/b", "a\\b", ".", "..", "a\nb").forEach { assertFalse(it, state.rename(item(1).key, it)) }
        assertEquals(listOf("1.pdf"), state.names())
    }

    @Test
    fun anEditedImageKeepsItsPlaceKeyAndName() {
        val state = state(item(1), item(2))
        val edited = UiseAttachItem(Uri.parse("content://test/edited"), "tmp.png", "image/png", 9, 5, 6)

        state.replaceImage(item(1).key, edited)

        assertEquals(edited.copy(name = "1.pdf", key = item(1).key), state.items[0])
        assertEquals(item(2), state.items[1])
    }

    @Test
    fun theOriginalOfAnEditedImageCanBeAddedAgain() {
        val state = state(item(1))
        state.replaceImage(item(1).key, UiseAttachItem(Uri.parse("content://test/edited"), "e", "image/png", 1))

        state.add(listOf(item(1)))

        assertEquals(2, state.items.map { it.key }.toSet().size)
    }

    @Test
    fun documentsAreNotShownAsPhotos() {
        val photo = item(1, "image/png").copy(width = 10, height = 10)
        val state = state(photo)

        assertTrue(state.shownAsPhoto(photo))
        state.options = state.options.copy(asDocuments = true)
        assertFalse(state.shownAsPhoto(photo))
    }

    @Test
    fun aCommentOverTheLimitIsCutBetweenCharacters() {
        val state = state(limits = UiseSendLimits(maxCommentLength = 4))

        state.comment = TextFieldValue("abcdef", TextRange(6))
        assertEquals("abcd", state.comment.text)
        assertEquals(TextRange(4), state.comment.selection)

        state.comment = TextFieldValue("abc😀")
        assertEquals("abc", state.comment.text)
    }

    @Test
    fun theSavedStateComesBackWhole() {
        val state = state(item(1), item(2, "image/png").copy(width = 3, height = 4))
        state.options = UiseSendOptions(fullQuality = true, asDocuments = true, groupItems = false, rememberChoice = true)
        state.comment = TextFieldValue("hello", TextRange(1, 3))
        state.add(listOf(item(3), item(4)))

        val saver = UiseSendFilesState.saver(state.limits)
        val saved = with(saver) { SaverScope { true }.save(state) }!!
        val restored = saver.restore(saved)!!

        assertEquals(state.items, restored.items)
        assertEquals(state.options, restored.options)
        assertEquals(state.comment.text, restored.comment.text)
        assertEquals(state.comment.selection, restored.comment.selection)
        assertEquals(2, restored.rejected)
    }
}
