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

package com.decfile.uise.attach

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.decfile.uise.theme.UiseTheme

/** One item of a gallery; a picture is drawn for it when [sky] is given. */
private class Sample(
    val name: String,
    val mimeType: String,
    val size: Long,
    val width: Int = 0,
    val height: Int = 0,
    val sky: Long = 0,
) {
    val item = UiseAttachItem(Uri.parse("content://uise.gallery/${Uri.encode(name)}"), name, mimeType, size, width, height)
}

private val Morning = Sample("IMG_2041.jpg", "image/jpeg", 2_400_000, 1200, 900, 0xFF8EC5E8)
private val Evening = Sample("IMG_2042.jpg", "image/jpeg", 3_100_000, 1600, 900, 0xFFD98A6A)
private val Upright = Sample("IMG_2043.jpg", "image/jpeg", 1_900_000, 900, 1200, 0xFFB9D7A8)
private val Video = Sample("holiday.mp4", "video/mp4", 48_000_000)
private val Report = Sample("report-final.pdf", "application/pdf", 2_400_000)
private val Tall = Sample("long-screenshot.png", "image/png", 820_000, 90, 1200, 0xFFC9B8E8)
private val Heic = Sample("portrait.heic", "image/heic", 1_300_000, 900, 1200, 0xFFE8C9A0)

private fun picture(sample: Sample): ImageBitmap {
    val scale = 600f / maxOf(sample.width, sample.height)
    val width = (sample.width * scale).toInt().coerceAtLeast(1)
    val height = (sample.height * scale).toInt().coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint()
    paint.shader =
        LinearGradient(0f, 0f, width.toFloat(), height.toFloat(), sample.sky.toInt(), -0x50909, Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    paint.shader = null
    paint.color = 0xFF5D7F52.toInt()
    canvas.drawRect(0f, height * 0.7f, width.toFloat(), height.toFloat(), paint)
    return bitmap.asImageBitmap()
}

private class GalleryPictures(samples: List<Sample>) : UiseThumbnails {
    private val pictures = samples.filter { it.sky != 0L }.associate { it.item.uri to picture(it) }

    override fun cached(item: UiseAttachItem, maxSide: Int): ImageBitmap? = pictures[item.uri]

    override suspend fun load(item: UiseAttachItem, maxSide: Int): ImageBitmap? = pictures[item.uri]
}

@Composable
private fun Screen(
    vararg samples: Sample,
    comment: String = "",
    options: UiseSendOptions = UiseSendOptions(),
    limits: UiseSendLimits = UiseSendLimits(),
    refused: List<Sample> = emptyList(),
) {
    val pictures = remember { GalleryPictures(samples.toList()) }
    val state = remember {
        UiseSendFilesState(limits, options, TextFieldValue(comment, TextRange(comment.length))).apply {
            add(samples.map { it.item })
            if (refused.isNotEmpty()) add(refused.map { it.item })
        }
    }
    CompositionLocalProvider(LocalUiseThumbnails provides pictures) {
        UiseSendFilesScreen(state, onResult = {}, onAddMore = {}, onEditImage = {})
    }
}

@Composable internal fun UiseSendFilesOneImageGallery() = Screen(Morning)

@Composable
internal fun UiseSendFilesManyGallery() = Screen(Morning, Evening, Upright, comment = "From the hike")

@Composable
internal fun UiseSendFilesMixedGallery() = Screen(Evening, Video, Report, Tall, Heic)

@Composable internal fun UiseSendFilesFileGallery() = Screen(Report)

@Composable
internal fun UiseSendFilesLongNamesGallery() =
    Screen(
        Sample("birthday_party_full_recording_of_the_whole_evening_2026.mp4", "video/mp4", 4_800_000_000),
        Sample("photos-of-the-whole-trip-to-the-mountains-and-back.zip", "application/zip", 12_000_000),
        Sample("تقرير الرحلة النهائي.docx", "application/octet-stream", 76_000),
        Sample("no-size-known.bin", "application/octet-stream", -1),
    )

/** Full at three items, with four more refused. */
@Composable
internal fun UiseSendFilesLimitGallery() =
    Screen(Report, Video, Heic, limits = UiseSendLimits(maxItems = 3), refused = listOf(Morning, Evening, Upright, Tall))

@Composable
internal fun UiseSendFilesCommentGallery() =
    Screen(
        Morning,
        comment =
            "The view from the second pass, just before the weather turned. We waited out the rain in the hut " +
                "and walked down the next morning.\nThe others have the rest of the pictures, ask them for the " +
                "ones from the lake.",
    )

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseSendFilesGalleryPreview() {
    UiseTheme { UiseSendFilesMixedGallery() }
}
