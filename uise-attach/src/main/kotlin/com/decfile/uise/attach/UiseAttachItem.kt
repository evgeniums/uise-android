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

import android.content.ContentResolver
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.compose.runtime.Immutable
import androidx.exifinterface.media.ExifInterface
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The type of an item whose type nothing says. */
internal const val UiseUnknownMimeType = "application/octet-stream"

/**
 * One file that is about to be sent.
 *
 * @property uri where the content is read from
 * @property name the file name. It holds no path separator and is not `.` or `..`, so it is safe as the name of
 *   a file in a directory of the app
 * @property mimeType the type of the content, `application/octet-stream` when nothing says
 * @property size the length in bytes, or -1 when unknown
 * @property width the width of an image as it is shown (after its EXIF rotation), 0 for anything that is not an
 *   image or cannot be decoded
 * @property height the height, as [width]
 * @property key names the item in a list. It stays the same when the content is replaced by an edited copy.
 */
@Immutable
data class UiseAttachItem(
    val uri: Uri,
    val name: String,
    val mimeType: String,
    val size: Long,
    val width: Int = 0,
    val height: Int = 0,
    val key: String = uri.toString(),
)

/**
 * Reads what is known of the file at [uri], a `content:` or `file:` URI: the pickers use it, and so does a
 * caller for items that no picker produced, such as those shared by another app or pasted.
 *
 * A `file:` URI reads anything the app itself can read, its private files included: do not pass on one that
 * another app gave.
 *
 * Returns null when the content cannot be opened.
 */
suspend fun readUiseAttachItem(context: Context, uri: Uri): UiseAttachItem? =
    withContext(Dispatchers.IO) { readItem(context.contentResolver, uri) }

private fun readItem(resolver: ContentResolver, uri: Uri): UiseAttachItem? {
    if (uri.scheme != ContentResolver.SCHEME_CONTENT && uri.scheme != ContentResolver.SCHEME_FILE) return null
    // A provider is another app's code: whatever it throws means the content cannot be read.
    val length =
        runCatching {
                resolver.openAssetFileDescriptor(uri, "r")?.use { file ->
                    if (file.length >= 0) file.length else file.parcelFileDescriptor.statSize
                }
            }
            .getOrNull() ?: return null

    var displayName: String? = null
    var displaySize: Long? = null
    if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (!cursor.moveToFirst()) return@use
                    val nameColumn = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeColumn = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameColumn >= 0) displayName = cursor.getString(nameColumn)
                    if (sizeColumn >= 0 && !cursor.isNull(sizeColumn)) displaySize = cursor.getLong(sizeColumn)
                }
        }
    }

    val name = safeName(displayName) ?: safeName(uri.lastPathSegment?.substringAfterLast('/')) ?: "file"
    val mimeType =
        runCatching { resolver.getType(uri) }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(extensionOf(name))
            ?: UiseUnknownMimeType
    val size = displaySize?.takeIf { it >= 0 } ?: length.coerceAtLeast(-1L)
    val (width, height) = if (mimeType.startsWith("image/")) pixelSize(resolver, uri) else 0 to 0

    return UiseAttachItem(uri, name, mimeType.lowercase(Locale.ROOT), size, width, height)
}

/** The extension of a file name in lower case, empty when it has none. */
internal fun extensionOf(name: String): String = name.substringAfterLast('.', "").lowercase(Locale.ROOT)

/**
 * A name that another app gave, made safe to be the name of a file: without path separators and control
 * characters. Null when nothing usable is left.
 */
internal fun safeName(name: String?): String? =
    name
        ?.map { if (it == '/' || it == '\\' || it.isISOControl()) '_' else it }
        ?.joinToString("")
        ?.trim()
        ?.takeUnless { it.isEmpty() || it == "." || it == ".." }

/** The size of an image as it is shown, read from its header alone; zeros when it cannot be decoded. */
private fun pixelSize(resolver: ContentResolver, uri: Uri): Pair<Int, Int> =
    runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return 0 to 0
            val turned =
                runCatching {
                        resolver.openInputStream(uri)?.use { ExifInterface(it).rotationDegrees % 180 != 0 }
                    }
                    .getOrNull() == true
            if (turned) bounds.outHeight to bounds.outWidth else bounds.outWidth to bounds.outHeight
        }
        .getOrDefault(0 to 0)
