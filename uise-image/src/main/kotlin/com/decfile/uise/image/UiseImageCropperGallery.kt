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

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.decfile.uise.theme.UiseTheme

private val Avatar = IntSize(512, 512)
private val Wide = IntSize(1280, 720)

/** Shows a screen of 360 x 720 dp, or one lying down, at half its size. */
private fun Modifier.halfScreen(lyingDown: Boolean = false): Modifier = layout { measurable, _ ->
    val width = if (lyingDown) 720.dp else 360.dp
    val height = if (lyingDown) 360.dp else 720.dp
    val placeable = measurable.measure(Constraints.fixed(width.roundToPx(), height.roundToPx()))
    layout(placeable.width / 2, placeable.height / 2) {
        placeable.placeWithLayer(0, 0) {
            scaleX = 0.5f
            scaleY = 0.5f
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}

@Composable
private fun picture(width: Int = 800, height: Int = 600, seed: Int = 0): UiseImageContent =
    remember(width, height, seed) { UiseImageContent.Bitmap(uiseGalleryPicture(width, height, seed)) }

/** A white picture: the hardest ground for the bars. */
@Composable
private fun whitePicture(): UiseImageContent = remember {
    val bitmap = Bitmap.createBitmap(600, 900, Bitmap.Config.ARGB_8888)
    bitmap.eraseColor(android.graphics.Color.WHITE)
    UiseImageContent.Bitmap(bitmap.asImageBitmap())
}

@Composable
private fun Screen(load: UiseCropLoad, modifier: Modifier, cutting: Boolean = false) {
    UiseCropperScreen(
        load = load,
        outputSize = Avatar,
        shape = UiseCropShape.Circle,
        title = "Move and scale",
        state = rememberUiseCropState(),
        cutting = cutting,
        onCancel = {},
        onFailed = {},
        onDone = {},
        modifier = modifier,
        spinnerDelayMillis = 0,
    )
}

/**
 * The states of [UiseImageCropper], each on a screen shown at half size: a circle, a square turned and zoomed, a
 * 16:9 rectangle and a white picture under the bars.
 */
@Composable
internal fun UiseImageCropperGallery() {
    Column {
        Row {
            UiseImageCropper(picture(), Avatar, onResult = {}, modifier = Modifier.halfScreen())
            UiseImageCropper(
                picture(seed = 2),
                Avatar,
                onResult = {},
                modifier = Modifier.halfScreen(),
                shape = UiseCropShape.Rectangle,
                state = remember { UiseCropState(UiseCropView(1, 2f, Offset(0.3f, 0.4f))) },
            )
        }
        Row {
            UiseImageCropper(
                picture(seed = 3),
                Wide,
                onResult = {},
                modifier = Modifier.halfScreen(),
                shape = UiseCropShape.Rectangle,
                title = "Cover picture",
            )
            // Zoomed, so that the white reaches under both bars.
            UiseImageCropper(
                whitePicture(),
                Avatar,
                onResult = {},
                modifier = Modifier.halfScreen(),
                state = remember { UiseCropState(UiseCropView(zoom = 3f)) },
            )
        }
    }
}

/** More states of [UiseImageCropper]: loading, a picture that could not be opened, and the cut in progress. */
@Composable
internal fun UiseImageCropperMoreGallery() {
    val content = picture(seed = 4) as UiseImageContent.Bitmap
    val context = LocalContext.current
    val ready =
        remember(content) {
            val source = UiseCropSource.of(context, content)
            UiseCropLoad.Ready(source, content.bitmap)
        }
    Column {
        Row {
            Screen(UiseCropLoad.Loading, Modifier.halfScreen())
            Screen(UiseCropLoad.Failed(IllegalStateException()), Modifier.halfScreen())
        }
        Row { Screen(ready, Modifier.halfScreen(), cutting = true) }
    }
}

/** [UiseImageCropper] on a screen that is wider than it is high: the buttons share one row. */
@Composable
internal fun UiseImageCropperWideGallery() {
    Column {
        UiseImageCropper(picture(seed = 5), Avatar, onResult = {}, modifier = Modifier.halfScreen(lyingDown = true))
        UiseImageCropper(
            picture(seed = 1),
            Wide,
            onResult = {},
            modifier = Modifier.halfScreen(lyingDown = true),
            shape = UiseCropShape.Rectangle,
        )
    }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseImageCropperGalleryPreview() {
    UiseTheme { UiseImageCropperGallery() }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseImageCropperMoreGalleryPreview() {
    UiseTheme { UiseImageCropperMoreGallery() }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseImageCropperWideGalleryPreview() {
    UiseTheme { UiseImageCropperWideGallery() }
}
