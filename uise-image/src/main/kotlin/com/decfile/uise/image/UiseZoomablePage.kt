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

import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import com.decfile.uise.theme.UiseTheme
import java.io.IOException
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import me.saket.telephoto.subsamplingimage.SubSamplingImage
import me.saket.telephoto.subsamplingimage.SubSamplingImageErrorReporter
import me.saket.telephoto.subsamplingimage.SubSamplingImageSource
import me.saket.telephoto.subsamplingimage.SubSamplingImageState
import me.saket.telephoto.subsamplingimage.rememberSubSamplingImageState
import me.saket.telephoto.zoomable.DoubleClickToZoomListener
import me.saket.telephoto.zoomable.DynamicZoomSpec
import me.saket.telephoto.zoomable.ZoomSpec
import me.saket.telephoto.zoomable.ZoomableContentLocation
import me.saket.telephoto.zoomable.ZoomableState
import me.saket.telephoto.zoomable.rememberZoomableState
import me.saket.telephoto.zoomable.zoomable

internal const val UisePageTag = "uise-viewer-page"

/** The zoom of one page: from fitted up to [UiseMaxZoomOverFit] times that. */
@Composable
internal fun rememberUiseZoomState(upscaleSmallImages: Boolean = true): ZoomableState {
    val spec = remember {
        DynamicZoomSpec { inputs ->
            val unscaled = inputs.unscaledContentSize.maxDimension
            val fit = if (unscaled > 0f) inputs.scaledContentBounds.size.maxDimension / unscaled else 1f
            ZoomSpec(maxZoomFactor = UiseMaxZoomOverFit * fit)
        }
    }
    val state = rememberZoomableState(zoomSpec = spec)
    SideEffect { state.contentScale = if (upscaleSmallImages) ContentScale.Fit else ContentScale.Inside }
    return state
}

/** How long a picture loads before a spinner says so: a quick load shows none. */
internal const val UiseSpinnerDelayMillis = 300L

/**
 * One picture on a black background: zoom, pan, double tap, the progress of loading and a retry.
 *
 * [rotation] is in degrees, a multiple of 90; a change of it fits the picture again. The spinner and the
 * failure show only while [showStatus], so that they do not move with the picture while the viewer opens or
 * closes; the spinner only once the load has taken [UiseSpinnerDelayMillis]. The [loader] is not asked before
 * [load]; the placeholder shows meanwhile.
 */
@Composable
internal fun UiseZoomablePage(
    item: UiseViewerItem,
    loader: UiseImageLoader,
    modifier: Modifier = Modifier,
    rotation: Int = 0,
    playing: Boolean = true,
    showStatus: Boolean = true,
    load: Boolean = true,
    zoomState: ZoomableState = rememberUiseZoomState(),
    onTap: () -> Unit = {},
    onAnimatedChange: (Boolean) -> Unit = {},
    onTiledState: (SubSamplingImageState) -> Unit = {},
) {
    val context = LocalContext.current.applicationContext
    val currentLoader by rememberUpdatedState(loader)
    var retries by remember(item.key) { mutableIntStateOf(0) }
    var content by remember(item.key) { mutableStateOf<UisePreparedContent?>(null) }
    var progress by remember(item.key) { mutableStateOf<Float?>(null) }
    var loading by remember(item.key) { mutableStateOf(true) }
    var failure by remember(item.key) { mutableStateOf<UiseImageLoad.Failed?>(null) }

    LaunchedEffect(item.key, retries, load) {
        if (!load) return@LaunchedEffect
        loading = true
        progress = null
        failure = null
        try {
            currentLoader.load(item, userRetry = retries > 0).collect { load ->
                when (load) {
                    is UiseImageLoad.Progress -> progress = load.fraction
                    is UiseImageLoad.Ready -> {
                        content = prepareUiseContent(context, load.content)
                        loading = !load.isFinal
                        failure = null
                    }
                    is UiseImageLoad.Failed -> {
                        loading = false
                        failure = load
                    }
                }
            }
            // A loader that ends without a final picture would otherwise spin for ever.
            if (loading) {
                loading = false
                failure = UiseImageLoad.Failed()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            loading = false
            failure = UiseImageLoad.Failed()
        }
    }

    val shown = content
    val animated = (shown as? UisePreparedContent.Painted)?.painter as? UiseAnimatedPainter
    val currentOnAnimatedChange by rememberUpdatedState(onAnimatedChange)
    LaunchedEffect(animated != null) { currentOnAnimatedChange(animated != null) }
    if (animated != null) {
        DisposableEffect(animated) {
            animated.attach()
            onDispose { animated.detach() }
        }
        LaunchedEffect(animated, playing) { animated.setPlaying(playing) }
    }

    val placeholder = item.placeholder
    // The size the picture is drawn at. Without one from the caller, that of what there is to draw.
    val itemSize =
        if (item.width > 0 && item.height > 0) {
            Size(item.width.toFloat(), item.height.toFloat())
        } else {
            (shown as? UisePreparedContent.Painted)?.painter?.intrinsicSize
                ?: placeholder?.let { Size(it.width.toFloat(), it.height.toFloat()) }
                ?: Size.Zero
        }

    var viewport by remember { mutableStateOf(IntSize.Zero) }
    val currentItemSize by rememberUpdatedState(itemSize)
    val doubleTap = remember {
        DoubleClickToZoomListener { state, centroid ->
            if (state.contentTransformation.scaleMetadata.userZoom > 1.01f) {
                state.resetZoom()
            } else {
                state.zoomBy(uiseDoubleTapZoom(viewport.toSize(), currentItemSize), centroid)
            }
        }
    }

    var lastRotation by remember { mutableIntStateOf(rotation) }
    LaunchedEffect(rotation) {
        if (rotation != lastRotation) {
            lastRotation = rotation
            // Nothing to reset before the picture has been laid out.
            if (zoomState.zoomFraction != null) zoomState.resetZoom(snap())
        }
    }

    // Tiles apply the zoom themselves, and telephoto turns the zoomable's own transform off for them in an effect,
    // after this composition has built the zoomable with it: that frame would draw the picture transformed twice,
    // smaller and lower than the placeholder it replaces. So it is set here, before the zoomable reads it, and again
    // after the effects, whose disposal puts back the value it found.
    val autoApply = shown !is UisePreparedContent.Tiled
    if (zoomState.autoApplyTransformations != autoApply) zoomState.autoApplyTransformations = autoApply
    SideEffect { if (zoomState.autoApplyTransformations != autoApply) zoomState.autoApplyTransformations = autoApply }

    val description = item.caption ?: item.title ?: stringResource(R.string.uise_viewer_image)

    Box(modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize()
                .quarterTurned(rotation)
                .onSizeChanged { viewport = it }
                .zoomable(zoomState, onClick = { onTap() }, onDoubleClick = doubleTap)
                .testTag(UisePageTag)
                .semantics { contentDescription = description },
        ) {
            when (shown) {
                is UisePreparedContent.Tiled ->
                    TiledLayer(
                        source = shown.source,
                        zoomState = zoomState,
                        onState = onTiledState,
                        onFailed = {
                            loading = false
                            failure = UiseImageLoad.Failed()
                        },
                    )
                is UisePreparedContent.Painted -> PaintedLayer(shown.painter, itemSize, zoomState)
                null ->
                    if (placeholder != null) {
                        PaintedLayer(remember(placeholder) { BitmapPainter(placeholder) }, itemSize, zoomState)
                    }
            }
        }

        // Counted from the start of the load, so that one still going when the viewer has opened shows at once.
        var spinnerDue by remember(item.key) { mutableStateOf(false) }
        LaunchedEffect(loading) {
            spinnerDue = false
            if (loading) {
                delay(UiseSpinnerDelayMillis)
                spinnerDue = true
            }
        }
        val failed = failure
        if (showStatus && failed != null) {
            LoadFailed(failed.message, onRetry = { retries++ }, modifier = Modifier.align(Alignment.Center))
        } else if (showStatus && loading && spinnerDue) {
            UiseViewerLoading(progress, Modifier.align(Alignment.Center))
        }
    }
}

@Composable
private fun PaintedLayer(painter: Painter, itemSize: Size, zoomState: ZoomableState) {
    if (itemSize.isEmpty()) return
    SideEffect { zoomState.setContentLocation(ZoomableContentLocation.scaledInsideAndCenterAligned(itemSize)) }
    Canvas(Modifier.fillMaxSize()) { drawCovering(painter, insideRect(size, itemSize)) }
}

@Composable
private fun TiledLayer(
    source: SubSamplingImageSource,
    zoomState: ZoomableState,
    onState: (SubSamplingImageState) -> Unit,
    onFailed: () -> Unit,
) {
    val currentOnFailed by rememberUpdatedState(onFailed)
    val reporter = remember {
        object : SubSamplingImageErrorReporter {
            override fun onImageLoadingFailed(e: IOException, imageSource: SubSamplingImageSource) {
                currentOnFailed()
            }
        }
    }
    val state = rememberSubSamplingImageState(source, zoomState, errorReporter = reporter)
    SideEffect { onState(state) }
    SubSamplingImage(state, contentDescription = null, modifier = Modifier.fillMaxSize())
}

/** Where a picture of [content] size lies when it is shown whole and not enlarged. */
private fun insideRect(viewport: Size, content: Size): Rect {
    val scale = min(1f, min(viewport.width / content.width, viewport.height / content.height))
    val size = content * scale
    return Rect(Offset((viewport.width - size.width) / 2f, (viewport.height - size.height) / 2f), size)
}

/** Draws [painter] so that it covers [rect] and keeps its shape; what sticks out is cut. */
private fun DrawScope.drawCovering(painter: Painter, rect: Rect) {
    val source = painter.intrinsicSize
    val size =
        if (source.width > 0f && source.height > 0f) {
            source * max(rect.width / source.width, rect.height / source.height)
        } else {
            rect.size
        }
    clipRect(rect.left, rect.top, rect.right, rect.bottom) {
        translate(rect.center.x - size.width / 2f, rect.center.y - size.height / 2f) {
            with(painter) { draw(size) }
        }
    }
}

/** Turns the content by [degrees], a multiple of 90, and lays it out in the turned space. */
private fun Modifier.quarterTurned(degrees: Int): Modifier {
    val turned = Math.floorMod(degrees, 180) != 0
    return layout { measurable, constraints ->
        val childConstraints =
            if (turned) Constraints.fixed(constraints.maxHeight, constraints.maxWidth) else constraints
        val placeable = measurable.measure(childConstraints)
        val width = if (turned) constraints.maxWidth else placeable.width
        val height = if (turned) constraints.maxHeight else placeable.height
        layout(width, height) {
            placeable.place((width - placeable.width) / 2, (height - placeable.height) / 2)
        }
    }.graphicsLayer { rotationZ = degrees.toFloat() }
}

@Composable
internal fun UiseViewerLoading(progress: Float?, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.uise_viewer_loading)
    Box(
        modifier
            .size(UiseTheme.spacing.xxxl)
            .clip(CircleShape)
            .background(UiseViewerColors.Scrim)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        val indicator = Modifier.padding(UiseTheme.spacing.sm)
        if (progress != null) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = indicator,
                color = UiseViewerColors.Content,
                trackColor = UiseViewerColors.Scrim,
            )
        } else {
            CircularProgressIndicator(modifier = indicator, color = UiseViewerColors.Content)
        }
    }
}

@Composable
private fun LoadFailed(message: String?, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .padding(UiseTheme.spacing.xl)
            .clip(UiseTheme.shapes.mediumShape)
            .background(UiseViewerColors.Scrim)
            .padding(UiseTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(UiseTheme.spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = message ?: stringResource(R.string.uise_viewer_load_failed),
            color = UiseViewerColors.Content,
            textAlign = TextAlign.Center,
        )
        OutlinedButton(
            onClick = onRetry,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = UiseViewerColors.Content),
            border = BorderStroke(ButtonDefaults.outlinedButtonBorder().width, UiseViewerColors.Content),
        ) {
            Text(stringResource(R.string.uise_viewer_retry))
        }
    }
}
