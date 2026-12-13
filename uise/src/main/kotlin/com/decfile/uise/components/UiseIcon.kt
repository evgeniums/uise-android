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

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Defaults of [UiseIcon]. */
object UiseIconDefaults {
    val Size = 24.dp
}

/**
 * One icon of uise, as listed in [uiseIconEntries].
 *
 * @param name the name of the icon in Tabler Icons.
 * @param filled whether it is the filled variant.
 */
data class UiseIconEntry(val name: String, val filled: Boolean, @param:DrawableRes val id: Int)

/**
 * A one-colour icon. The colour of [painter] is replaced by [tint].
 *
 * @param contentDescription what the icon means, or null when it only decorates a text that already says it.
 */
@Composable
fun UiseIcon(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = UiseIconDefaults.Size,
    tint: Color = LocalContentColor.current,
) {
    Image(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        colorFilter = ColorFilter.tint(tint),
    )
}

/** [UiseIcon] of a drawable resource, for example `R.drawable.uise_ic_search`. */
@Composable
fun UiseIcon(
    @DrawableRes id: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = UiseIconDefaults.Size,
    tint: Color = LocalContentColor.current,
) {
    UiseIcon(painterResource(id), contentDescription, modifier, size, tint)
}
