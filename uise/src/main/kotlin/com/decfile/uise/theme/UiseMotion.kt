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

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable

/**
 * Motion tokens of uise: durations (ms) and easing curves, following the Material 3 motion spec.
 *
 * When [enabled] is false (the user turned system animations off) every spec made by the helpers below
 * has zero duration, so components that use them respect the setting without extra code.
 */
@Immutable
data class UiseMotion(
    val durationShort: Int = 100,
    val durationMedium: Int = 250,
    val durationLong: Int = 400,
    val standard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f),
    val emphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f),
    val emphasizedAccelerate: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f),
    val enabled: Boolean = true,
) {
    /** Small changes: a state layer, a toggle. */
    fun <T> short(): TweenSpec<T> = spec(durationShort, standard)

    /** Most transitions: a component changing its content or size. */
    fun <T> medium(): TweenSpec<T> = spec(durationMedium, standard)

    /** Large or entering movements: a sheet, a screen. */
    fun <T> enter(): TweenSpec<T> = spec(durationLong, emphasizedDecelerate)

    /** Leaving movements. */
    fun <T> exit(): TweenSpec<T> = spec(durationMedium, emphasizedAccelerate)

    private fun <T> spec(durationMillis: Int, easing: Easing): TweenSpec<T> =
        tween(durationMillis = if (enabled) durationMillis else 0, easing = easing)
}
