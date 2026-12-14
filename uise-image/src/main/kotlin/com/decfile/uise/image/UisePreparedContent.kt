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

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.saket.telephoto.subsamplingimage.SubSamplingImageSource
import okio.Buffer
import okio.Path.Companion.toOkioPath

/** The largest side of the picture that is shown while the tiles of a large one are decoded. */
private const val PreviewMaxSide = 1536

/** The largest side of a picture that cannot be tiled. */
private const val WholeMaxSide = 4096

/** A [UiseImageContent] made ready to draw. */
internal sealed interface UisePreparedContent {
    /** Drawn as a whole, at the size of the item. */
    class Painted(val painter: Painter) : UisePreparedContent

    /** Drawn in tiles. */
    class Tiled(val source: SubSamplingImageSource) : UisePreparedContent
}

/** Reads and decodes what is needed to show [content]. Fails with an [IOException]. */
internal suspend fun prepareUiseContent(context: Context, content: UiseImageContent): UisePreparedContent {
    if (content is UiseImageContent.Bitmap) return UisePreparedContent.Painted(BitmapPainter(content.bitmap))

    return withContext(Dispatchers.IO) {
        val format = uiseImageFormat(readHeader(context, content))
        when {
            format.tileable(Build.VERSION.SDK_INT) -> tiled(context, content)
            format.animatable && Build.VERSION.SDK_INT >= 28 -> UisePreparedContent.Painted(animated(context, content))
            else -> UisePreparedContent.Painted(whole(context, content, WholeMaxSide))
        }
    }
}

private fun tiled(context: Context, content: UiseImageContent): UisePreparedContent.Tiled {
    val preview = decodeBounded(context, content, PreviewMaxSide).asImageBitmap()
    val source =
        when (content) {
            is UiseImageContent.Bytes -> SubSamplingImageSource.rawSource({ Buffer().write(content.data) }, preview)
            is UiseImageContent.File ->
                SubSamplingImageSource.file(content.file.absoluteFile.toOkioPath(), preview)
            is UiseImageContent.Uri ->
                SubSamplingImageSource.contentUriOrNull(content.uri, preview)
                    ?: throw IOException("Unsupported URI")
            is UiseImageContent.Bitmap -> error("A decoded bitmap is not tiled")
        }
    return UisePreparedContent.Tiled(source)
}

private fun whole(context: Context, content: UiseImageContent, maxSide: Int): Painter =
    BitmapPainter(decodeBounded(context, content, maxSide).asImageBitmap())

internal fun open(context: Context, content: UiseImageContent): InputStream =
    when (content) {
        is UiseImageContent.Bytes -> ByteArrayInputStream(content.data)
        is UiseImageContent.File -> content.file.inputStream()
        is UiseImageContent.Uri ->
            context.contentResolver.openInputStream(content.uri) ?: throw IOException("Cannot open the URI")
        is UiseImageContent.Bitmap -> error("A decoded bitmap has no stream")
    }

internal fun readHeader(context: Context, content: UiseImageContent): ByteArray =
    open(context, content).use { stream ->
        val header = ByteArray(UiseImageHeaderSize)
        var read = 0
        while (read < header.size) {
            val count = stream.read(header, read, header.size - read)
            if (count < 0) break
            read += count
        }
        header.copyOf(read)
    }

@RequiresApi(28)
private fun imageDecoderSource(context: Context, content: UiseImageContent): ImageDecoder.Source =
    when (content) {
        is UiseImageContent.Bytes -> ImageDecoder.createSource(ByteBuffer.wrap(content.data))
        is UiseImageContent.File -> ImageDecoder.createSource(content.file)
        is UiseImageContent.Uri -> ImageDecoder.createSource(context.contentResolver, content.uri)
        is UiseImageContent.Bitmap -> error("A decoded bitmap has no source")
    }

@RequiresApi(28)
private fun ImageDecoder.limitSize(info: ImageDecoder.ImageInfo, maxSide: Int) {
    val largest = max(info.size.width, info.size.height)
    if (largest > maxSide) {
        val scale = maxSide.toFloat() / largest
        setTargetSize(
            (info.size.width * scale).roundToInt().coerceAtLeast(1),
            (info.size.height * scale).roundToInt().coerceAtLeast(1),
        )
    }
}

/** The whole picture, turned as its EXIF data says, with no side longer than [maxSide]. */
internal fun decodeBounded(context: Context, content: UiseImageContent, maxSide: Int): android.graphics.Bitmap {
    if (Build.VERSION.SDK_INT >= 28) {
        return ImageDecoder.decodeBitmap(imageDecoderSource(context, content)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.limitSize(info, maxSide)
        }
    }

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    open(context, content).use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (max(bounds.outWidth, bounds.outHeight) / sample > maxSide) sample *= 2

    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val bitmap =
        open(context, content).use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IOException("Cannot decode the image")

    val exif = open(context, content).use { ExifInterface(it) }
    val matrix =
        Matrix().apply {
            if (exif.isFlipped) postScale(-1f, 1f)
            postRotate(exif.rotationDegrees.toFloat())
        }
    if (matrix.isIdentity) return bitmap
    return android.graphics.Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}

@RequiresApi(28)
private fun animated(context: Context, content: UiseImageContent): Painter {
    val drawable: Drawable =
        ImageDecoder.decodeDrawable(imageDecoderSource(context, content)) { decoder, info, _ ->
            decoder.limitSize(info, PreviewMaxSide)
        }
    return when (drawable) {
        is AnimatedImageDrawable -> {
            drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
            UiseAnimatedPainter(drawable)
        }
        // A GIF of one frame is decoded as a still picture.
        is BitmapDrawable -> BitmapPainter(drawable.bitmap.asImageBitmap())
        else -> throw IOException("Cannot decode the image")
    }
}
