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

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.exifinterface.media.ExifInterface
import com.decfile.uise.image.UiseCropResult
import com.decfile.uise.image.UiseCropShape
import com.decfile.uise.image.UiseImageContent
import com.decfile.uise.image.UiseImageCropperDialog
import com.decfile.uise.sample.SampleImages
import com.decfile.uise.theme.UiseTheme
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class CropMode(val label: String, val output: IntSize, val shape: UiseCropShape, val upscale: Boolean) {
    Avatar("Avatar, circle", IntSize(2048, 2048), UiseCropShape.Circle, false),
    Square("Square 512", IntSize(512, 512), UiseCropShape.Rectangle, true),
    Wide("16:9", IntSize(1920, 1080), UiseCropShape.Rectangle, true),
}

private enum class CropSample(val label: String, val file: String) {
    Drawn("Drawn", "uise-crop-drawn.jpg"),
    Large("8000 × 6000", "uise-crop-large.png"),
    Turned("EXIF turned", "uise-crop-turned.jpg"),
    Tiny("40 × 30", "uise-crop-tiny.png"),
    Broken("Not a picture", "uise-crop-broken.jpg"),
}

/** A gradient with "TOP" at its top, so that a turn shows. */
private fun drawUpright(width: Int, height: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawPaint(
        Paint().apply {
            shader =
                LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    0xFF50A0E0.toInt(), 0xFF602080.toInt(), Shader.TileMode.CLAMP,
                )
        }
    )
    val paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = width / 4f
            textAlign = Paint.Align.CENTER
        }
    canvas.drawText("TOP", width / 2f, height * 0.2f, paint)
    canvas.drawCircle(width / 2f, height / 2f, width / 5f, paint)
    return bitmap
}

private fun write(file: File, sample: CropSample) {
    file.outputStream().buffered().use { out ->
        when (sample) {
            CropSample.Drawn -> drawUpright(1200, 1600).compress(Bitmap.CompressFormat.JPEG, 90, out)
            CropSample.Large -> SampleImages.writeCheckerPng(out, 8000, 6000, 250, 0xE0E0E0, 0x3060C0)
            CropSample.Turned -> {
                // Stored lying on its side, as a camera held upright stores it.
                val upright = drawUpright(1200, 1600)
                val side = Matrix().apply { postRotate(-90f) }
                Bitmap.createBitmap(upright, 0, 0, upright.width, upright.height, side, true)
                    .compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            CropSample.Tiny -> SampleImages.quadrants(40, 30).compress(Bitmap.CompressFormat.PNG, 100, out)
            CropSample.Broken -> out.write(ByteArray(64))
        }
    }
    if (sample == CropSample.Turned) {
        ExifInterface(file).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            saveAttributes()
        }
    }
}

/** The file of a sample, written to the cache folder the first time. */
private suspend fun sampleFile(context: Context, sample: CropSample): File =
    withContext(Dispatchers.IO) {
        val file = File(context.cacheDir, sample.file)
        if (!file.exists()) write(file, sample)
        file
    }

private fun contentOf(source: String): UiseImageContent =
    if (source.startsWith("content:")) {
        UiseImageContent.Uri(Uri.parse(source))
    } else {
        UiseImageContent.File(File(source))
    }

@Composable
internal fun ImageCropperScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by rememberSaveable { mutableStateOf(CropMode.Avatar) }
    // The path or URI of the picture in the cropper, or null while the cropper is closed.
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    var outcome by remember { mutableStateOf("Nothing cut yet") }
    var cut by remember { mutableStateOf<Bitmap?>(null) }
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) open = uri.toString()
        }

    CatalogScreen {
        Text("Mask and output")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(UiseTheme.spacing.sm)) {
            CropMode.entries.forEach {
                FilterChip(selected = it == mode, onClick = { mode = it }, label = { Text(it.label) })
            }
        }
        Text("Picture")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(UiseTheme.spacing.sm)) {
            CropSample.entries.forEach { sample ->
                OutlinedButton(onClick = { scope.launch { open = sampleFile(context, sample).path } }) {
                    Text(sample.label)
                }
            }
            OutlinedButton(
                onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            ) {
                Text("From the device")
            }
        }
        Text(outcome)
        cut?.let {
            val shown = Modifier.size(240.dp)
            Image(
                it.asImageBitmap(),
                contentDescription = "The cut picture",
                modifier = if (mode == CropMode.Avatar) shown.clip(CircleShape) else shown,
            )
        }
    }

    open?.let { source ->
        UiseImageCropperDialog(
            content = remember(source) { contentOf(source) },
            outputSize = mode.output,
            shape = mode.shape,
            allowUpscale = mode.upscale,
            onResult = { result ->
                open = null
                cut = (result as? UiseCropResult.Cropped)?.bitmap
                outcome =
                    when (result) {
                        is UiseCropResult.Cropped ->
                            "${result.bitmap.width} × ${result.bitmap.height}, " +
                                "${result.encode().size / 1024} kB as PNG"
                        UiseCropResult.Cancelled -> "Cancelled"
                        is UiseCropResult.Failed -> "Failed: ${result.reason}"
                    }
            },
        )
    }
}
