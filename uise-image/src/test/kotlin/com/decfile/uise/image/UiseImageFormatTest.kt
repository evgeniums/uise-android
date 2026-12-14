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

import com.decfile.uise.sample.SampleImages
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiseImageFormatTest {
    private fun header(vararg parts: Any): ByteArray {
        val out = ByteArrayOutputStream()
        parts.forEach { part ->
            when (part) {
                is String -> out.write(part.toByteArray(Charsets.US_ASCII))
                is Int -> out.write(part)
                else -> error("$part")
            }
        }
        return out.toByteArray()
    }

    private fun webp(chunk: String, flags: Int) =
        header("RIFF", 1, 0, 0, 0, "WEBP", chunk, 10, 0, 0, 0, flags, 0, 0, 0)

    @Test
    fun formatsAreRecognized() {
        assertEquals(UiseImageFormat.Jpeg, uiseImageFormat(header(0xFF, 0xD8, 0xFF, 0xE0)))
        assertEquals(UiseImageFormat.Png, uiseImageFormat(header(0x89, "PNG", 13, 10, 26, 10)))
        assertEquals(UiseImageFormat.Gif, uiseImageFormat(header("GIF89a")))
        assertEquals(UiseImageFormat.Gif, uiseImageFormat(header("GIF87a")))
        assertEquals(UiseImageFormat.Webp, uiseImageFormat(webp("VP8 ", 0)))
        assertEquals(UiseImageFormat.Webp, uiseImageFormat(webp("VP8X", 0x10)))
        assertEquals(UiseImageFormat.AnimatedWebp, uiseImageFormat(webp("VP8X", 0x02)))
        assertEquals(UiseImageFormat.Heif, uiseImageFormat(header(0, 0, 0, 24, "ftypheic")))
        assertEquals(UiseImageFormat.Heif, uiseImageFormat(header(0, 0, 0, 24, "ftypmif1")))
    }

    @Test
    fun theSampleFilesAreRecognized() {
        val png = ByteArrayOutputStream()
        SampleImages.writeCheckerPng(png, 8, 8, 4, 0xFF0000, 0x0000FF)
        assertEquals(UiseImageFormat.Png, uiseImageFormat(png.toByteArray()))
        assertEquals(UiseImageFormat.Gif, uiseImageFormat(SampleImages.animatedGif(4, 4, listOf(1, 2))))
    }

    @Test
    fun otherAndTruncatedInputIsOther() {
        assertEquals(UiseImageFormat.Other, uiseImageFormat(ByteArray(0)))
        assertEquals(UiseImageFormat.Other, uiseImageFormat(header(0xFF, 0xD8)))
        assertEquals(UiseImageFormat.Other, uiseImageFormat(header("GIF8")))
        assertEquals(UiseImageFormat.Other, uiseImageFormat(header("RIFF", 1, 0, 0, 0, "WAVE")))
        assertEquals(UiseImageFormat.Other, uiseImageFormat(header("BM", 0, 0)))
        assertEquals(UiseImageFormat.Other, uiseImageFormat(header(0, 0, 0, 24, "ftypavif")))
        assertEquals(UiseImageFormat.Webp, uiseImageFormat(header("RIFF", 1, 0, 0, 0, "WEBPVP8X")))
    }

    @Test
    fun onlyStillPicturesThePlatformCanCutAreTiled() {
        assertTrue(UiseImageFormat.Jpeg.tileable(24))
        assertTrue(UiseImageFormat.Heif.tileable(28))
        assertFalse(UiseImageFormat.Heif.tileable(27))
        assertFalse(UiseImageFormat.Gif.tileable(34))
        assertFalse(UiseImageFormat.AnimatedWebp.tileable(34))
        assertFalse(UiseImageFormat.Other.tileable(34))
    }
}
