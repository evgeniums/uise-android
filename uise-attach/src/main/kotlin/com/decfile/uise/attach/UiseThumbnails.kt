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

import android.app.ActivityManager
import android.content.Context
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.decfile.uise.image.UiseImageContent
import com.decfile.uise.image.uiseDecodeBounded
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** Where the previews of the send screen come from. */
internal interface UiseThumbnails {
    /** The preview of [item] with no side over [maxSide] pixels, if it is at hand. */
    fun cached(item: UiseAttachItem, maxSide: Int): ImageBitmap?

    /** The same, decoded if it has to be. Null when the content cannot be decoded. */
    suspend fun load(item: UiseAttachItem, maxSide: Int): ImageBitmap?
}

/** Replaces the decoding of previews: for galleries and tests, which have no files. */
internal val LocalUiseThumbnails = staticCompositionLocalOf<UiseThumbnails?> { null }

private const val CacheShare = 8
private const val CacheLimit = 32 * 1024 * 1024
private const val DecodesAtOnce = 2

/** Decodes previews, a few at a time, and keeps the recent ones for as long as the screen is shown. */
internal class UiseDecodedThumbnails(private val context: Context) : UiseThumbnails {
    private val cache =
        object : LruCache<String, ImageBitmap>(cacheBytes(context)) {
            override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
        }
    private val permits = Semaphore(DecodesAtOnce)

    private fun cacheKey(item: UiseAttachItem, maxSide: Int) = "$maxSide ${item.uri}"

    override fun cached(item: UiseAttachItem, maxSide: Int): ImageBitmap? = cache.get(cacheKey(item, maxSide))

    override suspend fun load(item: UiseAttachItem, maxSide: Int): ImageBitmap? =
        permits.withPermit {
            cached(item, maxSide)
                ?: try {
                    uiseDecodeBounded(context, UiseImageContent.Uri(item.uri), maxSide)
                        .asImageBitmap()
                        .also { cache.put(cacheKey(item, maxSide), it) }
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    null
                } catch (_: OutOfMemoryError) {
                    null
                }
        }

    private fun cacheBytes(context: Context): Int {
        val megabytes = context.getSystemService(ActivityManager::class.java)?.memoryClass ?: 64
        return (megabytes.toLong() * 1024 * 1024 / CacheShare).coerceAtMost(CacheLimit.toLong()).toInt()
    }
}

/** The preview of [item], null until there is one. */
@Composable
internal fun rememberThumbnail(thumbnails: UiseThumbnails, item: UiseAttachItem, maxSide: Int): ImageBitmap? {
    var bitmap by remember(thumbnails, item.uri, maxSide) { mutableStateOf(thumbnails.cached(item, maxSide)) }
    LaunchedEffect(thumbnails, item.uri, maxSide) {
        if (bitmap == null) bitmap = thumbnails.load(item, maxSide)
    }
    return bitmap
}
