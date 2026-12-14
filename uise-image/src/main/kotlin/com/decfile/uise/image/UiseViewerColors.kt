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

import androidx.compose.ui.graphics.Color

/**
 * The colours of the viewer. A picture is shown on black in every theme, so they are not tokens: a light
 * backdrop would change how the picture looks.
 */
internal object UiseViewerColors {
    val Backdrop = Color.Black
    val Content = Color.White
    val Scrim = Color.Black.copy(alpha = 0.55f)

    /** The edge of the cropper's mask. */
    val MaskOutline = Color.White.copy(alpha = 0.7f)

    /** The ground of a button that lies on the picture. */
    val Control = Color.White.copy(alpha = 0.12f)

    /** A button on the picture that cannot be used now. */
    val DisabledContent = Color.White.copy(alpha = 0.38f)
}
