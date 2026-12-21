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

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiseQrPartsAssemblerTest {
    private fun sample(size: Int) = ByteArray(size) { (it * 31 + 7).toByte() }

    private fun hex(text: String) = text.chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    private fun complete(result: UiseQrPartsResult) = (result as UiseQrPartsResult.Complete).data

    @Test
    fun theVectorOfTheDesktopIsRead() {
        val parts =
            listOf(
                "55515031010203040003000a72c21f0b07264564",
                "55515031010203040103000a72c21f0b83a2c1e0",
                "55515031010203040203000a72c21f0bff1e",
            ).map(::hex)
        val assembler = UiseQrPartsAssembler()
        assertEquals(UiseQrPartsResult.Progress(1, 3), assembler.add(parts[2]))
        assertEquals(UiseQrPartsResult.Progress(2, 3), assembler.add(parts[0]))
        assertTrue(sample(10).contentEquals(complete(assembler.add(parts[1]))))
    }

    @Test
    fun inOrderAndInAnyOrderWithRepeats() {
        val data = sample(2331)
        val parts = UiseQrParts.split(data, 42)!!

        val inOrder = UiseQrPartsAssembler()
        parts.dropLast(1).forEachIndexed { i, part ->
            assertEquals(UiseQrPartsResult.Progress(i + 1, parts.size), inOrder.add(part))
        }
        assertTrue(data.contentEquals(complete(inOrder.add(parts.last()))))
        assertEquals(0, inOrder.received)
        assertEquals(0, inOrder.partCount)

        val random = Random(1234)
        repeat(20) {
            val assembler = UiseQrPartsAssembler()
            val shower = parts.shuffled(random) + parts.shuffled(random)
            var done: ByteArray? = null
            for (part in shower) {
                val result = assembler.add(part)
                if (result is UiseQrPartsResult.Complete) {
                    done = result.data
                    break
                }
                assertTrue(result is UiseQrPartsResult.Progress)
            }
            assertTrue(data.contentEquals(done))
        }
    }

    @Test
    fun theLastPartCanBeOneByte() {
        val data = sample(361)
        val parts = UiseQrParts.split(data, 3, 360)!!
        assertEquals(UiseQrParts.HEADER_SIZE + 1, parts[1].size)
        for (lastFirst in listOf(false, true)) {
            val assembler = UiseQrPartsAssembler()
            val order = if (lastFirst) parts.reversed() else parts
            assertTrue(assembler.add(order[0]) is UiseQrPartsResult.Progress)
            assertTrue(data.contentEquals(complete(assembler.add(order[1]))))
        }
    }

    @Test
    fun oneCodeIsEnough() {
        val data = sample(100)
        val parts = UiseQrParts.split(data, 5)!!
        assertEquals(1, parts.size)
        assertTrue(data.contentEquals(complete(UiseQrPartsAssembler().add(parts[0]))))
    }

    @Test
    fun ordinaryCodesAreNotParts() {
        val assembler = UiseQrPartsAssembler()
        assertFalse(UiseQrParts.isPart(ByteArray(0)))
        assertFalse(UiseQrParts.isPart("UQP".encodeToByteArray()))
        assertFalse(UiseQrParts.isPart("hello world".encodeToByteArray()))
        assertEquals(UiseQrPartsResult.NotAPart, assembler.add("hello world".encodeToByteArray()))
        assertEquals(UiseQrPartsResult.NotAPart, assembler.add(ByteArray(0)))
        assertTrue(UiseQrParts.isPart(UiseQrParts.split(sample(10), 1, 4)!![0]))
    }

    @Test
    fun brokenHeadersAreIgnored() {
        val good = UiseQrParts.split(sample(10), 0x01020304, 4)!!
        val assembler = UiseQrPartsAssembler()

        fun check(part: ByteArray) {
            assertEquals(UiseQrPartsResult.Invalid, assembler.add(part))
            assertEquals(0, assembler.received)
        }
        check("UQP1".encodeToByteArray())
        check(good[0].copyOf(UiseQrParts.HEADER_SIZE)) // no slice at all
        check(good[0].copyOf().also { it[8] = 3 }) // index 3 of 3
        check(good[0].copyOf().also { it[9] = 0 }) // no parts
        check(good[0].copyOf().also { it[10] = 0; it[11] = 0 }) // no length
        check(good[0].copyOf().also { it[10] = 0; it[11] = 100 }) // 3 slices of 4 bytes cannot be 100 bytes
        check(good[2].copyOf().also { it[10] = 0; it[11] = 1 }) // the last slice is 2 bytes, the whole 1
    }

    @Test
    fun slicesOfOneSizeBeforeTheLast() {
        val parts = UiseQrParts.split(sample(13), 1, 5)!!
        val assembler = UiseQrPartsAssembler()
        assertTrue(assembler.add(parts[0]) is UiseQrPartsResult.Progress)
        // a middle part of 6 bytes still covers the whole in 3 slices, but it is not the size of the first one
        assertEquals(UiseQrPartsResult.Invalid, assembler.add(parts[1] + byteArrayOf(0x78)))
        assertEquals(1, assembler.received)
        assertTrue(assembler.add(parts[1]) is UiseQrPartsResult.Progress)
        assertTrue(assembler.add(parts[2]) is UiseQrPartsResult.Complete)
    }

    @Test
    fun aDamagedSliceIsFoundAtTheEnd() {
        val data = sample(1000)
        val parts = UiseQrParts.split(data, 11)!!
        val assembler = UiseQrPartsAssembler()
        var result: UiseQrPartsResult = UiseQrPartsResult.NotAPart
        parts.forEachIndexed { i, part ->
            val sent = if (i == 1) part.copyOf().also { it[UiseQrParts.HEADER_SIZE] = (it[UiseQrParts.HEADER_SIZE].toInt() xor 0x5A).toByte() } else part
            result = assembler.add(sent)
        }
        assertEquals(UiseQrPartsResult.Corrupted, result)
        assertEquals(0, assembler.received)

        parts.forEach { result = assembler.add(it) }
        assertTrue(data.contentEquals(complete(result)))
    }

    @Test
    fun aNewSessionDropsTheOldOne() {
        val first = sample(1000)
        val second = sample(1000).also { it[0] = (it[0] + 1).toByte() }
        val a = UiseQrParts.split(first, 100)!!
        val b = UiseQrParts.split(second, 200)!!

        val assembler = UiseQrPartsAssembler()
        assembler.add(a[0])
        assembler.add(a[1])
        assertEquals(2, assembler.received)
        assertEquals(UiseQrPartsResult.Progress(1, b.size), assembler.add(b[0]))
        var result: UiseQrPartsResult = UiseQrPartsResult.NotAPart
        for (i in 1 until b.size) result = assembler.add(b[i])
        assertTrue(second.contentEquals(complete(result)))
    }

    @Test
    fun theCompleteResultDoesNotShowTheData() {
        val result = UiseQrParts.split(sample(10), 1, 100)!!.let { UiseQrPartsAssembler().add(it[0]) }
        assertEquals("Complete(10 bytes)", result.toString())
    }
}
