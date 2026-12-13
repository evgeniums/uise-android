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

package com.decfile.uise.components

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class UiseIconListTest {
    /** Fails when the list of the converter was changed and the converter not run again. */
    @Test
    fun theGeneratedListMatchesTheListOfTheConverter() {
        val listed =
            File("../tools/tabler/icons.txt")
                .readLines()
                .map { it.substringBefore('#').trim() }
                .filter { it.isNotEmpty() }
                .map { line ->
                    val words = line.split(Regex("\\s+"))
                    words[1] to (words[0] == "filled")
                }
        assertEquals(listed, uiseIconEntries.map { it.name to it.filled })
    }
}
