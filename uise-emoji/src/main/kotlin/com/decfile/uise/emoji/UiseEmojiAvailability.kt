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

import android.graphics.Paint
import androidx.core.graphics.PaintCompat
import androidx.emoji2.text.EmojiCompat

/** Whether an emoji can be shown. A picker leaves out what cannot. */
fun interface UiseEmojiAvailability {
    fun canDraw(text: String): Boolean
}

/** The EmojiCompat of the app when it has one that is ready, else null. */
internal fun loadedEmojiCompat(): EmojiCompat? =
    if (EmojiCompat.isConfigured()) {
        EmojiCompat.get().takeIf { it.loadState == EmojiCompat.LOAD_STATE_SUCCEEDED }
    } else {
        null
    }

/**
 * What the device can draw: an emoji of the system font, or one that EmojiCompat adds to it. Compose uses
 * EmojiCompat for its texts when the app has set it up.
 *
 * Not safe for use from several threads.
 */
class UiseSystemEmojiAvailability : UiseEmojiAvailability {
    private val paint = Paint()
    private val compat = loadedEmojiCompat()

    override fun canDraw(text: String): Boolean =
        PaintCompat.hasGlyph(paint, text) ||
            compat?.getEmojiMatch(text, Int.MAX_VALUE) == EmojiCompat.EMOJI_SUPPORTED
}
