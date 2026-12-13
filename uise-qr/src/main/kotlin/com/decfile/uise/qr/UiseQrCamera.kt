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

package com.decfile.uise.qr

import android.content.Context
import android.util.Size
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.TorchState
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.Observer
import java.util.concurrent.ExecutorService
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.awaitCancellation

/**
 * The wish for the analysed frames. A dense code on a laptop screen, seen from a hand's length, gets about three pixels
 * per module at 1080p, which is too few with a camera's blur; 4K doubles that. A camera without 4K frames gives the next
 * lower size.
 */
private val ANALYSIS_SIZE = Size(3840, 2160)

/** The camera behind [UiseQrScanner]: a preview and the decoding of its frames. */
@Stable
internal class UiseQrCamera {
    /** Whether the torch is on, or null when there is none. */
    var torchOn: Boolean? by mutableStateOf(null)
        private set

    var canSwitch: Boolean by mutableStateOf(false)
        private set

    private var control: androidx.camera.core.CameraControl? = null

    fun toggleTorch() {
        val on = torchOn ?: return
        control?.enableTorch(!on)
    }

    /**
     * Runs the camera until the calling coroutine is cancelled. Call it on the main thread.
     *
     * @param onFound called on the main thread for each frame with a code.
     * @param onError called when the camera cannot be used.
     */
    suspend fun run(
        context: Context,
        lifecycleOwner: LifecycleOwner,
        view: PreviewView,
        front: Boolean,
        analysisThread: ExecutorService,
        decoder: () -> UiseQrDecoder,
        onFound: (UiseQrResult, UiseQrFound) -> Unit,
        onError: () -> Unit,
    ) {
        val aspect = AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
        val preview =
            Preview.Builder()
                .setResolutionSelector(ResolutionSelector.Builder().setAspectRatioStrategy(aspect).build())
                .build()
        val analysis =
            ImageAnalysis.Builder()
                .setResolutionSelector(
                    ResolutionSelector.Builder()
                        .setAspectRatioStrategy(aspect)
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                ANALYSIS_SIZE,
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
                            ),
                        )
                        .build(),
                )
                // Frames that arrive while one is being decoded are dropped.
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

        var provider: ProcessCameraProvider? = null
        var info: CameraInfo? = null
        val torchObserver = Observer<Int> { torchOn = it == TorchState.ON }
        val stateObserver =
            Observer<CameraState> { if (it.error?.type == CameraState.ErrorType.CRITICAL) onError() }
        var running = true
        try {
            val cameras = ProcessCameraProvider.awaitInstance(context)
            provider = cameras
            val hasBack = cameras.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
            val hasFront = cameras.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
            canSwitch = hasBack && hasFront
            val selector =
                when {
                    front && hasFront -> CameraSelector.DEFAULT_FRONT_CAMERA
                    hasBack -> CameraSelector.DEFAULT_BACK_CAMERA
                    hasFront -> CameraSelector.DEFAULT_FRONT_CAMERA
                    // For example an external camera only.
                    else -> cameras.availableCameraInfos.first().cameraSelector
                }

            val main = ContextCompat.getMainExecutor(context)
            var luminance = ByteArray(0)
            var mirrored = false
            preview.surfaceProvider = view.surfaceProvider
            analysis.setAnalyzer(analysisThread) { frame ->
                frame.use {
                    val plane = it.planes[0]
                    val buffer = plane.buffer
                    // Whole rows, so that a decoder can take the array as it is.
                    val size = plane.rowStride * it.height
                    if (luminance.size != size) luminance = ByteArray(size)
                    buffer.get(luminance, 0, minOf(buffer.remaining(), size))
                    val detection =
                        decoder().decode(UiseQrImage(luminance, it.width, it.height, plane.rowStride)) ?: return@use
                    val found = it.foundAt(detection, mirrored)
                    main.execute { if (running) onFound(detection.result, found) }
                }
            }

            val camera = cameras.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
            info = camera.cameraInfo
            control = camera.cameraControl
            mirrored = camera.cameraInfo.lensFacing == CameraSelector.LENS_FACING_FRONT
            camera.cameraInfo.cameraState.observe(lifecycleOwner, stateObserver)
            if (camera.cameraInfo.hasFlashUnit()) {
                camera.cameraInfo.torchState.observe(lifecycleOwner, torchObserver)
            }
            awaitCancellation()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // The camera library reports a camera that is missing, busy or forbidden in several ways.
            onError()
        } finally {
            running = false
            info?.cameraState?.removeObserver(stateObserver)
            info?.torchState?.removeObserver(torchObserver)
            analysis.clearAnalyzer()
            // Only what was bound here: the app may use the camera elsewhere.
            provider?.unbind(preview, analysis)
            control = null
            torchOn = null
        }
    }
}

private fun ImageProxy.foundAt(detection: UiseQrDetection, mirrored: Boolean): UiseQrFound =
    UiseQrFound(detection.corners, width, height, imageInfo.rotationDegrees, mirrored)
