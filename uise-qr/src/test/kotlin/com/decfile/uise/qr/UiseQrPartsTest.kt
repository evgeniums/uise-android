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

package com.decfile.uise.qr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UiseQrPartsTest {
    private fun sample(size: Int) = ByteArray(size) { (it * 31 + 7).toByte() }

    private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }

    @Test
    fun theVectorIsTheOneOfTheDesktopReader() {
        // the same bytes are pinned by testqrcodeparts.cpp (uise-desktop); both are made with Python's struct and zlib
        val data = sample(10)
        assertEquals("0726456483a2c1e0ff1e", data.hex())

        val parts = UiseQrParts.split(data, 0x01020304, 4)!!
        assertEquals(
            listOf(
                "55515031010203040003000a72c21f0b07264564",
                "55515031010203040103000a72c21f0b83a2c1e0",
                "55515031010203040203000a72c21f0bff1e",
            ),
            parts.map { it.hex() },
        )
    }

    @Test
    fun theCrcOfTheStandardCheckStringIsTheOneOfZlib() {
        val part = UiseQrParts.split("123456789".encodeToByteArray(), 1, 100)!!.single()
        assertEquals("cbf43926", part.copyOfRange(12, 16).hex())
    }

    @Test
    fun theLimits() {
        assertNull(UiseQrParts.split(ByteArray(0), 1))
        assertNull(UiseQrParts.split(sample(10), 1, 0))
        assertNull(UiseQrParts.split(sample(10), 1, -3))
        assertNull(UiseQrParts.split(sample(UiseQrParts.MAX_DATA_SIZE + 1), 1, UiseQrParts.MAX_DATA_SIZE))
        // 256 slices of one byte do not fit the count of one byte
        assertNull(UiseQrParts.split(sample(256), 1, 1))
        assertEquals(255, UiseQrParts.split(sample(255), 1, 1)!!.size)
    }

    @Test
    fun aLongestPairingCodeIsSevenSmallCodes() {
        val parts = UiseQrParts.split(sample(UiseQrLimits.MAX_BYTES), 7)!!
        assertEquals(7, parts.size)
        for (part in parts) {
            assertTrue(part.size <= UiseQrParts.HEADER_SIZE + UiseQrParts.DEFAULT_PAYLOAD_SIZE)
            val encoded = uiseQrEncode(part)
            assertTrue(encoded is UiseQrEncodeResult.Success)
            // the point of the parts: a code of at most version 17 (85 modules), not 177
            assertTrue("version ${(encoded as UiseQrEncodeResult.Success).matrix.version}", encoded.matrix.version <= 17)
        }
    }

    @Test
    fun theSlicesPutTogetherAreTheData() {
        for (size in listOf(1, 2, 359, 360, 361, 719, 720, 721, 2331)) {
            val data = sample(size)
            val parts = UiseQrParts.split(data, 99)!!
            val joined = parts.map { it.copyOfRange(UiseQrParts.HEADER_SIZE, it.size) }.fold(ByteArray(0)) { a, b -> a + b }
            assertTrue("$size", data.contentEquals(joined))
            // every part but the last has the same length
            assertTrue("$size", parts.dropLast(1).all { it.size == parts.first().size })
            assertEquals("$size", parts.size, parts.first()[9].toInt() and 0xFF)
        }
    }

    @Test
    fun partsOfOneSessionShareTheirHeaderApartFromTheIndex() {
        val parts = UiseQrParts.split(sample(1000), 0x7EADBEEF)!!
        assertNotNull(parts)
        for (part in parts) {
            assertEquals(parts.first().copyOfRange(0, 8).hex(), part.copyOfRange(0, 8).hex())
            assertEquals(parts.first().copyOfRange(9, 16).hex(), part.copyOfRange(9, 16).hex())
        }
        assertEquals(listOf(0, 1, 2), parts.map { it[8].toInt() })
    }
}
