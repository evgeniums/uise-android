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

import kotlin.math.abs

/** How a held press on the microphone button ends. */
internal enum class VoiceHoldOutcome { Send, Lock, Cancel }

/**
 * The gesture of a finger holding the microphone button: slide toward the start edge to cancel, slide up to lock,
 * release in place to send. Lock and cancel take effect when the finger crosses their distance.
 *
 * Distances are in pixels, measured from where the finger went down. The first move past [slop] picks an axis, and
 * only that one counts until the finger comes back within the slop, so that a slide to cancel that drifts upward does
 * not lock. After an outcome every further call returns null.
 */
internal class VoiceHoldGesture(
    private val lockDistance: Float,
    private val cancelDistance: Float,
    private val slop: Float,
    private val rightToLeft: Boolean,
) {
    private enum class Axis { TowardCancel, TowardLock }

    private var axis: Axis? = null

    /** An outcome was reached, or the gesture was abandoned. */
    var finished = false
        private set

    /** 0..1, how far the slide to cancel has come. */
    var toCancel = 0f
        private set

    /** 0..1, how far the slide to lock has come. */
    var toLock = 0f
        private set

    /** The finger is at [dx], [dy] from where it went down. Returns the outcome when this move crosses a distance. */
    fun move(
        dx: Float,
        dy: Float,
    ): VoiceHoldOutcome? {
        if (finished) return null
        if (abs(dx) <= slop && abs(dy) <= slop) {
            axis = null
        } else if (axis == null) {
            axis = if (abs(dx) > abs(dy)) Axis.TowardCancel else Axis.TowardLock
        }
        val towardStart = if (rightToLeft) dx else -dx
        val up = -dy
        toCancel = if (axis == Axis.TowardCancel) (towardStart / cancelDistance).coerceIn(0f, 1f) else 0f
        toLock = if (axis == Axis.TowardLock) (up / lockDistance).coerceIn(0f, 1f) else 0f
        return when {
            axis == Axis.TowardCancel && towardStart >= cancelDistance -> finish(VoiceHoldOutcome.Cancel)
            axis == Axis.TowardLock && up >= lockDistance -> finish(VoiceHoldOutcome.Lock)
            else -> null
        }
    }

    /** The finger was lifted. */
    fun release(): VoiceHoldOutcome? = if (finished) null else finish(VoiceHoldOutcome.Send)

    /**
     * The finger was lost: a system gesture, the notification shade, another screen. Nothing is settled on the user's
     * behalf; recording goes on, locked.
     */
    fun lose(): VoiceHoldOutcome? = if (finished) null else finish(VoiceHoldOutcome.Lock)

    /** The recording ended or was locked by other means: the finger has nothing more to say. */
    fun abandon() {
        finished = true
    }

    private fun finish(outcome: VoiceHoldOutcome): VoiceHoldOutcome {
        finished = true
        return outcome
    }
}
