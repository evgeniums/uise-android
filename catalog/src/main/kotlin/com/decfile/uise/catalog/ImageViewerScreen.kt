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
import android.graphics.Paint
import android.graphics.Shader
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.decfile.uise.R as UiseR
import com.decfile.uise.image.UiseImageContent
import com.decfile.uise.image.UiseImageLoad
import com.decfile.uise.image.UiseImageLoader
import com.decfile.uise.image.UiseImageViewerDialog
import com.decfile.uise.image.UiseViewerAction
import com.decfile.uise.image.UiseViewerDirection
import com.decfile.uise.image.UiseViewerItem
import com.decfile.uise.image.UiseViewerStripScope
import com.decfile.uise.image.rememberUiseImageViewerState
import com.decfile.uise.image.uiseScreenBounds
import com.decfile.uise.sample.SampleImages
import com.decfile.uise.theme.UiseTheme
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The length of the whole sequence the viewer pages through. */
private const val SEQUENCE_SIZE = 200

/** The positions the screen starts with: the window around the special pictures. */
private const val FIRST_START = 96
private const val FIRST_END = 120

/** How many pictures one request for more adds. */
private const val PAGE_SIZE = 16

private const val THUMBNAIL_SIDE = 160

/** The pictures that show one thing each; every other position is a photo drawn in code. */
private enum class SampleKind(val label: String?) {
    Photo(null),
    Huge("16000 × 12000"),
    Animated("GIF"),
    Small("400 × 300"),
    Slow("Slow"),
    Failing("Fails"),
}

private fun kindOf(position: Int): SampleKind =
    when (position) {
        100 -> SampleKind.Huge
        101 -> SampleKind.Animated
        102 -> SampleKind.Small
        103 -> SampleKind.Slow
        104 -> SampleKind.Failing
        else -> SampleKind.Photo
    }

private const val HUGE_WIDTH = 16000
private const val HUGE_HEIGHT = 12000
private const val HUGE_BLOCK = 500
private const val HUGE_FIRST = 0xE0E0E0
private const val HUGE_SECOND = 0x3060C0
private val gifColors = listOf(0xE04040, 0x40A040, 0x4060E0, 0xE0C040)

private fun sizeOf(position: Int): Pair<Int, Int> =
    when (kindOf(position)) {
        SampleKind.Huge -> HUGE_WIDTH to HUGE_HEIGHT
        SampleKind.Animated -> 240 to 160
        SampleKind.Small -> 400 to 300
        else ->
            when (position % 4) {
                0 -> 3000 to 2000
                1 -> 1500 to 2000
                2 -> 3000 to 1000
                else -> 2000 to 2000
            }
    }

private val senders = listOf("Alice Johnson", "Bob Smith", "Carol White", "Dan Brown")

/** Four pictures in a row share an album, and the next four are sent one by one. */
private fun groupOf(position: Int): String? = if ((position / 4) % 2 == 0) "album-${position / 4}" else null

/** A gradient with a few circles and the position written on it, so that zoom and place are visible. */
private fun drawPicture(width: Int, height: Int, position: Int): Bitmap {
    val hue = (position * 47 % 360).toFloat()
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
    val text =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = minOf(width, height) / 4f
            textAlign = Paint.Align.CENTER
        }
    canvas.drawText("$position", width / 2f, height * 0.9f, text)
    return bitmap
}

/** The thumbnail of a position, which is also its placeholder in the viewer. */
private fun thumbnailOf(position: Int): ImageBitmap {
    val (width, height) = sizeOf(position)
    val scale = THUMBNAIL_SIDE.toFloat() / max(width, height)
    val w = max(1, (width * scale).roundToInt())
    val h = max(1, (height * scale).roundToInt())
    return when (kindOf(position)) {
        SampleKind.Huge -> {
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val block = HUGE_BLOCK * scale
            val paint = Paint()
            for (y in 0 until (h / block).toInt() + 1) {
                for (x in 0 until (w / block).toInt() + 1) {
                    paint.color = 0xFF000000.toInt() or if ((x + y) % 2 == 0) HUGE_FIRST else HUGE_SECOND
                    Canvas(bitmap).drawRect(x * block, y * block, (x + 1) * block, (y + 1) * block, paint)
                }
            }
            bitmap.asImageBitmap()
        }
        SampleKind.Animated ->
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                .apply { eraseColor(0xFF000000.toInt() or gifColors.first()) }
                .asImageBitmap()
        else -> drawPicture(w, h, position).asImageBitmap()
    }
}

private fun itemOf(position: Int): UiseViewerItem {
    val (width, height) = sizeOf(position)
    val kind = kindOf(position)
    return UiseViewerItem(
        key = position,
        width = width,
        height = height,
        placeholder = thumbnailOf(position),
        title = senders[position % senders.size],
        subtitle = "12 May, ${10 + position % 12}:${(position * 7 % 60).toString().padStart(2, '0')}",
        caption =
            when {
                kind.label != null -> "Picture $position: ${kind.label}"
                position % 5 == 0 ->
                    "Picture $position, with a long caption that takes more than one line, to show how the " +
                        "bottom bar grows and scrolls when the text is longer still than the room it has."
                else -> null
            },
        groupId = groupOf(position),
    )
}

/** The huge picture is written once to the cache folder, which takes a few seconds. */
private val hugeLock = Mutex()

private suspend fun hugeFile(context: Context): File =
    hugeLock.withLock {
        val file = File(context.cacheDir, "uise-catalog-huge.png")
        if (!file.exists()) {
            val partial = File(context.cacheDir, "uise-catalog-huge.png.part")
            partial.outputStream().buffered().use {
                SampleImages.writeCheckerPng(it, HUGE_WIDTH, HUGE_HEIGHT, HUGE_BLOCK, HUGE_FIRST, HUGE_SECOND)
            }
            partial.renameTo(file)
        }
        file
    }

private fun jpeg(bitmap: Bitmap): ByteArray =
    ByteArrayOutputStream().use {
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)
        bitmap.recycle()
        it.toByteArray()
    }

/**
 * Loads the pictures of the screen as a network would: the slow one in steps, with a sharper picture half way;
 * the failing one fails until Retry is tapped; with [slowNetwork] every picture takes a second or two.
 */
private class SampleLoader(private val context: Context, private val slowNetwork: () -> Boolean) : UiseImageLoader {
    override fun load(item: UiseViewerItem, userRetry: Boolean) =
        flow {
                val position = item.key as Int
                val kind = kindOf(position)
                if (slowNetwork() || kind == SampleKind.Slow || kind == SampleKind.Failing) {
                    for (step in 1..5) {
                        emit(UiseImageLoad.Progress(step / 10f))
                        delay(300)
                    }
                }
                when (kind) {
                    SampleKind.Failing ->
                        if (!userRetry) {
                            emit(UiseImageLoad.Failed("The server did not answer"))
                            return@flow
                        }
                    SampleKind.Slow -> {
                        val half = drawPicture(item.width / 8, item.height / 8, position)
                        emit(UiseImageLoad.Ready(UiseImageContent.Bitmap(half.asImageBitmap()), isFinal = false))
                        for (step in 6..10) {
                            emit(UiseImageLoad.Progress(step / 10f))
                            delay(400)
                        }
                    }
                    else -> Unit
                }
                val content =
                    when (kind) {
                        SampleKind.Huge -> {
                            emit(UiseImageLoad.Progress(null))
                            UiseImageContent.File(hugeFile(context))
                        }
                        SampleKind.Animated ->
                            UiseImageContent.Bytes(SampleImages.animatedGif(item.width, item.height, gifColors))
                        else -> UiseImageContent.Bytes(jpeg(drawPicture(item.width, item.height, position)))
                    }
                emit(UiseImageLoad.Ready(content))
            }
            .flowOn(Dispatchers.Default)
}

@Composable
internal fun ImageViewerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var start by rememberSaveable { mutableIntStateOf(FIRST_START) }
    var end by rememberSaveable { mutableIntStateOf(FIRST_END) }
    var openKey by rememberSaveable { mutableStateOf<Int?>(null) }
    var stripScope by rememberSaveable { mutableStateOf(UiseViewerStripScope.Album) }
    var upscale by rememberSaveable { mutableStateOf(true) }
    var counter by rememberSaveable { mutableStateOf(true) }
    var slowNetwork by rememberSaveable { mutableStateOf(false) }

    val cache = remember { HashMap<Int, UiseViewerItem>() }
    val items = remember(start, end) { (start until end).map { cache.getOrPut(it) { itemOf(it) } } }
    // Bounds of the thumbnails laid out now; the viewer grows the picture out of them and shrinks it back.
    val bounds = remember { HashMap<Int, Rect>() }
    val loader = remember { SampleLoader(context.applicationContext) { slowNetwork } }

    CatalogScreen {
        Text("Positions $start to ${end - 1} of $SEQUENCE_SIZE. The viewer asks for $PAGE_SIZE more near either end.")
        items.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(UiseTheme.spacing.xs)) {
                row.forEach { item -> key(item.key) { Thumbnail(item, bounds) { openKey = item.key as Int } } }
                repeat(4 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
        OutlinedButton(
            onClick = {
                start = FIRST_START
                end = FIRST_END
            }
        ) {
            Text("Back to the first window")
        }
        Text("Strip")
        Row(horizontalArrangement = Arrangement.spacedBy(UiseTheme.spacing.sm)) {
            UiseViewerStripScope.entries.forEach { scope ->
                FilterChip(selected = scope == stripScope, onClick = { stripScope = scope }, label = { Text(scope.name) })
            }
        }
        SwitchRow("Enlarge small pictures", upscale) { upscale = it }
        SwitchRow("Show the counter", counter) { counter = it }
        SwitchRow("Slow network", slowNetwork) { slowNetwork = it }
    }

    val open = openKey
    if (open != null) {
        key(open) {
            val state = rememberUiseImageViewerState(open)
            UiseImageViewerDialog(
                items = items,
                loader = loader,
                onDismissRequest = { openKey = null },
                state = state,
                hasMoreBefore = start > 0,
                hasMoreAfter = end < SEQUENCE_SIZE,
                onLoadMore = { direction ->
                    scope.launch {
                        delay(if (slowNetwork) 2_000 else 600)
                        when (direction) {
                            UiseViewerDirection.Before -> start = max(0, start - PAGE_SIZE)
                            UiseViewerDirection.After -> end = minOf(SEQUENCE_SIZE, end + PAGE_SIZE)
                        }
                    }
                },
                firstPosition = start.toLong(),
                totalCount = if (counter) SEQUENCE_SIZE.toLong() else null,
                actions = { sampleActions(context) },
                stripScope = stripScope,
                upscaleSmallImages = upscale,
                originBounds = { bounds[it] },
            )
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Thumbnail(
    item: UiseViewerItem,
    bounds: HashMap<Int, Rect>,
    onClick: () -> Unit,
) {
    val position = item.key as Int
    Box(
        Modifier.weight(1f)
            .aspectRatio(1f)
            .clip(UiseTheme.shapes.smallShape)
            .onGloballyPositioned { bounds[position] = it.uiseScreenBounds() }
            .clickable(onClick = onClick)
    ) {
        item.placeholder?.let {
            Image(it, contentDescription = "Picture $position", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        kindOf(position).label?.let {
            Text(
                it,
                color = Color.White,
                style = UiseTheme.typography.material.labelSmall,
                modifier =
                    Modifier.align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }
    }
}

private fun sampleActions(context: Context): List<UiseViewerAction> {
    fun say(what: String): (UiseViewerItem) -> Unit = { Toast.makeText(context, "$what ${it.key}", Toast.LENGTH_SHORT).show() }
    return listOf(
        UiseViewerAction(UiseR.drawable.uise_ic_share_3, "Share", onClick = say("Share")),
        UiseViewerAction(UiseR.drawable.uise_ic_cloud_download, "Save", onClick = say("Save")),
        UiseViewerAction(UiseR.drawable.uise_ic_arrow_forward_up, "Forward", onClick = say("Forward")),
        UiseViewerAction(UiseR.drawable.uise_ic_messages, "Go to message", onClick = say("Go to message")),
        UiseViewerAction(UiseR.drawable.uise_ic_trash, "Delete", onClick = say("Delete")),
    )
}
