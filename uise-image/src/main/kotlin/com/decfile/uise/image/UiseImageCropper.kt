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
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animate
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.decfile.uise.R as UiseR
import com.decfile.uise.components.UiseIcon
import com.decfile.uise.theme.UiseTheme
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The longest side of the picture that is shown; the output is cut from the source, not from it. */
private const val CropDisplayMaxSide = 2048

/** How much one zoom action of a screen reader changes the zoom. */
private const val ZoomStep = 1.5f

internal const val UiseCropPictureTag = "uise_cropper_picture"

/** The shape of the mask of a [UiseImageCropper]. */
sealed interface UiseCropShape {
    /** A circle, as an avatar is shown. The picture that comes out is the square around it. */
    data object Circle : UiseCropShape

    /** A rectangle of the ratio of the output. */
    data object Rectangle : UiseCropShape
}

/**
 * A screen on which the user places a picture under a fixed mask and takes the part under it. The picture is
 * dragged and pinched, turned by quarters and put back; it always covers the whole mask.
 *
 * [content] is the picture; keep the same instance while the screen is shown, or it is read again. [outputSize] is
 * the size of the picture that comes out, and its ratio is the ratio of the mask; a [UiseCropShape.Circle] needs a
 * square one. With [allowUpscale] off, the output is never larger than the part it is cut from.
 *
 * [onResult] is called when the user takes the picture or leaves; the caller then stops showing the screen.
 */
@Composable
fun UiseImageCropper(
    content: UiseImageContent,
    outputSize: IntSize,
    onResult: (UiseCropResult) -> Unit,
    modifier: Modifier = Modifier,
    shape: UiseCropShape = UiseCropShape.Circle,
    allowUpscale: Boolean = true,
    title: String? = null,
    state: UiseCropState = rememberUiseCropState(),
) {
    require(shape != UiseCropShape.Circle || outputSize.width == outputSize.height) {
        "A circle needs a square output, not $outputSize"
    }
    val load = rememberUiseCropLoad(content)
    val scope = rememberCoroutineScope()
    var cutting by remember { mutableStateOf(false) }
    val result by rememberUpdatedState(onResult)

    UiseCropperScreen(
        load = load,
        outputSize = outputSize,
        shape = shape,
        title = title ?: stringResource(R.string.uise_cropper_title),
        state = state,
        cutting = cutting,
        onCancel = { result(UiseCropResult.Cancelled) },
        onFailed = { cause -> result(UiseCropResult.Failed(UiseCropResult.Failed.Reason.Unreadable, cause)) },
        onDone = { source ->
            if (!cutting) {
                cutting = true
                scope.launch {
                    val cut = cutUiseCrop(source, state.view, outputSize, allowUpscale)
                    cutting = false
                    result(cut)
                }
            }
        },
        modifier = modifier,
    )
}

/** What the cropper has of its picture. */
internal sealed interface UiseCropLoad {
    data object Loading : UiseCropLoad

    class Ready(val source: UiseCropSource, val image: ImageBitmap) : UiseCropLoad

    class Failed(val cause: Throwable) : UiseCropLoad
}

private fun loadUiseCrop(context: Context, content: UiseImageContent): UiseCropLoad =
    try {
        val source = UiseCropSource.of(context, content)
        UiseCropLoad.Ready(source, source.display(CropDisplayMaxSide).asImageBitmap())
    } catch (error: OutOfMemoryError) {
        UiseCropLoad.Failed(error)
    } catch (error: Exception) {
        UiseCropLoad.Failed(error)
    }

/** A small decoded picture needs no reading, and is shown from the first frame. */
private fun isAtHand(content: UiseImageContent): Boolean {
    if (content !is UiseImageContent.Bitmap) return false
    val bitmap = content.bitmap
    if (max(bitmap.width, bitmap.height) > CropDisplayMaxSide) return false
    return Build.VERSION.SDK_INT < 26 || bitmap.config != ImageBitmapConfig.Gpu
}

@Composable
private fun rememberUiseCropLoad(content: UiseImageContent): UiseCropLoad {
    val context = LocalContext.current.applicationContext
    var load by
        remember(content) {
            mutableStateOf(if (isAtHand(content)) loadUiseCrop(context, content) else UiseCropLoad.Loading)
        }
    LaunchedEffect(content) {
        if (load == UiseCropLoad.Loading) load = withContext(Dispatchers.IO) { loadUiseCrop(context, content) }
    }
    return load
}

/** The screen of the cropper, for a picture in any state of loading. */
@Composable
internal fun UiseCropperScreen(
    load: UiseCropLoad,
    outputSize: IntSize,
    shape: UiseCropShape,
    title: String,
    state: UiseCropState,
    cutting: Boolean,
    onCancel: () -> Unit,
    onFailed: (Throwable) -> Unit,
    onDone: (UiseCropSource) -> Unit,
    modifier: Modifier = Modifier,
    spinnerDelayMillis: Long = UiseSpinnerDelayMillis,
) {
    val failed = load as? UiseCropLoad.Failed
    val leave = { if (failed != null) onFailed(failed.cause) else onCancel() }
    BackHandler(onBack = leave)

    // Where the mask may lie: what the bars leave, in the pixels of the screen.
    var area by remember { mutableStateOf(Rect.Zero) }
    val margin = with(LocalDensity.current) { Size(UiseTheme.spacing.xl.toPx(), UiseTheme.spacing.sm.toPx()) }
    val mask = maskIn(area, margin, outputSize)
    val ready = load as? UiseCropLoad.Ready
    SideEffect {
        state.bounds =
            if (ready != null && !mask.isEmpty) {
                Size(ready.source.size.width.toFloat(), ready.source.size.height.toFloat()) to mask.size
            } else {
                null
            }
    }
    val motion = UiseTheme.motion.medium<Float>()
    LaunchedEffect(state, state.animations) {
        if (state.animationFraction < 1f) {
            animate(state.animationFraction, 1f, animationSpec = motion) { value, _ -> state.animationFraction = value }
        }
    }

    if (ready != null && !mask.isEmpty) {
        LaunchedEffect(state, ready, mask.size) { keepUiseCropSharp(state, ready.source, ready.image, mask.size) }
    }

    BoxWithConstraints(modifier.fillMaxSize().clipToBounds().background(UiseViewerColors.Backdrop)) {
        val wide = maxWidth > maxHeight
        CropPicture(ready?.image, shape, mask, state, enabled = ready != null && !cutting)
        Column(Modifier.fillMaxSize()) {
            UiseCropperTopBar(title, onClose = leave)
            Box(
                Modifier.weight(1f).fillMaxWidth().onPlaced { area = it.boundsInParent() },
                contentAlignment = Alignment.Center,
            ) {
                when (load) {
                    is UiseCropLoad.Failed -> LoadFailed(onClose = leave)
                    UiseCropLoad.Loading -> Spinner(spinnerDelayMillis)
                    is UiseCropLoad.Ready -> Unit
                }
            }
            if (failed == null) {
                UiseCropperBottomBar(
                    oneRow = wide,
                    canEdit = ready != null && !cutting,
                    busy = cutting,
                    onRotate = { state.rotate() },
                    onReset = { state.reset() },
                    onCancel = onCancel,
                    onDone = { ready?.let { onDone(it.source) } },
                )
            }
        }
    }
}

/** The mask: the largest rectangle of the ratio of [output] in the middle of [area] less [margin] on each side. */
private fun maskIn(area: Rect, margin: Size, output: IntSize): Rect {
    val width = area.width - 2f * margin.width
    val height = area.height - 2f * margin.height
    if (width <= 0f || height <= 0f) return Rect.Zero
    val scale = min(width / output.width, height / output.height)
    val size = Size(output.width * scale, output.height * scale)
    return Rect(area.center - Offset(size.width / 2f, size.height / 2f), size)
}

/** The picture, the dimmed surroundings of the mask, and the gestures, over the whole screen. */
@Composable
private fun CropPicture(
    image: ImageBitmap?,
    shape: UiseCropShape,
    mask: Rect,
    state: UiseCropState,
    enabled: Boolean,
) {
    val middle by rememberUpdatedState(mask.center)
    val description = stringResource(R.string.uise_cropper_picture)
    val zoomIn = stringResource(R.string.uise_cropper_zoom_in)
    val zoomOut = stringResource(R.string.uise_cropper_zoom_out)
    val reset = stringResource(R.string.uise_cropper_reset)
    val gestures =
        if (enabled) {
            Modifier.pointerInput(state) {
                    detectTransformGestures { centroid, pan, zoom, _ -> state.transform(centroid - middle, pan, zoom) }
                }
                .pointerInput(state) { detectTapGestures(onDoubleTap = { state.toggleZoom(it - middle) }) }
                .semantics {
                    contentDescription = description
                    customActions =
                        listOf(
                            CustomAccessibilityAction(zoomIn) {
                                state.zoomBy(ZoomStep)
                                true
                            },
                            CustomAccessibilityAction(zoomOut) {
                                state.zoomBy(1f / ZoomStep)
                                true
                            },
                            CustomAccessibilityAction(reset) {
                                state.reset()
                                true
                            },
                        )
                }
        } else {
            Modifier
        }
    Canvas(Modifier.fillMaxSize().testTag(UiseCropPictureTag).then(gestures)) {
        if (mask.isEmpty) return@Canvas
        val pose = state.pose()
        if (image != null && pose != null) {
            state.bounds?.let { (picture, _) -> drawPicture(image, picture, pose, mask.center) }
            // Only at the place it was made for: any movement hides it at once.
            state.detail
                ?.takeIf { it.view == state.view && it.mask == mask.size && state.animationFraction >= 1f }
                ?.let { drawDetail(it.image, mask) }
        }
        if (image != null) drawMask(shape, mask)
    }
}

private fun DrawScope.drawPicture(image: ImageBitmap, picture: Size, pose: UiseCropPose, middle: Offset) {
    withTransform({
        translate(middle.x, middle.y)
        rotate(pose.angle, Offset.Zero)
        scale(pose.scale, pose.scale, Offset.Zero)
        translate(-pose.center.x * picture.width, -pose.center.y * picture.height)
    }) {
        drawImage(
            image,
            dstSize = IntSize(picture.width.toInt(), picture.height.toInt()),
            filterQuality = FilterQuality.Medium,
        )
    }
}

internal fun DrawScope.drawDetail(detail: ImageBitmap, mask: Rect) {
    // On whole pixels, and the black under the copy exactly as large: else it would show around it as a line.
    val place =
        IntRect(mask.left.roundToInt(), mask.top.roundToInt(), mask.right.roundToInt(), mask.bottom.roundToInt())
    // The black keeps a transparent picture from showing the coarse copy through itself.
    drawRect(
        UiseViewerColors.Backdrop,
        Offset(place.left.toFloat(), place.top.toFloat()),
        Size(place.width.toFloat(), place.height.toFloat()),
    )
    drawImage(detail, dstOffset = place.topLeft, dstSize = place.size, filterQuality = FilterQuality.Medium)
}

private fun DrawScope.drawMask(shape: UiseCropShape, mask: Rect) {
    val outside =
        Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(Offset.Zero, size))
            when (shape) {
                UiseCropShape.Circle -> addOval(mask)
                UiseCropShape.Rectangle -> addRect(mask)
            }
        }
    drawPath(outside, UiseViewerColors.Scrim)
    val line = Stroke(1.dp.toPx())
    when (shape) {
        UiseCropShape.Circle -> drawOval(UiseViewerColors.MaskOutline, mask.topLeft, mask.size, style = line)
        UiseCropShape.Rectangle -> drawRect(UiseViewerColors.MaskOutline, mask.topLeft, mask.size, style = line)
    }
}

/** A spinner, once the picture has taken long enough to be worth it. */
@Composable
private fun Spinner(delayMillis: Long) {
    var late by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(delayMillis)
        late = true
    }
    if (late) {
        val description = stringResource(R.string.uise_cropper_loading)
        CircularProgressIndicator(
            Modifier.semantics { contentDescription = description },
            color = UiseViewerColors.Content,
        )
    }
}

@Composable
private fun LoadFailed(onClose: () -> Unit) {
    Column(
        Modifier.padding(UiseTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(UiseTheme.spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        UiseIcon(UiseR.drawable.uise_ic_alert_triangle, contentDescription = null, tint = UiseViewerColors.Content)
        Text(
            stringResource(R.string.uise_cropper_load_failed),
            color = UiseViewerColors.Content,
            style = UiseTheme.typography.material.bodyLarge,
            textAlign = TextAlign.Center,
        )
        OutlinedButton(
            onClick = onClose,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = UiseViewerColors.Content),
            // The theme's own outline is made for its own ground and is lost on black.
            border = BorderStroke(1.dp, UiseViewerColors.MaskOutline),
        ) {
            Text(stringResource(R.string.uise_cropper_close))
        }
    }
}
