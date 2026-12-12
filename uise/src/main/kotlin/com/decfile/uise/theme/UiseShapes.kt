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

package com.decfile.uise.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Corner radii of uise. Components pick a step of this scale instead of a literal number. */
@Immutable
data class UiseShapes(
    val extraSmall: Dp = 4.dp,
    val small: Dp = 8.dp,
    val medium: Dp = 12.dp,
    val large: Dp = 16.dp,
    val extraLarge: Dp = 28.dp,
) {
    val extraSmallShape get() = RoundedCornerShape(extraSmall)
    val smallShape get() = RoundedCornerShape(small)
    val mediumShape get() = RoundedCornerShape(medium)
    val largeShape get() = RoundedCornerShape(large)
    val extraLargeShape get() = RoundedCornerShape(extraLarge)
}

/** The Material 3 shape set that corresponds to these tokens. */
fun UiseShapes.toMaterial(): Shapes =
    Shapes(
        extraSmall = extraSmallShape,
        small = smallShape,
        medium = mediumShape,
        large = largeShape,
        extraLarge = extraLargeShape,
    )
