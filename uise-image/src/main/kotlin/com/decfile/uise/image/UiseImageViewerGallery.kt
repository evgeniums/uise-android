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
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.layout
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.decfile.uise.R as UiseR
import com.decfile.uise.theme.UiseTheme
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf

/** A picture drawn in code: a diagonal gradient with a few circles, so that zoom and position are visible. */
internal fun uiseGalleryPicture(width: Int, height: Int, seed: Int): ImageBitmap {
    val hues = floatArrayOf(210f, 30f, 140f, 280f, 0f, 60f)
    val hue = hues[Math.floorMod(seed, hues.size)]
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val start = android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.55f, 0.95f))
    val end = android.graphics.Color.HSVToColor(floatArrayOf((hue + 50f) % 360f, 0.8f, 0.45f))
    canvas.drawPaint(
        Paint().apply {
            shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(), start, end, Shader.TileMode.CLAMP)
        }
    )
    val circle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.argb(150, 255, 255, 255) }
    val unit = minOf(width, height) / 6f
    for (i in 0..2) {
        canvas.drawCircle(width * (0.25f + 0.25f * i), height * (0.35f + 0.15f * i), unit * (1.2f - 0.3f * i), circle)
    }
    return bitmap.asImageBitmap()
}

/** Shows a viewer laid out on a 360 x 720 dp screen at half its size, so that several fit on one screen. */
private fun Modifier.halfScreen(): Modifier = layout { measurable, _ ->
    val placeable = measurable.measure(Constraints.fixed(360.dp.roundToPx(), 720.dp.roundToPx()))
    layout(placeable.width / 2, placeable.height / 2) {
        placeable.placeWithLayer(0, 0) {
            scaleX = 0.5f
            scaleY = 0.5f
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}

private val galleryActions: (UiseViewerItem) -> List<UiseViewerAction> = {
    listOf(
        UiseViewerAction(UiseR.drawable.uise_ic_share_3, "Share") {},
        UiseViewerAction(UiseR.drawable.uise_ic_cloud_download, "Save") {},
        UiseViewerAction(UiseR.drawable.uise_ic_arrow_forward_up, "Forward") {},
        UiseViewerAction(UiseR.drawable.uise_ic_messages, "Go to message") {},
        UiseViewerAction(UiseR.drawable.uise_ic_trash, "Delete") {},
    )
}

/** A loader that has the picture of each item at once. */
private val readyLoader = UiseImageLoader { item, _ ->
    val index = item.key as Int
    flowOf(UiseImageLoad.Ready(UiseImageContent.Bitmap(uiseGalleryPicture(item.width / 8, item.height / 8, index))))
}

private fun galleryItems(count: Int, group: String? = null, caption: String? = null, title: String? = "Alice Johnson") =
    List(count) { index ->
        val portrait = index % 3 == 1
        val width = if (portrait) 3000 else 4000
        val height = if (portrait) 4000 else 3000
        UiseViewerItem(
            key = index,
            width = width,
            height = height,
            placeholder = uiseGalleryPicture(width / 200, height / 200, index),
            title = title,
            subtitle = "12 May, 14:3$index",
            caption = caption,
            groupId = group,
        )
    }

/**
 * The states of [UiseImageViewer], each on a screen shown at half size: the controls with an album strip,
 * a long caption and actions; the controls hidden; loading with progress; and a failure with Retry.
 */
@Composable
internal fun UiseImageViewerGallery() {
    val album = remember {
        galleryItems(
            count = 4,
            group = "album",
            caption =
                "A long caption under the picture, which takes more than one line on a phone, so that it wraps " +
                    "and shows how much room the bottom bar leaves to the picture above it.",
        )
    }
    Column {
        Row {
            UiseImageViewer(
                items = album,
                loader = readyLoader,
                onDismiss = {},
                modifier = Modifier.halfScreen(),
                state = rememberUiseImageViewerState(1),
                firstPosition = 10,
                totalCount = 40,
                actions = galleryActions,
            )
            UiseImageViewer(
                items = album,
                loader = readyLoader,
                onDismiss = {},
                modifier = Modifier.halfScreen(),
                state = rememberUiseImageViewerState(0, controlsVisible = false),
                actions = galleryActions,
            )
        }
        Row {
            UiseImageViewer(
                items = galleryItems(1),
                loader = { _, _ ->
                    flow {
                        emit(UiseImageLoad.Progress(0.4f))
                        awaitCancellation()
                    }
                },
                onDismiss = {},
                modifier = Modifier.halfScreen(),
            )
            UiseImageViewer(
                items = galleryItems(1),
                loader = { _, _ -> flowOf(UiseImageLoad.Failed()) },
                onDismiss = {},
                modifier = Modifier.halfScreen(),
            )
        }
    }
}

/**
 * More states of [UiseImageViewer]: a loading page at the end, a turned picture, a long continuous strip with
 * the counter as the title, and a small picture that is not enlarged.
 */
@Composable
internal fun UiseImageViewerMoreGallery() {
    Column {
        Row {
            UiseImageViewer(
                items = emptyList(),
                loader = readyLoader,
                onDismiss = {},
                modifier = Modifier.halfScreen(),
                hasMoreAfter = true,
            )
            UiseImageViewer(
                items = galleryItems(2),
                loader = readyLoader,
                onDismiss = {},
                modifier = Modifier.halfScreen(),
                state = remember { UiseImageViewerState(0, controlsVisible = true, rotation = 270) },
            )
        }
        Row {
            UiseImageViewer(
                items = galleryItems(20, title = null),
                loader = readyLoader,
                onDismiss = {},
                modifier = Modifier.halfScreen(),
                state = rememberUiseImageViewerState(8),
                totalCount = 20,
                stripScope = UiseViewerStripScope.Continuous,
            )
            UiseImageViewer(
                items = listOf(UiseViewerItem(0, 400, 300, uiseGalleryPicture(40, 30, 2), "Bob", "Yesterday")),
                loader = { item, _ ->
                    flowOf(UiseImageLoad.Ready(UiseImageContent.Bitmap(uiseGalleryPicture(item.width, item.height, 2))))
                },
                onDismiss = {},
                modifier = Modifier.halfScreen(),
                upscaleSmallImages = false,
            )
        }
    }
}

/**
 * The bottom bar with an action kept out of it: on the left every action in the order given, on the right Save is not
 * [UiseViewerAction.inBar], so the bar shows the next action and Save waits in the menu of the top bar.
 */
@Composable
internal fun UiseImageViewerKeptOutGallery() {
    val keptOut: (UiseViewerItem) -> List<UiseViewerAction> = {
        listOf(
            UiseViewerAction(UiseR.drawable.uise_ic_messages, "Go to message") {},
            UiseViewerAction(UiseR.drawable.uise_ic_arrow_forward_up, "Forward") {},
            UiseViewerAction(UiseR.drawable.uise_ic_cloud_download, "Save", inBar = false) {},
            UiseViewerAction(UiseR.drawable.uise_ic_trash, "Delete") {},
        )
    }
    val items = remember { galleryItems(2) }
    Row {
        UiseImageViewer(
            items = items,
            loader = readyLoader,
            onDismiss = {},
            modifier = Modifier.halfScreen(),
            state = rememberUiseImageViewerState(0),
            actions = galleryActions,
        )
        UiseImageViewer(
            items = items,
            loader = readyLoader,
            onDismiss = {},
            modifier = Modifier.halfScreen(),
            state = rememberUiseImageViewerState(0),
            actions = keptOut,
        )
    }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseImageViewerGalleryPreview() {
    UiseTheme { UiseImageViewerGallery() }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseImageViewerMoreGalleryPreview() {
    UiseTheme { UiseImageViewerMoreGallery() }
}

@PreviewLightDark
@Composable
private fun UiseImageViewerKeptOutGalleryPreview() {
    UiseTheme { UiseImageViewerKeptOutGallery() }
}
