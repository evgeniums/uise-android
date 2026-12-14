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

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.decfile.uise.R as UiseR
import com.decfile.uise.attach.UiseAttachFlow
import com.decfile.uise.attach.UiseCameraTarget
import com.decfile.uise.attach.rememberUiseAttachController
import com.decfile.uise.attach.uiseReleaseAttachAccess
import com.decfile.uise.components.UiseIcon
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.exifinterface.media.ExifInterface
import com.decfile.uise.attach.UiseAttachItem
import com.decfile.uise.attach.UiseSendFilesResult
import com.decfile.uise.attach.UiseSendLimits
import com.decfile.uise.attach.readUiseAttachItem
import com.decfile.uise.image.UiseImageContent
import com.decfile.uise.image.uiseDecodeBounded
import com.decfile.uise.sample.SampleImages
import com.decfile.uise.theme.UiseTheme
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class SendSample(val label: String, val files: List<String>) {
    Photos("Photos", listOf("landscape.jpg", "turned.jpg", "large.png")),
    Mixed("Mixed", listOf("landscape.jpg", "tall-screenshot.png", "report-final.pdf", "holiday.mp4")),
    Names(
        "Long names",
        listOf("photos-of-the-whole-trip-to-the-mountains-and-back.zip", "تقرير الرحلة النهائي.docx"),
    ),
}

private fun drawn(width: Int, height: Int): Bitmap {
    val bitmap = SampleImages.quadrants(width, height)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
    Canvas(bitmap).drawCircle(width / 2f, height / 4f, minOf(width, height) / 8f, paint)
    return bitmap
}

private fun write(file: File) {
    when (file.name) {
        "landscape.jpg" -> file.outputStream().use { drawn(1600, 1200).compress(Bitmap.CompressFormat.JPEG, 90, it) }
        "turned.jpg" -> {
            // Stored lying on its side, as a camera held upright stores it.
            file.outputStream().use { drawn(1600, 1200).compress(Bitmap.CompressFormat.JPEG, 90, it) }
            ExifInterface(file).apply {
                setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
                saveAttributes()
            }
        }
        "large.png" -> file.outputStream().buffered().use {
            SampleImages.writeCheckerPng(it, 8000, 6000, 250, 0xE0E0E0, 0x3060C0)
        }
        "tall-screenshot.png" -> file.outputStream().use {
            drawn(200, 2400).compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        else -> file.writeBytes(ByteArray(120_000))
    }
}

private suspend fun sampleUris(context: Context, sample: SendSample): List<Uri> =
    withContext(Dispatchers.IO) {
        val directory = File(context.cacheDir, "send-samples").apply { mkdirs() }
        sample.files.map { name ->
            val file = File(directory, name)
            if (!file.exists()) write(file)
            Uri.fromFile(file)
        }
    }

/** Stands for an image editor: turns the picture by a quarter and hands the copy back. */
private suspend fun turned(context: Context, item: UiseAttachItem): UiseAttachItem? {
    val bitmap = uiseDecodeBounded(context, UiseImageContent.Uri(item.uri), 2048)
    val file =
        withContext(Dispatchers.IO) {
            val side = Matrix().apply { postRotate(90f) }
            val copy = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, side, true)
            File.createTempFile("turned-", ".jpg", context.cacheDir).apply {
                outputStream().use { copy.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            }
        }
    return readUiseAttachItem(context, Uri.fromFile(file))
}

@Composable
internal fun AttachScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var editor by rememberSaveable { mutableStateOf(true) }
    var small by rememberSaveable { mutableStateOf(false) }
    var tall by rememberSaveable { mutableStateOf(false) }
    var typed by rememberSaveable { mutableStateOf("") }
    var outcome by rememberSaveable { mutableStateOf("Nothing sent yet") }

    val controller =
        rememberUiseAttachController(
            limits =
                UiseSendLimits(
                    maxItems = if (small) 3 else 10,
                    maxImageAspectRatio = if (tall) 0 else 10,
                ),
            camera = UiseCameraTarget("${context.packageName}.files"),
        )
    // What was typed goes into the comment field of the flow, and comes back if nothing is sent.
    fun take(): String = typed.also { typed = "" }

    CatalogScreen {
        SwitchRow("With an image editor", editor) { editor = it }
        SwitchRow("At most 3 files", small) { small = it }
        SwitchRow("Show tall images as photos", tall) { tall = it }
        Text("A composer")
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { controller.openSheet(take()) }) {
                UiseIcon(UiseR.drawable.uise_ic_paperclip, contentDescription = "Attach")
            }
            OutlinedTextField(
                value = typed,
                onValueChange = { typed = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Message") },
            )
        }
        Text("Samples, as if shared by another app")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(UiseTheme.spacing.sm)) {
            SendSample.entries.forEach { sample ->
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val uris = sampleUris(context, sample)
                            controller.open(uris.mapNotNull { readUiseAttachItem(context, it) }, take())
                        }
                    }
                ) {
                    Text(sample.label)
                }
            }
        }
        Text(outcome)
    }

    UiseAttachFlow(
        controller = controller,
        onEditImage =
            if (editor) {
                { item -> scope.launch { turned(context, item)?.let { controller.replaceImage(item.key, it) } } }
            } else {
                null
            },
        onResult = { result ->
            when (result) {
                is UiseSendFilesResult.Send -> {
                    outcome =
                        "Sent ${result.items.joinToString { "${it.name} (${it.mimeType})" }}\n${result.options}\n" +
                            "Comment: ${result.comment}"
                    // An app copies the content first; the catalog has nothing to copy.
                    uiseReleaseAttachAccess(context, result.items)
                }
                is UiseSendFilesResult.Cancel -> {
                    typed = result.comment
                    outcome = "Cancelled"
                }
            }
        },
    )
}
