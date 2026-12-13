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

import io.nayuki.qrcodegen.DataTooLongException
import io.nayuki.qrcodegen.QrCode

/** Error correction level: how much of a code may be damaged and still be read. More of it leaves less room. */
enum class UiseQrEcc {
    Low,
    Medium,
    Quartile,
    High,
}

/** How much fits into one QR code. */
object UiseQrLimits {
    /** The most bytes of a code with the default level, [UiseQrEcc.Medium]. */
    const val MAX_BYTES = 2331

    /** The byte-mode capacity of the largest symbol (version 40) at [ecc]. */
    fun maxBytes(ecc: UiseQrEcc): Int =
        when (ecc) {
            UiseQrEcc.Low -> 2953
            UiseQrEcc.Medium -> MAX_BYTES
            UiseQrEcc.Quartile -> 1663
            UiseQrEcc.High -> 1273
        }
}

/** The modules of a QR code, without the quiet zone. */
class UiseQrMatrix internal constructor(private val code: QrCode) {
    /** Modules per side: 21 for version 1 up to 177 for version 40. */
    val size: Int get() = code.size

    val version: Int get() = code.version

    /** Whether the module at column [x], row [y] is dark. False outside the code. */
    operator fun get(x: Int, y: Int): Boolean = code.getModule(x, y)
}

sealed interface UiseQrEncodeResult {
    class Success(val matrix: UiseQrMatrix) : UiseQrEncodeResult

    /** The data is [size] bytes, more than the [limit] of the requested level. */
    data class TooLong(val size: Int, val limit: Int) : UiseQrEncodeResult
}

/**
 * Encodes [data] in byte mode, without a character set declaration. Never throws: data over
 * [UiseQrLimits.maxBytes] gives [UiseQrEncodeResult.TooLong]. When the code has room to spare at its size,
 * the error correction is raised above [ecc].
 */
fun uiseQrEncode(data: ByteArray, ecc: UiseQrEcc = UiseQrEcc.Medium): UiseQrEncodeResult {
    val limit = UiseQrLimits.maxBytes(ecc)
    val tooLong = UiseQrEncodeResult.TooLong(data.size, limit)
    if (data.size > limit) return tooLong

    // The check above should make the exception unreachable; it guards against a wrong number in UiseQrLimits.
    return try {
        UiseQrEncodeResult.Success(UiseQrMatrix(QrCode.encodeBinary(data, ecc.toLibrary())))
    } catch (_: DataTooLongException) {
        tooLong
    }
}

/** [uiseQrEncode] of the UTF-8 bytes of [text]. */
fun uiseQrEncode(text: String, ecc: UiseQrEcc = UiseQrEcc.Medium): UiseQrEncodeResult =
    uiseQrEncode(text.encodeToByteArray(), ecc)

private fun UiseQrEcc.toLibrary(): QrCode.Ecc =
    when (this) {
        UiseQrEcc.Low -> QrCode.Ecc.LOW
        UiseQrEcc.Medium -> QrCode.Ecc.MEDIUM
        UiseQrEcc.Quartile -> QrCode.Ecc.QUARTILE
        UiseQrEcc.High -> QrCode.Ecc.HIGH
    }
