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

package com.decfile.uise.sample

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.OutputStream
import java.util.zip.CRC32
import java.util.zip.DeflaterOutputStream

/** Image files made in code, for tests and the catalog, so that no picture has to be committed. */
object SampleImages {
    /**
     * A picture in four quarters, each of one colour (0xRRGGBB): top left, top right, bottom left and bottom
     * right. Where it was cut or turned can be told from the colours.
     */
    fun quadrants(width: Int, height: Int, colors: List<Int> = QuadrantColors): Bitmap {
        require(colors.size == 4) { "One colour for each quarter" }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val halfWidth = width / 2f
        val halfHeight = height / 2f
        colors.forEachIndexed { index, color ->
            val left = (index % 2) * halfWidth
            val top = (index / 2) * halfHeight
            val paint = Paint().apply { this.color = color or 0xFF000000.toInt() }
            canvas.drawRect(left, top, left + halfWidth, top + halfHeight, paint)
        }
        return bitmap
    }

    /** Red, green, blue and yellow. */
    val QuadrantColors = listOf(0xD02020, 0x20A040, 0x2050D0, 0xE0C020)

    /**
     * A PNG checkerboard of [block] pixel squares in [first] and [second] (0xRRGGBB). It is written row by row,
     * so that a picture far too large to hold in memory can be made.
     */
    fun writeCheckerPng(out: OutputStream, width: Int, height: Int, block: Int, first: Int, second: Int) {
        // Two rows are enough: one that starts with the first colour and one that starts with the second.
        val rows =
            Array(2) { start ->
                ByteArray(1 + width * 3).also { row ->
                    for (x in 0 until width) {
                        val color = if ((x / block + start) % 2 == 0) first else second
                        row[1 + x * 3] = (color shr 16).toByte()
                        row[2 + x * 3] = (color shr 8).toByte()
                        row[3 + x * 3] = color.toByte()
                    }
                }
            }
        val compressed = ByteArrayOutputStream()
        DeflaterOutputStream(compressed).use { deflate ->
            for (y in 0 until height) deflate.write(rows[y / block % 2])
        }
        val header = ByteArrayOutputStream()
        DataOutputStream(header).apply {
            writeInt(width)
            writeInt(height)
            write(byteArrayOf(8, 2, 0, 0, 0)) // 8 bits, RGB
        }
        val data = DataOutputStream(out)
        data.write(byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte(), 13, 10, 26, 10))
        chunk(data, "IHDR", header.toByteArray())
        chunk(data, "IDAT", compressed.toByteArray())
        chunk(data, "IEND", ByteArray(0))
        data.flush()
    }

    private fun chunk(out: DataOutputStream, type: String, data: ByteArray) {
        val name = type.toByteArray(Charsets.US_ASCII)
        val crc = CRC32().apply {
            update(name)
            update(data)
        }
        out.writeInt(data.size)
        out.write(name)
        out.write(data)
        out.writeInt(crc.value.toInt())
    }

    /** An animated GIF whose frames are each of one colour (0xRRGGBB), [delayMillis] apart, looping. */
    fun animatedGif(width: Int, height: Int, colors: List<Int>, delayMillis: Int = 200): ByteArray {
        require(colors.size in 1..4) { "The palette holds four colours" }
        val out = ByteArrayOutputStream()
        out.write("GIF89a".toByteArray(Charsets.US_ASCII))
        out.writeShortLe(width)
        out.writeShortLe(height)
        out.write(byteArrayOf(0xF1.toByte(), 0, 0)) // A global palette of four colours.
        repeat(4) { index ->
            val color = colors.getOrElse(index) { 0 }
            out.write(color shr 16 and 0xFF)
            out.write(color shr 8 and 0xFF)
            out.write(color and 0xFF)
        }
        out.write(byteArrayOf(0x21, 0xFF.toByte(), 11))
        out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
        out.write(byteArrayOf(3, 1, 0, 0, 0))
        colors.indices.forEach { frame ->
            out.write(byteArrayOf(0x21, 0xF9.toByte(), 4, 0))
            out.writeShortLe(delayMillis / 10)
            out.write(byteArrayOf(0, 0, 0x2C, 0, 0, 0, 0))
            out.writeShortLe(width)
            out.writeShortLe(height)
            out.write(0)
            out.write(2) // LZW minimum code size.
            val data = lzwOfOneColor(width * height, frame)
            data.toList().chunked(255).forEach { block ->
                out.write(block.size)
                out.write(block.toByteArray())
            }
            out.write(0)
        }
        out.write(0x3B)
        return out.toByteArray()
    }

    /**
     * [count] pixels of the palette entry [index] as LZW data without compression: a clear code before every
     * second pixel keeps every code three bits long.
     */
    private fun lzwOfOneColor(count: Int, index: Int): ByteArray {
        val clear = 4
        val end = 5
        val out = ByteArrayOutputStream()
        var bits = 0
        var length = 0
        fun put(code: Int) {
            bits = bits or (code shl length)
            length += 3
            while (length >= 8) {
                out.write(bits and 0xFF)
                bits = bits ushr 8
                length -= 8
            }
        }
        for (pixel in 0 until count) {
            if (pixel % 2 == 0) put(clear)
            put(index)
        }
        put(end)
        if (length > 0) out.write(bits and 0xFF)
        return out.toByteArray()
    }

    private fun ByteArrayOutputStream.writeShortLe(value: Int) {
        write(value and 0xFF)
        write(value shr 8 and 0xFF)
    }
}
