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

package com.decfile.uise.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VoiceHoldGestureTest {
    private fun gesture(rightToLeft: Boolean = false) =
        VoiceHoldGesture(lockDistance = 80f, cancelDistance = 120f, slop = 8f, rightToLeft = rightToLeft)

    @Test
    fun releaseInPlaceSends() {
        val gesture = gesture()
        assertNull(gesture.move(3f, -5f))
        assertEquals(VoiceHoldOutcome.Send, gesture.release())
    }

    @Test
    fun slidingTowardTheStartCancelsAtTheDistanceAndNotBefore() {
        val gesture = gesture()
        assertNull(gesture.move(-119f, 0f))
        assertEquals(VoiceHoldOutcome.Cancel, gesture.move(-120f, 0f))
    }

    @Test
    fun slidingUpLocksAtTheDistanceAndNotBefore() {
        val gesture = gesture()
        assertNull(gesture.move(0f, -79f))
        assertEquals(VoiceHoldOutcome.Lock, gesture.move(0f, -80f))
    }

    @Test
    fun releaseShortOfADistanceSends() {
        val gesture = gesture()
        gesture.move(-100f, 0f)
        assertEquals(VoiceHoldOutcome.Send, gesture.release())
    }

    @Test
    fun rightToLeftTheStartIsOnTheRight() {
        assertNull(gesture(rightToLeft = true).move(-200f, 0f))
        assertEquals(VoiceHoldOutcome.Cancel, gesture(rightToLeft = true).move(120f, 0f))
    }

    @Test
    fun movingTowardTheEndOrDownDoesNothing() {
        val gesture = gesture()
        assertNull(gesture.move(300f, 0f))
        assertNull(gesture.move(0f, 0f))
        assertNull(gesture.move(0f, 300f))
        assertEquals(0f, gesture.toCancel)
        assertEquals(0f, gesture.toLock)
    }

    @Test
    fun theFirstAxisHoldsUntilTheFingerComesBack() {
        val gesture = gesture()
        assertNull(gesture.move(-20f, 0f))
        // Far past the lock distance, but the gesture is a slide to cancel.
        assertNull(gesture.move(-60f, -200f))
        assertEquals(0f, gesture.toLock)
        assertEquals(0.5f, gesture.toCancel)
        assertNull(gesture.move(2f, -2f))
        assertEquals(VoiceHoldOutcome.Lock, gesture.move(0f, -90f))
    }

    @Test
    fun theProgressOfEachSlideIsReported() {
        val gesture = gesture()
        gesture.move(-30f, -5f)
        assertEquals(0.25f, gesture.toCancel)
        assertEquals(0f, gesture.toLock)
        gesture.move(0f, 0f)
        gesture.move(-5f, -60f)
        assertEquals(0f, gesture.toCancel)
        assertEquals(0.75f, gesture.toLock)
    }

    @Test
    fun aLostFingerLocks() {
        val gesture = gesture()
        gesture.move(-60f, 0f)
        assertEquals(VoiceHoldOutcome.Lock, gesture.lose())
    }

    @Test
    fun nothingFollowsAnOutcome() {
        val gesture = gesture()
        assertEquals(VoiceHoldOutcome.Cancel, gesture.move(-200f, 0f))
        assertNull(gesture.move(0f, -200f))
        assertNull(gesture.release())
        assertNull(gesture.lose())
    }

    @Test
    fun anAbandonedGestureSaysNothing() {
        val gesture = gesture()
        gesture.abandon()
        assertNull(gesture.move(-200f, 0f))
        assertNull(gesture.release())
        assertNull(gesture.lose())
    }
}
