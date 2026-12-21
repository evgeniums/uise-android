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

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** How long the buzz lasts where the system has no ready-made click. */
private const val BUZZ_MILLIS = 30L

/**
 * The short vibration that says the microphone is now recording. It returns false where there is nothing to vibrate.
 *
 * It is asked for as media vibration: a short one with no usage named counts as touch feedback, which many users have
 * turned off.
 */
@Composable
internal fun rememberStartVibration(): () -> Boolean {
    val context = LocalContext.current
    return remember(context) {
        val vibrator = context.vibrator()
        // A vibration is never worth a failed recording.
        val vibrate = { vibrator != null && vibrator.hasVibrator() && runCatching { vibrator.buzz() }.isSuccess }
        vibrate
    }
}

@Suppress("DEPRECATION")
private fun Context.vibrator(): Vibrator? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

@Suppress("DEPRECATION")
private fun Vibrator.buzz() {
    val media = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build()
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
        vibrate(BUZZ_MILLIS, media)
        return
    }
    val effect =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
        } else {
            VibrationEffect.createOneShot(BUZZ_MILLIS, VibrationEffect.DEFAULT_AMPLITUDE)
        }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_MEDIA))
    } else {
        vibrate(effect, media)
    }
}
