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

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.emoji2.text.EmojiCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The catalog of what the system can draw, and whether EmojiCompat had loaded when it was made. */
@Volatile private var systemCatalog: Pair<Boolean, UiseEmojiCatalog>? = null

private fun cachedSystemCatalog(compatLoaded: Boolean) = systemCatalog?.takeIf { it.first == compatLoaded }?.second

private suspend fun loadSystemCatalog(context: Context, compatLoaded: Boolean): UiseEmojiCatalog =
    cachedSystemCatalog(compatLoaded)
        ?: withContext(Dispatchers.Default) {
            UiseEmojiCatalog.loadNow(context)
                .filtered(UiseSystemEmojiAvailability())
                .also { systemCatalog = compatLoaded to it }
        }

/** True from the moment the EmojiCompat of the app is ready; false for an app without it. */
@Composable
private fun rememberEmojiCompatLoaded(): Boolean {
    var loaded by remember { mutableStateOf(loadedEmojiCompat() != null) }
    DisposableEffect(Unit) {
        val callback =
            object : EmojiCompat.InitCallback() {
                override fun onInitialized() {
                    loaded = true
                }
            }
        val compat = if (!loaded && EmojiCompat.isConfigured()) EmojiCompat.get() else null
        compat?.registerInitCallback(callback)
        onDispose { compat?.unregisterInitCallback(callback) }
    }
    return loaded
}

/**
 * The emoji that can be shown, or null while they are being read, which happens once per process.
 *
 * @param availability null for what the system can draw. Another one must be the same object over recompositions,
 * or the catalog is filtered again each time.
 */
@Composable
fun rememberUiseEmojiCatalog(availability: UiseEmojiAvailability? = null): UiseEmojiCatalog? {
    val context = LocalContext.current.applicationContext
    val compatLoaded = rememberEmojiCompatLoaded()
    val initial = if (availability == null) cachedSystemCatalog(compatLoaded) else null
    val catalog by
        produceState(initial, context, availability, compatLoaded) {
            value =
                if (availability == null) {
                    loadSystemCatalog(context, compatLoaded)
                } else {
                    withContext(Dispatchers.Default) { UiseEmojiCatalog.loadNow(context).filtered(availability) }
                }
        }
    return catalog
}
