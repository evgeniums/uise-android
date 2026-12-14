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

package com.decfile.uise.image

/** The kind of an image file, read from its first bytes. */
internal enum class UiseImageFormat {
    Jpeg,
    Png,
    Gif,
    Webp,
    AnimatedWebp,
    Heif,
    Other,
    ;

    /** Whether the platform can decode a part of such a picture, which is what tiling needs. */
    fun tileable(sdk: Int): Boolean =
        when (this) {
            Jpeg, Png, Webp -> true
            Heif -> sdk >= 28
            Gif, AnimatedWebp, Other -> false
        }

    val animatable: Boolean get() = this == Gif || this == AnimatedWebp
}

/** How many bytes [uiseImageFormat] needs to tell the formats apart. */
internal const val UiseImageHeaderSize = 32

internal fun uiseImageFormat(header: ByteArray): UiseImageFormat =
    when {
        header.hasAt(0, 0xFF, 0xD8, 0xFF) -> UiseImageFormat.Jpeg
        header.hasAt(0, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A) -> UiseImageFormat.Png
        header.hasAscii(0, "GIF87a") || header.hasAscii(0, "GIF89a") -> UiseImageFormat.Gif
        header.hasAscii(0, "RIFF") && header.hasAscii(8, "WEBP") -> webp(header)
        header.hasAscii(4, "ftyp") -> isoMedia(header)
        else -> UiseImageFormat.Other
    }

private fun webp(header: ByteArray): UiseImageFormat {
    // An animated WebP has the extended header, with the animation bit in its first flag byte.
    val animated = header.hasAscii(12, "VP8X") && header.size > 20 && header[20].toInt() and 0x02 != 0
    return if (animated) UiseImageFormat.AnimatedWebp else UiseImageFormat.Webp
}

private fun isoMedia(header: ByteArray): UiseImageFormat {
    val heifBrands = listOf("heic", "heix", "mif1", "msf1", "heim", "heis", "hevc", "hevx")
    return if (heifBrands.any { header.hasAscii(8, it) }) UiseImageFormat.Heif else UiseImageFormat.Other
}

private fun ByteArray.hasAt(offset: Int, vararg bytes: Int): Boolean =
    size >= offset + bytes.size && bytes.indices.all { this[offset + it] == bytes[it].toByte() }

private fun ByteArray.hasAscii(offset: Int, text: String): Boolean =
    size >= offset + text.length && text.indices.all { this[offset + it] == text[it].code.toByte() }
