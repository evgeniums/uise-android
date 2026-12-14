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

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.res.stringResource
import com.decfile.uise.theme.UiseMotion
import com.decfile.uise.theme.UiseTheme
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.launch
import me.saket.telephoto.ExperimentalTelephotoApi
import me.saket.telephoto.flick.FlickToDismiss
import me.saket.telephoto.flick.FlickToDismissState
import me.saket.telephoto.flick.rememberFlickToDismissState
import me.saket.telephoto.zoomable.ZoomableState

internal const val UiseViewerTag = "uise-viewer"

/** The page keys of the loading pages at the two ends. They hold a character no caller key should have. */
private const val EdgeBeforeKey = "\u0000uise-viewer-more-before"
private const val EdgeAfterKey = "\u0000uise-viewer-more-after"

/** How many pages on each side of the one on screen stay loaded, as on the desktop. */
internal const val UiseViewerActiveRadius = 2

/**
 * A full-screen viewer of [items]: pinch, double tap and pan to zoom, swipe to the next and previous picture.
 * A tap shows and hides the bars, which hold the title, subtitle and caption of the picture, a strip of the
 * pictures next to it, [actions] and a button to turn it.
 *
 * The pictures come from [loader] while they are within two pages of the one on screen; [UiseViewerItem.
 * placeholder] is shown until then. The caller owns the list: when the picture on screen gets near an end
 * that [hasMoreBefore] or [hasMoreAfter] says has more, [onLoadMore] is called, once until the picture at that
 * end changes or ten seconds pass. That end shows a loading page meanwhile. The caller adds the pictures to
 * the list and may drop others far from the one on screen to bound it; the picture on screen stays.
 *
 * [firstPosition] is the place of the first item in the whole sequence, counting from 0, and [totalCount] the
 * length of it; with the latter the bar shows "3 of 40".
 *
 * The viewer opens by growing the picture out of its thumbnail and closes by shrinking it back, when
 * [originBounds] gives the bounds of the thumbnail of a key on screen (see [uiseScreenBounds]); otherwise, or
 * when the thumbnail is off screen, it fades. A thumbnail that is not laid out, such as one a lazy list has
 * dropped, must give null, since its last bounds are stale. It closes with the close button, Back, or a swipe
 * of the picture up or down; then [onDismiss] is called, and the caller removes the viewer.
 * [UiseImageViewerDialog] shows it in a window of its own without the system bars.
 */
@OptIn(ExperimentalTelephotoApi::class)
@Composable
fun UiseImageViewer(
    items: List<UiseViewerItem>,
    loader: UiseImageLoader,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    state: UiseImageViewerState = rememberUiseImageViewerState(items.firstOrNull()?.key),
    hasMoreBefore: Boolean = false,
    hasMoreAfter: Boolean = false,
    onLoadMore: (UiseViewerDirection) -> Unit = {},
    firstPosition: Long = 0,
    totalCount: Long? = null,
    actions: (UiseViewerItem) -> List<UiseViewerAction> = { emptyList() },
    stripScope: UiseViewerStripScope = UiseViewerStripScope.Album,
    upscaleSmallImages: Boolean = true,
    originBounds: (Any) -> Rect? = { null },
) {
    val before = if (hasMoreBefore) 1 else 0
    val pageCount = items.size + before + if (hasMoreAfter) 1 else 0
    val current by rememberUpdatedState(Pages(items, before, hasMoreAfter))

    val initialIndex = items.indexOfFirst { it.key == state.currentKey }.coerceAtLeast(0)
    val pager = rememberPagerState(initialPage = initialIndex + before) { current.count }

    // The picture on screen follows the page the pager settles on; a new one is not turned.
    LaunchedEffect(pager, state) {
        snapshotFlow { current.itemAt(pager.settledPage)?.key }
            .collect { key ->
                if (key != null && key != state.currentKey) {
                    state.currentKey = key
                    state.rotation = 0
                }
            }
    }

    // A user who reached a loading page moves on by one picture once they arrive.
    var waitingAt by remember { mutableStateOf<Pair<UiseViewerDirection, Any>?>(null) }
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }
            .collect { page ->
                val pages = current
                val key = state.currentKey ?: return@collect
                waitingAt =
                    when {
                        pages.isBeforeEdge(page) -> UiseViewerDirection.Before to key
                        pages.isAfterEdge(page) -> UiseViewerDirection.After to key
                        else -> null
                    }
            }
    }
    // Pictures added or dropped before the one on screen do not move it: the pager keeps its page by key.
    LaunchedEffect(items, hasMoreBefore, hasMoreAfter) {
        val waiting = waitingAt
        val pages = current
        if (waiting != null) {
            val (direction, neighbour) = waiting
            val index = items.indexOfFirst { it.key == neighbour }
            val next = if (direction == UiseViewerDirection.After) index + 1 else index - 1
            val noMore = if (direction == UiseViewerDirection.After) !hasMoreAfter else !hasMoreBefore
            when {
                index >= 0 && next in items.indices -> {
                    waitingAt = null
                    pager.animateScrollToPage(pages.pageOf(next), animationSpec = snap())
                }
                noMore -> {
                    waitingAt = null
                    if (index >= 0) pager.animateScrollToPage(pages.pageOf(index))
                }
            }
        }
    }

    val select = state.selectRequest
    LaunchedEffect(select) {
        if (select != null) {
            val index = current.items.indexOfFirst { it.key == select }
            if (index >= 0) pager.animateScrollToPage(current.pageOf(index))
            state.selectRequest = null
        }
    }

    val currentIndex = items.indexOfFirst { it.key == state.currentKey }
    val paging = remember { UiseViewerPaging() }
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(currentIndex, items.size, items.firstOrNull()?.key, items.lastOrNull()?.key, hasMoreBefore, hasMoreAfter) {
        while (true) {
            paging
                .due(
                    index = currentIndex.coerceAtLeast(0),
                    size = items.size,
                    firstKey = items.firstOrNull()?.key,
                    lastKey = items.lastOrNull()?.key,
                    hasMoreBefore = hasMoreBefore,
                    hasMoreAfter = hasMoreAfter,
                )
                .forEach { currentOnLoadMore(it) }
            delay(UiseViewerPaging.RearmMillis)
            paging.expire()
        }
    }

    val animatedKeys = remember { mutableStateMapOf<Any, Boolean>() }
    val zoomStates = remember { mutableStateMapOf<Any, ZoomableState>() }
    val flickStates = remember { mutableStateMapOf<Any, FlickToDismissState>() }
    val currentItem = items.getOrNull(currentIndex)

    // 0 while the picture is in its thumbnail, 1 when it is open. Once open, it stays so after a recreation.
    var opened by rememberSaveable { mutableStateOf(false) }
    val inspection = LocalInspectionMode.current
    val motion = UiseTheme.motion
    // Without animations it is open from the first frame.
    val appear = remember { Animatable(if (opened || inspection || !motion.enabled) 1f else 0f) }
    // Whether the picture moves from and to its thumbnail. Not after a recreation: then it is open already.
    var fromThumbnail by remember { mutableStateOf(!opened) }
    var closing by remember { mutableStateOf(false) }
    var viewerOffset by remember { mutableStateOf(Offset.Zero) }
    var viewerSize by remember { mutableStateOf(IntSize.Zero) }
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    // Every way of closing ends here, once. A close that never reaches it leaves an invisible viewer that takes
    // every touch, so it must not depend on an animation or an effect that something else can cancel.
    val dismissed = remember { BooleanArray(1) }
    val dismiss: () -> Unit = {
        if (!dismissed[0]) {
            dismissed[0] = true
            currentOnDismiss()
        }
    }
    val windowInfo = LocalWindowInfo.current
    LaunchedEffect(Unit) {
        if (!opened && motion.enabled) {
            // Start the move once the picture is measured and the window is on screen (a new window gets the focus
            // when it shows), so that none of it is lost. Without animations there is nothing to lose.
            withTimeoutOrNull(OpenWaitMillis) {
                snapshotFlow {
                        windowInfo.isWindowFocused && state.currentKey?.let { zoomStates[it] }?.zoomFraction != null
                    }
                    .first { it }
            }
        }
        // A close that began meanwhile owns the animation: opening now would cancel it.
        if (!closing) {
            appear.animateTo(1f, moveSpec(motion, motion.durationLong))
            opened = true
        }
    }

    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        if (!closing) {
            closing = true
            scope.launch {
                try {
                    val key = state.currentKey
                    state.rotation = 0
                    key?.let { zoomStates[it] }?.let { if (it.zoomFraction != null) it.resetZoom(snap()) }
                    fromThumbnail = true
                    appear.animateTo(0f, moveSpec(motion, motion.durationMedium))
                } finally {
                    dismiss()
                }
            }
        }
    }
    BackHandler(enabled = !closing) { close() }

    // The system bars go while the viewer is open and come back as it starts to close, when the backdrop covers
    // the screen behind: that screen moves when they do.
    val systemBars = LocalUiseViewerSystemBars.current
    if (systemBars != null) {
        LaunchedEffect(systemBars) {
            snapshotFlow { appear.value == 1f && !closing }.distinctUntilChanged().collect { systemBars(it) }
        }
    }

    // How far the picture on screen has been flicked away, from 0 to 1.
    val flicked = currentItem?.let { flickStates[it.key] }?.offsetFraction ?: 0f
    // Read at every frame of the move: the thumbnail may move meanwhile, for example when the system bars come back.
    val transition = {
        val origin = if (fromThumbnail) state.currentKey?.let(originBounds) else null
        transitionGeometry(origin, viewerOffset, viewerSize.toSize(), currentItem, state.rotation, upscaleSmallImages)
    }
    val settledControls = appear.value == 1f && !closing && flicked == 0f

    Box(
        modifier
            .fillMaxSize()
            .onGloballyPositioned {
                viewerOffset = it.positionOnScreen()
                viewerSize = it.size
            }
            .testTag(UiseViewerTag)
    ) {
        Box(
            Modifier.matchParentSize()
                .graphicsLayer { alpha = appear.value * (1f - flicked) }
                .background(UiseViewerColors.Backdrop)
        )
        HorizontalPager(
            state = pager,
            modifier =
                Modifier.fillMaxSize()
                    .graphicsLayer { alpha = if (appear.value < 1f && transition() == null) appear.value else 1f }
                    .drawWithContent {
                        val move = if (appear.value < 1f) transition() else null
                        if (move == null) {
                            drawContent()
                        } else {
                            move.draw(this, appear.value) { drawContent() }
                        }
                    },
            userScrollEnabled = appear.value == 1f && !closing,
            beyondViewportPageCount = UiseViewerActiveRadius,
            pageSpacing = UiseTheme.spacing.lg,
            key = { page -> current.keyAt(page) },
        ) { page ->
            val item = current.itemAt(page)
            if (item == null) {
                Box(Modifier.fillMaxSize()) { UiseViewerLoading(null, Modifier.align(Alignment.Center)) }
            } else {
                val zoom = rememberUiseZoomState(upscaleSmallImages)
                val flick = rememberFlickToDismissState(dismissThresholdRatio = UiseFlickThreshold)
                val settled = page == pager.settledPage
                // A picture that is left is shown whole again when it comes back, as on the desktop.
                LaunchedEffect(settled) { if (!settled && zoom.zoomFraction != null) zoom.resetZoom(snap()) }
                DisposableEffect(item.key) {
                    zoomStates[item.key] = zoom
                    flickStates[item.key] = flick
                    onDispose {
                        animatedKeys.remove(item.key)
                        zoomStates.remove(item.key)
                        flickStates.remove(item.key)
                    }
                }
                // A picture flicked far enough flies off, and the viewer closes behind it. The wait runs in the
                // viewer's scope: the gesture state moves on to Dismissed when the fly-off ends, and an effect
                // keyed on it would be cancelled at that moment, before it could close the viewer.
                LaunchedEffect(flick) {
                    snapshotFlow { flick.gestureState }
                        .collect { gesture ->
                            when (gesture) {
                                is FlickToDismissState.GestureState.Dismissing ->
                                    if (!closing) {
                                        closing = true
                                        scope.launch {
                                            delay(gesture.animationDuration.inWholeMilliseconds)
                                            dismiss()
                                        }
                                    }
                                is FlickToDismissState.GestureState.Dismissed -> dismiss()
                                else -> Unit
                            }
                        }
                }
                val unzoomed = (zoom.zoomFraction ?: 0f) < 0.01f
                FlickToDismiss(state = flick, enabled = unzoomed && canFlick(appear.value, closing)) {
                    UiseZoomablePage(
                        item = item,
                        loader = loader,
                        rotation = if (item.key == state.currentKey) state.rotation else 0,
                        playing = settled && state.playing,
                        showStatus = appear.value == 1f && !closing,
                        // The pages next to it wait until the viewer has opened, so that the move runs smoothly.
                        load = opened || item.key == state.currentKey,
                        zoomState = zoom,
                        onTap = { state.controlsVisible = !state.controlsVisible },
                        onAnimatedChange = { animatedKeys[item.key] = it },
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = state.controlsVisible && settledControls,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = fadeIn(motion.short()),
            exit = fadeOut(motion.medium()),
        ) {
            val counter =
                if (totalCount != null && currentIndex >= 0) {
                    stringResource(R.string.uise_viewer_counter, firstPosition + currentIndex + 1, totalCount)
                } else {
                    null
                }
            val all = currentItem?.let(actions).orEmpty()
            UiseViewerTopBar(currentItem, counter, all.drop(UiseViewerBarActions), onClose = close)
        }
        AnimatedVisibility(
            visible = state.controlsVisible && settledControls,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn(motion.short()),
            exit = fadeOut(motion.medium()),
        ) {
            val range = uiseStripRange(items, currentIndex, stripScope)
            UiseViewerBottomBar(
                item = currentItem,
                barActions = currentItem?.let(actions).orEmpty().take(UiseViewerBarActions),
                animated = currentItem != null && animatedKeys[currentItem.key] == true,
                playing = state.playing,
                onPlayPause = { state.playing = !state.playing },
                onRotate = { state.rotate() },
                strip =
                    range?.let {
                        { UiseViewerStrip(items, it, currentIndex, onSelect = { item -> state.select(item.key) }) }
                    },
            )
        }
    }
}

/** The pages of a viewer: a loading page at each end that has more, and the pictures between them. */
private class Pages(val items: List<UiseViewerItem>, private val before: Int, hasMoreAfter: Boolean) {
    val count = items.size + before + if (hasMoreAfter) 1 else 0

    fun itemAt(page: Int): UiseViewerItem? = items.getOrNull(page - before)

    fun pageOf(index: Int) = index + before

    fun isBeforeEdge(page: Int) = before == 1 && page == 0

    fun isAfterEdge(page: Int) = page == items.size + before && page < count

    fun keyAt(page: Int): Any =
        itemAt(page)?.key ?: if (isBeforeEdge(page)) EdgeBeforeKey else EdgeAfterKey
}

/**
 * The move between a thumbnail and the open picture. It uses the standard curve: the emphasized ones of
 * [UiseMotion.enter] and [UiseMotion.exit] jump almost half the way in the first frame, which tears the
 * picture away from its thumbnail.
 */
private fun moveSpec(motion: UiseMotion, duration: Int): TweenSpec<Float> =
    tween(durationMillis = if (motion.enabled) duration else 0, easing = motion.standard)

/** The longest the opening waits for the picture to be ready to draw and the window to show. */
private const val OpenWaitMillis = 400L

/** How far, as a share of its height, a picture must be dragged before it is let go to close the viewer. */
internal const val UiseFlickThreshold = 0.25f

/** A picture can be flicked away once the viewer is open and until it starts to close. */
private fun canFlick(appear: Float, closing: Boolean) = appear == 1f && !closing

/**
 * The move between a thumbnail and the open picture: at 0 the picture covers the thumbnail and is cut to it,
 * at 1 it is fitted to the viewer.
 */
private class UiseViewerTransition(private val origin: Rect, private val fitted: Rect, private val viewport: Size) {
    fun draw(scope: androidx.compose.ui.graphics.drawscope.ContentDrawScope, progress: Float, content: () -> Unit) {
        val cover = max(origin.width / fitted.width, origin.height / fitted.height)
        val start = Rect(origin.center - Offset(fitted.width * cover / 2f, fitted.height * cover / 2f), fitted.size * cover)
        val image = lerp(start, fitted, progress)
        val clip = lerp(origin, Rect(Offset.Zero, viewport), progress)
        val scale = image.width / fitted.width
        with(scope) {
            clipRect(clip.left, clip.top, clip.right, clip.bottom) {
                withTransform({
                    translate(image.left - fitted.left * scale, image.top - fitted.top * scale)
                    scale(scale, scale, pivot = Offset.Zero)
                }) {
                    content()
                }
            }
        }
    }
}

/**
 * The geometry of the move, or null when there is no thumbnail to move from, or it is off screen: then the
 * viewer fades.
 */
private fun transitionGeometry(
    origin: Rect?,
    viewerOffset: Offset,
    viewport: Size,
    item: UiseViewerItem?,
    rotation: Int,
    upscale: Boolean,
): UiseViewerTransition? {
    if (origin == null || item == null || item.width <= 0 || item.height <= 0 || viewport.isEmpty()) return null
    if (origin.width <= 0f || origin.height <= 0f) return null
    val local = origin.translate(-viewerOffset)
    if (!local.overlaps(Rect(Offset.Zero, viewport))) return null
    val turned = Math.floorMod(rotation, 180) != 0
    val width = (if (turned) item.height else item.width).toFloat()
    val height = (if (turned) item.width else item.height).toFloat()
    var scale = min(viewport.width / width, viewport.height / height)
    if (!upscale) scale = min(scale, 1f)
    val size = Size(width * scale, height * scale)
    val fitted = Rect(Offset((viewport.width - size.width) / 2f, (viewport.height - size.height) / 2f), size)
    return UiseViewerTransition(local, fitted, viewport)
}

/** The bounds of a laid out element on screen, as [UiseImageViewer]'s `originBounds` wants them. */
fun androidx.compose.ui.layout.LayoutCoordinates.uiseScreenBounds(): Rect =
    Rect(positionOnScreen(), size.toSize())
