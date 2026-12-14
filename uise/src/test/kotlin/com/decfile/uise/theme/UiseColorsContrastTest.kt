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

package com.decfile.uise.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.decfile.uise.components.waveformBarColors
import org.junit.Assert.assertTrue
import org.junit.Test

/** The default palettes must stay readable: WCAG AA for text (4.5:1), and 3:1 for the outline. */
class UiseColorsContrastTest {
    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        val lighter = maxOf(la, lb)
        val darker = minOf(la, lb)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun textPairs(c: UiseColors): List<Triple<String, Color, Color>> =
        listOf(
            Triple("primary", c.primary, c.onPrimary),
            Triple("primaryContainer", c.primaryContainer, c.onPrimaryContainer),
            Triple("secondary", c.secondary, c.onSecondary),
            Triple("secondaryContainer", c.secondaryContainer, c.onSecondaryContainer),
            Triple("tertiary", c.tertiary, c.onTertiary),
            Triple("tertiaryContainer", c.tertiaryContainer, c.onTertiaryContainer),
            Triple("error", c.error, c.onError),
            Triple("errorContainer", c.errorContainer, c.onErrorContainer),
            Triple("background", c.background, c.onBackground),
            Triple("surface", c.surface, c.onSurface),
            Triple("surfaceVariant", c.surfaceVariant, c.onSurfaceVariant),
            Triple("surfaceContainerHighest", c.surfaceContainerHighest, c.onSurface),
            Triple("inverseSurface", c.inverseSurface, c.inverseOnSurface),
            Triple("success", c.success, c.onSuccess),
            Triple("successContainer", c.successContainer, c.onSuccessContainer),
            Triple("warning", c.warning, c.onWarning),
            Triple("warningContainer", c.warningContainer, c.onWarningContainer),
        )

    private fun check(label: String, c: UiseColors) {
        textPairs(c).forEach { (name, background, foreground) ->
            val ratio = contrast(background, foreground)
            assertTrue("$label $name: contrast $ratio < 4.5", ratio >= 4.5)
        }
        c.avatarPalette.forEachIndexed { i, background ->
            val ratio = contrast(background, c.onAvatar)
            assertTrue("$label avatar[$i]: contrast $ratio < 4.5", ratio >= 4.5)
        }
        val outline = contrast(c.outline, c.surface)
        assertTrue("$label outline: contrast $outline < 3", outline >= 3.0)
    }

    /**
     * Every text colour of a message on every surface it can be on. A tinted block is a reply, a forward comment
     * or a button: the time row can lie on it too. Selected bubbles take the tint of own ones.
     */
    private fun checkBubbles(label: String, c: UiseColors) {
        val failures = mutableListOf<String>()

        fun need(surface: String, background: Color, role: String, foreground: Color, minimum: Double = 4.5) {
            val ratio = contrast(background, foreground)
            if (ratio < minimum) failures += "$role on $surface: %.2f < $minimum".format(ratio)
        }

        fun message(surface: String, background: Color, received: Boolean, own: Boolean) {
            need(surface, background, "onBubble", c.onBubble)
            need(surface, background, "onBubbleVariant", c.onBubbleVariant)
            need(surface, background, "bubbleAccent", c.bubbleAccent)
            need(surface, background, "link", c.link)
            need(surface, background, "mention", c.mention)
            need(surface, background, "error", c.error)
            if (received) need(surface, background, "bubbleTimeIncoming", c.bubbleTimeIncoming)
            if (own) {
                need(surface, background, "bubbleTimeOutgoing", c.bubbleTimeOutgoing)
                // The ticks are a shape, not text.
                need(surface, background, "statusRead", c.statusRead, 3.0)
            }
        }

        fun senders(surface: String, background: Color) =
            c.senderPalette.forEachIndexed { i, sender -> need(surface, background, "sender[$i]", sender) }

        message("a received bubble", c.bubbleIncoming, received = true, own = false)
        message("an own bubble", c.bubbleOutgoing, received = false, own = true)
        message("a selected bubble", c.bubbleSelected, received = true, own = true)
        message("a tinted block, received", c.bubbleTint.compositeOver(c.bubbleIncoming), received = true, own = false)
        val tintedOwn = c.bubbleTintOutgoing.compositeOver(c.bubbleOutgoing)
        message("a tinted block, own", tintedOwn, received = false, own = true)
        val tintedSelected = c.bubbleTintOutgoing.compositeOver(c.bubbleSelected)
        message("a tinted block, selected", tintedSelected, received = true, own = true)
        // A sender is named in a received bubble, and above emoji or an image that have none.
        senders("a received bubble", c.bubbleIncoming)
        senders("a selected bubble", c.bubbleSelected)
        senders("the chat background", c.chatBackground)
        need("a pill", c.chatPill.compositeOver(c.chatBackground), "onBubbleVariant", c.onBubbleVariant)

        assertTrue("$label: ${failures.joinToString("; ")}", failures.isEmpty())
    }

    /**
     * The bars of a waveform that have not been played are a shape that must be seen (3:1), on the surface, on a card
     * and on a message bubble, and must differ from the played ones.
     */
    private fun checkWaveform(label: String, c: UiseColors) {
        val failures = mutableListOf<String>()
        val places =
            listOf(
                Triple("surface", c.surface, c.primary),
                Triple("a card", c.surfaceContainer, c.primary),
                Triple("a received bubble", c.bubbleIncoming, c.bubbleAccent),
                Triple("an own bubble", c.bubbleOutgoing, c.bubbleAccent),
            )
        places.forEach { (name, background, heard) ->
            val unheard = waveformBarColors(heard, background).unheard
            val seen = contrast(background, unheard)
            if (seen < 3.0) failures += "unheard on $name: %.2f < 3".format(seen)
            val apart = contrast(heard, unheard)
            if (apart < 1.3) failures += "heard against unheard on $name: %.2f < 1.3".format(apart)
        }
        assertTrue("$label: ${failures.joinToString("; ")}", failures.isEmpty())
    }

    @Test
    fun lightWaveformIsVisible() = checkWaveform("light", lightUiseColors())

    @Test
    fun darkWaveformIsVisible() = checkWaveform("dark", darkUiseColors())

    @Test
    fun lightPaletteIsReadable() = check("light", lightUiseColors())

    @Test
    fun darkPaletteIsReadable() = check("dark", darkUiseColors())

    @Test
    fun lightBubblesAreReadable() = checkBubbles("light", lightUiseColors())

    @Test
    fun darkBubblesAreReadable() = checkBubbles("dark", darkUiseColors())

    @Test
    fun lightAndDarkSelectTheMatchingMaterialScheme() {
        assertTrue(lightUiseColors().isLight)
        assertTrue(!darkUiseColors().isLight)
        assertTrue(lightUiseColors().toMaterial().background == lightUiseColors().background)
        assertTrue(darkUiseColors().toMaterial().background == darkUiseColors().background)
    }
}
