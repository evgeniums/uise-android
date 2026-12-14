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
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.unit.IntSize
import androidx.exifinterface.media.ExifInterface
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** The largest side of a picture that has to be decoded whole to be cut. */
private const val CutWholeMaxSide = 4096

/** About how many rows of the decoded picture are held at a time while it is cut. */
private const val CutBandRows = 512

/** The matrix that sets upright the stored pixels of a picture of [width] × [height] with an EXIF [orientation]. */
internal fun uiseExifMatrix(orientation: Int, width: Int, height: Int): Matrix {
    val w = width.toFloat()
    val h = height.toFloat()
    // The two rows of x' = a·x + b·y + c and y' = d·x + e·y + f.
    val rows =
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> floatArrayOf(-1f, 0f, w, 0f, 1f, 0f)
            ExifInterface.ORIENTATION_ROTATE_180 -> floatArrayOf(-1f, 0f, w, 0f, -1f, h)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> floatArrayOf(1f, 0f, 0f, 0f, -1f, h)
            ExifInterface.ORIENTATION_TRANSPOSE -> floatArrayOf(0f, 1f, 0f, 1f, 0f, 0f)
            ExifInterface.ORIENTATION_ROTATE_90 -> floatArrayOf(0f, -1f, h, 1f, 0f, 0f)
            ExifInterface.ORIENTATION_TRANSVERSE -> floatArrayOf(0f, -1f, h, -1f, 0f, w)
            ExifInterface.ORIENTATION_ROTATE_270 -> floatArrayOf(0f, 1f, 0f, -1f, 0f, w)
            else -> floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f)
        }
    return Matrix().apply { setValues(rows + floatArrayOf(0f, 0f, 1f)) }
}

private fun exifSwapsSides(orientation: Int): Boolean =
    orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
        orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
        orientation == ExifInterface.ORIENTATION_TRANSVERSE ||
        orientation == ExifInterface.ORIENTATION_ROTATE_270

/** The EXIF orientation that does what [quarterTurns] counterclockwise do. */
private fun turnOrientation(quarterTurns: Int): Int =
    when (quarterTurns.mod(4)) {
        1 -> ExifInterface.ORIENTATION_ROTATE_270
        2 -> ExifInterface.ORIENTATION_ROTATE_180
        3 -> ExifInterface.ORIENTATION_ROTATE_90
        else -> ExifInterface.ORIENTATION_NORMAL
    }

/**
 * A picture that can be shown and cut.
 *
 * A JPEG, PNG or WebP is cut by decoding only its part under the mask, band by band, so that a picture of any size
 * can be cut. Its EXIF orientation is applied here, because the decoders of a part do not apply it. Every other
 * picture is decoded whole, upright and at most 4096 pixels on its longer side. That includes HEIF, which carries
 * its orientation in a way of its own.
 */
internal class UiseCropSource
private constructor(
    private val context: Context,
    private val content: UiseImageContent,
    /** The decoded picture, upright; null for one that is cut by parts. */
    private val whole: Bitmap?,
    private val storedWidth: Int,
    private val storedHeight: Int,
    private val orientation: Int,
) {
    /** The size of the picture as it is shown. */
    val size: IntSize =
        if (exifSwapsSides(orientation)) IntSize(storedHeight, storedWidth) else IntSize(storedWidth, storedHeight)

    /** The picture, upright, for the screen, with no side longer than [maxSide]. */
    fun display(maxSide: Int): Bitmap {
        whole?.let {
            val largest = max(it.width, it.height)
            if (largest <= maxSide) return it
            val scale = maxSide.toFloat() / largest
            val width = (it.width * scale).roundToInt().coerceAtLeast(1)
            val height = (it.height * scale).roundToInt().coerceAtLeast(1)
            return Bitmap.createScaledBitmap(it, width, height, true)
        }

        var sample = 1
        while ((max(storedWidth, storedHeight) + sample - 1) / sample > maxSide) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded =
            open(context, content).use { BitmapFactory.decodeStream(it, null, options) }
                ?: throw IOException("Cannot decode the image")
        val matrix = uiseExifMatrix(orientation, decoded.width, decoded.height)
        if (matrix.isIdentity) return decoded
        return Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
    }

    /**
     * The part of the picture under the mask of [view], as a new bitmap of [output] pixels. With [allowUpscale]
     * off, it is not larger than the part that it is cut from, and keeps the ratio of [output].
     * [checkActive] is called between the steps and throws to stop.
     */
    fun cut(
        view: UiseCropView,
        output: IntSize,
        allowUpscale: Boolean,
        bandRows: Int = CutBandRows,
        checkActive: () -> Unit = {},
    ): Bitmap {
        require(output.width > 0 && output.height > 0) { "The output has no size: $output" }
        val crop =
            uiseCropRect(
                view,
                Size(size.width.toFloat(), size.height.toFloat()),
                Size(output.width.toFloat(), output.height.toFloat()),
            )
        var width = output.width
        var height = output.height
        if (!allowUpscale && crop.width.roundToInt() < width) {
            width = crop.width.roundToInt().coerceAtLeast(1)
            height = (width * output.height / output.width.toFloat()).roundToInt().coerceAtLeast(1)
        }

        // From the stored pixels to the pixels of the output: upright, turned, moved and scaled.
        val scale = width / crop.width
        val matrix = uiseExifMatrix(orientation, storedWidth, storedHeight)
        matrix.postConcat(uiseExifMatrix(turnOrientation(view.quarterTurns), size.width, size.height))
        matrix.postTranslate(-crop.left, -crop.top)
        matrix.postScale(scale, height / crop.height)

        // The largest power of two that leaves at least one decoded pixel for one pixel of the output.
        var sample = 1
        while (sample * 2 * scale <= 1.0001f) sample *= 2

        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.concat(matrix)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        checkActive()
        if (whole != null) {
            drawWhole(canvas, paint, whole, sample)
        } else {
            val inverse = Matrix()
            check(matrix.invert(inverse))
            val part = RectF(0f, 0f, width.toFloat(), height.toFloat())
            inverse.mapRect(part)
            drawBands(canvas, paint, alignedRegion(part, sample), sample, bandRows, checkActive)
        }
        return result
    }

    private fun drawWhole(canvas: Canvas, paint: Paint, picture: Bitmap, sample: Int) {
        // Filtering reads only four pixels: a large reduction is made in halves, each of which averages all of them.
        var bitmap = picture
        var halved = 1
        while (halved < sample && bitmap.width > 1 && bitmap.height > 1) {
            val half = Bitmap.createScaledBitmap(bitmap, bitmap.width / 2, bitmap.height / 2, true)
            if (bitmap !== picture) bitmap.recycle()
            bitmap = half
            halved *= 2
        }
        canvas.drawBitmap(bitmap, null, RectF(0f, 0f, storedWidth.toFloat(), storedHeight.toFloat()), paint)
        if (bitmap !== picture) bitmap.recycle()
    }

    /** [part] widened to whole decoded pixels, within the picture. */
    private fun alignedRegion(part: RectF, sample: Int): Rect =
        Rect(
            (floor(part.left / sample).toInt() * sample).coerceIn(0, storedWidth - 1),
            (floor(part.top / sample).toInt() * sample).coerceIn(0, storedHeight - 1),
            (ceil(part.right / sample).toInt() * sample).coerceIn(1, storedWidth),
            (ceil(part.bottom / sample).toInt() * sample).coerceIn(1, storedHeight),
        )

    private fun drawBands(
        canvas: Canvas,
        paint: Paint,
        region: Rect,
        sample: Int,
        bandRows: Int,
        checkActive: () -> Unit,
    ) {
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        // Each band is decoded with a margin, so that filtering at its edge reads the true neighbours.
        val margin = 2 * sample
        val decoder = open(context, content).use { regionDecoder(it) }
        try {
            var top = region.top
            while (top < region.bottom) {
                checkActive()
                val bottom = min(top + bandRows * sample, region.bottom)
                val decode =
                    Rect(
                        max(0, region.left - margin),
                        max(0, top - margin),
                        min(storedWidth, region.right + margin),
                        min(storedHeight, bottom + margin),
                    )
                val band = decoder.decodeRegion(decode, options) ?: throw IOException("Cannot decode the image")
                canvas.save()
                canvas.clipRect(region.left, top, region.right, bottom)
                canvas.drawBitmap(band, null, RectF(decode), paint)
                canvas.restore()
                band.recycle()
                top = bottom
            }
        } finally {
            decoder.recycle()
        }
    }

    companion object {
        /** Reads what is needed to show and cut [content]. Fails with an [IOException] for what is no picture. */
        fun of(context: Context, content: UiseImageContent): UiseCropSource {
            val app = context.applicationContext
            if (content is UiseImageContent.Bitmap) {
                return decoded(app, content, software(content.bitmap.asAndroidBitmap()))
            }
            val format = uiseImageFormat(readHeader(app, content))
            val byParts =
                format == UiseImageFormat.Jpeg || format == UiseImageFormat.Png || format == UiseImageFormat.Webp
            if (!byParts) return decoded(app, content, decodeBounded(app, content, CutWholeMaxSide))

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            open(app, content).use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("Cannot decode the image")
            val orientation =
                open(app, content).use {
                    ExifInterface(it)
                        .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                }
            return UiseCropSource(app, content, null, bounds.outWidth, bounds.outHeight, orientation)
        }

        private fun decoded(context: Context, content: UiseImageContent, bitmap: Bitmap) =
            UiseCropSource(context, content, bitmap, bitmap.width, bitmap.height, ExifInterface.ORIENTATION_NORMAL)

        /** A bitmap of the graphics memory cannot be drawn into another bitmap. */
        private fun software(bitmap: Bitmap): Bitmap =
            if (Build.VERSION.SDK_INT >= 26 && bitmap.config == Bitmap.Config.HARDWARE) {
                bitmap.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                bitmap
            }
    }
}

@Suppress("DEPRECATION") // The form without the flag needs Android 12.
private fun regionDecoder(stream: java.io.InputStream): BitmapRegionDecoder =
    BitmapRegionDecoder.newInstance(stream, false) ?: throw IOException("Cannot decode the image")

/** [UiseCropSource.cut] off the main thread, with its failures as a result. */
internal suspend fun cutUiseCrop(
    source: UiseCropSource,
    view: UiseCropView,
    output: IntSize,
    allowUpscale: Boolean,
): UiseCropResult =
    withContext(Dispatchers.Default) {
        try {
            UiseCropResult.Cropped(source.cut(view, output, allowUpscale) { ensureActive() })
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: OutOfMemoryError) {
            UiseCropResult.Failed(UiseCropResult.Failed.Reason.OutOfMemory, error)
        } catch (error: Exception) {
            UiseCropResult.Failed(UiseCropResult.Failed.Reason.Io, error)
        }
    }
