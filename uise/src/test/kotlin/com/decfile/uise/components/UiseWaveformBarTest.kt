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

package com.decfile.uise.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.theme.UiseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h720dp-xxhdpi")
class UiseWaveformBarTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val seeks = mutableListOf<Float>()
    private val finished = mutableListOf<Float>()
    private val crops = mutableListOf<UiseCropRange>()
    private var crop by mutableStateOf<UiseCropRange?>(null)
    private var progress by mutableFloatStateOf(0f)

    private val values = List(100) { (it * 37) % 256 }

    @Composable
    private fun Bar(
        style: UiseWaveformStyle,
        seekable: Boolean,
        minimumCrop: Float,
    ) {
        UiseWaveformBar(
            waveform = values,
            progress = progress,
            modifier = Modifier.width(200.dp),
            style = style,
            onSeek = if (seekable) ({ seeks += it }) else null,
            onSeekFinished = if (seekable) ({ finished += it }) else null,
            crop = crop,
            minimumCrop = minimumCrop,
            onCropChange = {
                crops += it
                crop = it
            },
        )
    }

    private fun show(
        style: UiseWaveformStyle = UiseWaveformStyle.Bars,
        seekable: Boolean = true,
        range: UiseCropRange? = null,
        minimumCrop: Float = 0.1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
    ): SemanticsNodeInteraction {
        crop = range
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                UiseTheme { Bar(style, seekable, minimumCrop) }
            }
        }
        return composeRule.onNodeWithContentDescription("Waveform")
    }

    /** A press at [from], a move to [to] in steps and a release; both as fractions of the width. */
    private fun SemanticsNodeInteraction.drag(
        from: Float,
        to: Float,
    ) = performTouchInput {
        down(Offset(width * from, height / 2f))
        for (step in 1..10) moveTo(Offset(width * (from + (to - from) * step / 10), height / 2f))
        up()
    }

    private fun SemanticsNodeInteraction.tap(at: Float) =
        performTouchInput {
            down(Offset(width * at, height / 2f))
            up()
        }

    @Test
    fun aBarThatTakesTouchesIsTallEnoughToHit() {
        show().assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun aTapSeeksWhereItLands() {
        show().tap(0.25f)
        composeRule.runOnIdle {
            assertEquals(1, finished.size)
            assertEquals(0.25f, finished.single(), 0.01f)
            assertEquals(finished, seeks)
        }
    }

    @Test
    fun aLongPressDoesNotSeek() {
        show().performTouchInput {
            down(center)
            advanceEventTime(2_000)
            up()
        }

        composeRule.runOnIdle {
            assertEquals(emptyList<Float>(), seeks)
            assertEquals(emptyList<Float>(), finished)
        }
    }

    @Test
    fun aDragSeeksAsItGoesAndFinishesOnce() {
        show().drag(0.2f, 0.7f)
        composeRule.runOnIdle {
            assertTrue("live seeks: $seeks", seeks.size > 3)
            assertEquals(1, finished.size)
            assertEquals(0.7f, finished.single(), 0.01f)
        }
    }

    @Test
    fun theLineStyleSeeksTheSameWay() {
        show(UiseWaveformStyle.Line).drag(0.5f, 0.9f)
        composeRule.runOnIdle { assertEquals(0.9f, finished.single(), 0.01f) }
    }

    @Test
    fun aVerticalDragIsLeftToTheList() {
        composeRule.setContent {
            UiseTheme {
                Column(Modifier.height(100.dp).verticalScroll(rememberScrollState())) {
                    Bar(UiseWaveformStyle.Bars, seekable = true, minimumCrop = 0.1f)
                    repeat(10) { Bar(UiseWaveformStyle.Line, seekable = false, minimumCrop = 0.1f) }
                }
            }
        }
        composeRule.onAllNodesWithContentDescription("Waveform")[0].performTouchInput {
            down(center)
            for (step in 1..10) moveTo(Offset(center.x, center.y - step * 20f))
            up()
        }
        composeRule.runOnIdle {
            assertTrue("seeks: $seeks", seeks.isEmpty() && finished.isEmpty())
        }
    }

    @Test
    fun withoutCallbacksATouchDoesNothing() {
        show(seekable = false).tap(0.5f)
        composeRule.runOnIdle { assertTrue(finished.isEmpty()) }
    }

    @Test
    fun rightToLeftIsMirrored() {
        show(direction = LayoutDirection.Rtl).tap(0.25f)
        composeRule.runOnIdle { assertEquals(0.75f, finished.single(), 0.01f) }
    }

    @Test
    fun theStartHandleCutsTheStart() {
        show(range = UiseCropRange.Full).drag(0.02f, 0.42f)
        composeRule.runOnIdle {
            assertEquals(0.4f, crop!!.start, 0.02f)
            assertEquals(1f, crop!!.end, 0.001f)
            assertTrue("a handle does not seek: $seeks", seeks.isEmpty() && finished.isEmpty())
        }
    }

    @Test
    fun theHandlesStopAtTheSmallestCrop() {
        show(range = UiseCropRange(0f, 0.6f), minimumCrop = 0.2f).drag(0.02f, 0.95f)
        composeRule.runOnIdle {
            assertEquals(0.4f, crop!!.start, 0.001f)
            assertEquals(0.6f, crop!!.end, 0.001f)
        }
    }

    @Test
    fun theEndHandleCannotPassTheStart() {
        show(range = UiseCropRange(0.4f, 1f), minimumCrop = 0.1f).drag(0.98f, 0f)
        composeRule.runOnIdle {
            assertEquals(0.4f, crop!!.start, 0.001f)
            assertEquals(0.5f, crop!!.end, 0.001f)
        }
    }

    @Test
    fun rightToLeftTheStartHandleIsOnTheRight() {
        show(range = UiseCropRange.Full, direction = LayoutDirection.Rtl).drag(0.98f, 0.58f)
        composeRule.runOnIdle {
            assertEquals(0.4f, crop!!.start, 0.02f)
            assertEquals(1f, crop!!.end, 0.001f)
        }
    }

    @Test
    fun seekingBetweenTheHandlesStaysInTheCrop() {
        show(range = UiseCropRange(0.2f, 0.8f)).drag(0.5f, 1f)
        composeRule.runOnIdle { assertEquals(0.8f, finished.single(), 0.001f) }
    }

    @Test
    fun theCallersProgressIsNotFollowedWhileDragging() {
        val bar = show()
        bar.performTouchInput {
            down(Offset(width * 0.2f, height / 2f))
            moveTo(Offset(width * 0.5f, height / 2f))
        }
        progress = 0.9f
        composeRule.waitForIdle()
        assertEquals(0.5f, bar.shown(), 0.02f)
        bar.performTouchInput { up() }
        composeRule.waitForIdle()
        assertEquals(0.9f, bar.shown(), 0.001f)
    }

    @Test
    fun aScreenReaderCanSeekAndCut() {
        show(range = UiseCropRange.Full)
            .performSemanticsAction(SemanticsActions.SetProgress) { it(0.3f) }
        composeRule
            .onNodeWithContentDescription("Start of the recording")
            .performSemanticsAction(SemanticsActions.SetProgress) { it(0.25f) }
        composeRule
            .onNodeWithContentDescription("End of the recording")
            .performSemanticsAction(SemanticsActions.SetProgress) { it(0.1f) }
        composeRule.runOnIdle {
            assertEquals(0.3f, finished.single(), 0.001f)
            assertEquals(0.25f, crop!!.start, 0.001f)
            // Pushed below the start, the end stops the smallest crop after it.
            assertEquals(0.35f, crop!!.end, 0.001f)
        }
    }

    private fun SemanticsNodeInteraction.shown() =
        fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo].current
}
