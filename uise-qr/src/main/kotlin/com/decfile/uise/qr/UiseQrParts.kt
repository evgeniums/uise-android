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

import java.util.zip.CRC32

/**
 * Data that does not scan as one QR code, cut into several small ones.
 *
 * A dense code (version 30 and more) has modules of one or two camera pixels on a webcam and cannot be read. The same
 * bytes in 4 to 8 small codes, shown in turn, can. The shower cycles the codes with no back channel; the reader takes
 * them in any order, any number of times, and checks the whole with a CRC-32.
 *
 * One code ("part") is a header and a slice of the data, in the byte mode of a QR code. All numbers are big-endian:
 *
 * ```
 * offset  size  field
 * 0       4     magic "UQP1" (0x55 0x51 0x50 0x31)
 * 4       4     id of the session: random, the same in every part of one showing
 * 8       1     index of the part, from 0
 * 9       1     count of the parts, 1 to 255
 * 10      2     length of the whole data, 1 to 65535
 * 12      4     CRC-32 (IEEE 802.3, java.util.zip.CRC32) of the whole data
 * 16      ...   the slice: every part but the last has the same length, the last has the rest
 * ```
 *
 * The readers are [UiseQrPartsAssembler] and `qrcode::PartsAssembler` of uise-desktop (`qrcodeparts.hpp`). Change all
 * together, and the test vector of `UiseQrPartsTest` and of `testqrcodeparts.cpp` with them.
 */
object UiseQrParts {
    const val HEADER_SIZE = 16
    const val MAX_PARTS = 255
    const val MAX_DATA_SIZE = 0xFFFF

    /** The slice of one part: a part of about 380 bytes is a code of version 15 or 16, which a webcam reads. */
    const val DEFAULT_PAYLOAD_SIZE = 360

    internal val MAGIC = byteArrayOf(0x55, 0x51, 0x50, 0x31)

    /** Whether [bytes] start like a part. If not, they are an ordinary code: take them as they are. */
    fun isPart(bytes: ByteArray): Boolean =
        bytes.size >= MAGIC.size && MAGIC.indices.all { bytes[it] == MAGIC[it] }

    /**
     * Cuts [data] into parts of at most [payloadSize] bytes of data each.
     *
     * @return the parts in the order of their indexes; null when [data] is empty or longer than [MAX_DATA_SIZE], when
     *   [payloadSize] is not positive, or when more than [MAX_PARTS] parts would be needed.
     */
    fun split(data: ByteArray, sessionId: Int, payloadSize: Int = DEFAULT_PAYLOAD_SIZE): List<ByteArray>? {
        if (data.isEmpty() || data.size > MAX_DATA_SIZE || payloadSize <= 0) return null
        val count = (data.size + payloadSize - 1) / payloadSize
        if (count > MAX_PARTS) return null

        val crc = CRC32().apply { update(data) }.value.toInt()
        return List(count) { index ->
            val from = index * payloadSize
            val to = minOf(from + payloadSize, data.size)
            ByteArray(HEADER_SIZE + to - from).also { part ->
                MAGIC.copyInto(part, 0)
                part.putInt(4, sessionId)
                part[8] = index.toByte()
                part[9] = count.toByte()
                part[10] = (data.size shr 8).toByte()
                part[11] = data.size.toByte()
                part.putInt(12, crc)
                data.copyInto(part, HEADER_SIZE, from, to)
            }
        }
    }

    private fun ByteArray.putInt(offset: Int, value: Int) {
        this[offset] = (value ushr 24).toByte()
        this[offset + 1] = (value ushr 16).toByte()
        this[offset + 2] = (value ushr 8).toByte()
        this[offset + 3] = value.toByte()
    }
}
