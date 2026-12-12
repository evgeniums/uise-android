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

package com.decfile.uise.catalog

import androidx.compose.ui.graphics.Color
import com.decfile.uise.theme.UiseColors
import com.decfile.uise.theme.darkUiseColors
import com.decfile.uise.theme.lightUiseColors

/**
 * Sample brands. Each one is the default palette with a few roles replaced, which is how a real brand
 * is made (see docs/tokens.md); the catalog uses them to check that components follow the tokens.
 */
enum class CatalogPalette(val title: String) {
    Neutral("Neutral"),
    Ocean("Ocean"),
    Sunset("Sunset"),
    ;

    fun colors(dark: Boolean): UiseColors {
        val base = if (dark) darkUiseColors() else lightUiseColors()
        return when (this) {
            Neutral -> base
            Ocean ->
                if (dark) {
                    base.copy(
                        primary = Color(0xFF4FD8EB),
                        onPrimary = Color(0xFF00363D),
                        primaryContainer = Color(0xFF004F58),
                        onPrimaryContainer = Color(0xFF97F0FF),
                        inversePrimary = Color(0xFF006874),
                    )
                } else {
                    base.copy(
                        primary = Color(0xFF006874),
                        onPrimary = Color.White,
                        primaryContainer = Color(0xFF97F0FF),
                        onPrimaryContainer = Color(0xFF001F24),
                        inversePrimary = Color(0xFF4FD8EB),
                    )
                }
            Sunset ->
                if (dark) {
                    base.copy(
                        primary = Color(0xFFFFB596),
                        onPrimary = Color(0xFF571F00),
                        primaryContainer = Color(0xFF7B2F0B),
                        onPrimaryContainer = Color(0xFFFFDBCC),
                        inversePrimary = Color(0xFF9A4521),
                    )
                } else {
                    base.copy(
                        primary = Color(0xFF9A4521),
                        onPrimary = Color.White,
                        primaryContainer = Color(0xFFFFDBCC),
                        onPrimaryContainer = Color(0xFF351000),
                        inversePrimary = Color(0xFFFFB596),
                    )
                }
        }
    }
}
