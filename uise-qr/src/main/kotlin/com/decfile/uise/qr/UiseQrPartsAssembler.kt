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

/** What [UiseQrPartsAssembler.add] made of the bytes of one code. */
sealed interface UiseQrPartsResult {
    /** The bytes are not a part: take them as they are (an ordinary code). */
    data object NotAPart : UiseQrPartsResult

    /** A part with a damaged or impossible header: ignored. */
    data object Invalid : UiseQrPartsResult

    /** A part was taken, or was already there: [received] of [count] parts are collected. */
    data class Progress(val received: Int, val count: Int) : UiseQrPartsResult

    /** The last missing part came; [data] is the whole, and it was checked. It is not shown by `toString`: a secret. */
    class Complete(val data: ByteArray) : UiseQrPartsResult {
        override fun toString(): String = "Complete(${data.size} bytes)"
    }

    /** All parts are there but the whole does not match its length or CRC: dropped, a new collection starts. */
    data object Corrupted : UiseQrPartsResult
}

/**
 * Collects the parts of [UiseQrParts] that a scanner reads, in any order and any number of times.
 *
 * A part of another session (another showing, or another code) drops what was collected and starts again, so a user who
 * turns to a new code does not have to reset anything. Not thread safe. The same rules as `qrcode::PartsAssembler` of
 * uise-desktop.
 */
class UiseQrPartsAssembler {
    private var sessionId = 0
    private var count = 0
    private var totalLength = 0
    private var crc = 0
    private val parts = HashMap<Int, ByteArray>()

    /** Parts of the session in progress that are collected. */
    val received: Int get() = parts.size

    /** Parts of the session in progress, 0 when there is none. */
    val partCount: Int get() = count

    fun reset() {
        sessionId = 0
        count = 0
        totalLength = 0
        crc = 0
        parts.clear()
    }

    fun add(bytes: ByteArray): UiseQrPartsResult {
        if (!UiseQrParts.isPart(bytes)) return UiseQrPartsResult.NotAPart
        // The magic is there: from here a part that is not right is Invalid, not an ordinary code.
        if (bytes.size <= UiseQrParts.HEADER_SIZE) return UiseQrPartsResult.Invalid

        val session = bytes.int(4)
        val index = bytes[8].toInt() and 0xFF
        val total = bytes[9].toInt() and 0xFF
        val length = ((bytes[10].toInt() and 0xFF) shl 8) or (bytes[11].toInt() and 0xFF)
        val checksum = bytes.int(12)
        val payload = bytes.size - UiseQrParts.HEADER_SIZE

        if (total < 1 || index >= total || length < 1) return UiseQrPartsResult.Invalid

        // Every part but the last is a full slice: the slices of the others leave something for the last one, and
        // count slices cover the whole. The last one is only a rest, as short as one byte.
        if (index < total - 1) {
            if (payload.toLong() * (total - 1) >= length || payload.toLong() * total < length) {
                return UiseQrPartsResult.Invalid
            }
        } else if (payload > length) {
            return UiseQrPartsResult.Invalid
        }

        if (count == 0 || session != sessionId || total != count || length != totalLength || checksum != crc) {
            reset()
            sessionId = session
            count = total
            totalLength = length
            crc = checksum
        }

        // Every part but the last has the same length.
        if (index < total - 1 && parts.any { (key, part) -> key < total - 1 && part.size != payload }) {
            return UiseQrPartsResult.Invalid
        }
        if (index !in parts) parts[index] = bytes.copyOfRange(UiseQrParts.HEADER_SIZE, bytes.size)

        if (parts.size < count) return UiseQrPartsResult.Progress(parts.size, count)

        val whole = (0 until count).map { parts.getValue(it) }.fold(ByteArray(0)) { a, b -> a + b }
        val ok = whole.size == totalLength && CRC32().apply { update(whole) }.value.toInt() == crc
        reset()
        return if (ok) UiseQrPartsResult.Complete(whole) else UiseQrPartsResult.Corrupted
    }

    private fun ByteArray.int(offset: Int): Int =
        ((this[offset].toInt() and 0xFF) shl 24) or
            ((this[offset + 1].toInt() and 0xFF) shl 16) or
            ((this[offset + 2].toInt() and 0xFF) shl 8) or
            (this[offset + 3].toInt() and 0xFF)
}
