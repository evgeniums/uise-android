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

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** On the JVM the native library cannot load: the default decoder must still read, with ZXing Java. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class UiseZxingCppQrDecoderTest {
    @Test
    fun withoutTheNativeLibraryJavaReads() {
        val data = ByteArray(300) { it.toByte() }
        val matrix = (uiseQrEncode(data) as UiseQrEncodeResult.Success).matrix
        val found = UiseZxingCppQrDecoder.decode(matrix.toBitmap(modulePx = 4).toUiseQrImage())
        assertFalse(UiseZxingCppQrDecoder.isNative)
        assertNotNull(found)
        assertArrayEquals(data, found!!.result.bytes)
    }
}
