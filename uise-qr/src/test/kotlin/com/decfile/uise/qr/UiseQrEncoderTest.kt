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
import org.junit.Assert.assertTrue
import org.junit.Test

class UiseQrEncoderTest {
    private fun bytes(size: Int) = ByteArray(size) { (it * 31 + 7).toByte() }

    @Test
    fun theLimitsAreTheCapacitiesOfVersion40() {
        assertEquals(2331, UiseQrLimits.MAX_BYTES)
        assertEquals(listOf(2953, 2331, 1663, 1273), UiseQrEcc.entries.map(UiseQrLimits::maxBytes))
    }

    @Test
    fun theLimitFitsAndOneByteMoreDoesNot() {
        for (ecc in UiseQrEcc.entries) {
            val limit = UiseQrLimits.maxBytes(ecc)

            val atLimit = uiseQrEncode(bytes(limit), ecc)
            assertTrue("$ecc", atLimit is UiseQrEncodeResult.Success)
            assertEquals("$ecc", 40, (atLimit as UiseQrEncodeResult.Success).matrix.version)
            assertEquals(177, atLimit.matrix.size)

            assertEquals(UiseQrEncodeResult.TooLong(limit + 1, limit), uiseQrEncode(bytes(limit + 1), ecc))
        }
    }

    @Test
    fun theDefaultLevelIsMedium() {
        assertTrue(uiseQrEncode(bytes(2331)) is UiseQrEncodeResult.Success)
        assertEquals(UiseQrEncodeResult.TooLong(2332, 2331), uiseQrEncode(bytes(2332)))
    }

    @Test
    fun noLengthThrows() {
        for (size in 0..3000 step 7) uiseQrEncode(bytes(size))
        uiseQrEncode(ByteArray(100_000))
    }

    @Test
    fun aStringIsMeasuredInUtf8Bytes() {
        // 1200 characters, 2400 bytes.
        assertEquals(UiseQrEncodeResult.TooLong(2400, 2331), uiseQrEncode("ж".repeat(1200)))
        assertTrue(uiseQrEncode("ж".repeat(1165)) is UiseQrEncodeResult.Success)
    }

    @Test
    fun moreCorrectionNeedsALargerCode() {
        val versions =
            UiseQrEcc.entries.map { (uiseQrEncode(bytes(500), it) as UiseQrEncodeResult.Success).matrix.version }
        assertEquals(versions.sorted(), versions)
        assertTrue(versions.first() < versions.last())
    }
}
