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

import com.decfile.uise.image.UiseViewerDirection.After
import com.decfile.uise.image.UiseViewerDirection.Before
import org.junit.Assert.assertEquals
import org.junit.Test

class UiseViewerPagingTest {
    private val paging = UiseViewerPaging()

    private fun due(index: Int, size: Int = 20, first: Any? = 0, last: Any? = size - 1, before: Boolean = true, after: Boolean = true) =
        paging.due(index, size, first, last, before, after)

    @Test
    fun moreIsAskedForFewerThanSixPicturesFromAnEnd() {
        assertEquals(emptyList<UiseViewerDirection>(), UiseViewerPaging().due(6, 20, 0, 19, true, true))
        assertEquals(listOf(Before), UiseViewerPaging().due(5, 20, 0, 19, true, true))
        assertEquals(emptyList<UiseViewerDirection>(), UiseViewerPaging().due(13, 20, 0, 19, true, true))
        assertEquals(listOf(After), UiseViewerPaging().due(14, 20, 0, 19, true, true))
        assertEquals(listOf(Before, After), UiseViewerPaging().due(3, 8, 0, 7, true, true))
    }

    @Test
    fun anEndWithNoMoreIsNotAskedFor() {
        assertEquals(emptyList<UiseViewerDirection>(), due(0, before = false, after = false))
    }

    @Test
    fun anEmptyListAsksForBothEnds() {
        assertEquals(listOf(Before, After), due(0, size = 0, first = null, last = null))
    }

    @Test
    fun anOpenRequestIsNotRepeatedUntilItsEndChanges() {
        assertEquals(listOf(After), due(16))
        assertEquals(emptyList<UiseViewerDirection>(), due(17))
        // Pictures arrived at the end, but the picture on screen is still near it.
        assertEquals(listOf(After), due(17, size = 22))
    }

    @Test
    fun anOpenRequestExpires() {
        assertEquals(listOf(Before), due(2))
        assertEquals(emptyList<UiseViewerDirection>(), due(2))
        paging.expire()
        assertEquals(listOf(Before), due(2))
    }
}
