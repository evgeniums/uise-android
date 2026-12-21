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

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.concurrent.Executors
import kotlinx.coroutines.launch

/**
 * A QR code scanner: the camera with a viewfinder, the torch, a switch between the cameras, a code read from
 * an image of the gallery, and everything around the camera permission. It needs a bounded size.
 *
 * After a result it pauses, see [UiseQrScannerState]. The module's manifest declares the camera permission.
 *
 * @param onResult called on the main thread with the content of a code.
 * @param decoder reads the frames and the picked images.
 * @param imagePick whether to offer reading a code from an image.
 * @param isPartial tells a code that is only a piece of something bigger (see [UiseQrParts]). Such a result is
 *   delivered through [onResult] as any other, but the camera keeps running and nothing is frozen on the screen, so
 *   that the next piece can be read. The same piece is delivered again while the camera sees it, so the receiver
 *   must take repeats.
 */
@Composable
fun UiseQrScanner(
    onResult: (UiseQrResult) -> Unit,
    modifier: Modifier = Modifier,
    state: UiseQrScannerState = rememberUiseQrScannerState(),
    decoder: UiseQrDecoder = UiseZxingCppQrDecoder,
    imagePick: Boolean = true,
    isPartial: (UiseQrResult) -> Boolean = { false },
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val orientation = LocalConfiguration.current.orientation
    val scope = rememberCoroutineScope()
    val currentOnResult by rememberUpdatedState(onResult)
    val currentDecoder by rememberUpdatedState(decoder)
    val currentIsPartial by rememberUpdatedState(isPartial)

    val hasCamera = remember { context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
    var askedBefore by rememberSaveable { mutableStateOf(false) }
    var permission by remember { mutableStateOf(permissionStatus(context, activity, askedBefore)) }
    var cameraFailed by remember { mutableStateOf(false) }

    // The user may come back from the system settings, and a busy camera may be free again.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        permission = permissionStatus(context, activity, askedBefore)
        cameraFailed = false
    }
    val askPermission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            askedBefore = true
            permission = permissionStatus(context, activity, askedBefore)
        }

    var found by remember { mutableStateOf<UiseQrFound?>(null) }
    var still by remember { mutableStateOf<Bitmap?>(null) }
    var readingImage by remember { mutableStateOf(false) }
    var imageNotRecognized by remember { mutableStateOf(false) }
    val pickImage =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
            if (uri == null) {
                readingImage = false
                return@rememberLauncherForActivityResult
            }
            readingImage = true
            scope.launch {
                val result = uiseDecodeQrFromImage(context, uri, currentDecoder)
                readingImage = false
                if (result == null) {
                    imageNotRecognized = true
                } else {
                    state.takeImageResult()
                    // What the camera saw last has nothing to do with this result.
                    still = null
                    found = null
                    currentOnResult(result)
                }
            }
        }

    val status =
        when {
            !hasCamera -> UiseQrScannerStatus.NoCamera
            permission != UiseQrScannerStatus.Scanning -> permission
            cameraFailed -> UiseQrScannerStatus.CameraError
            else -> UiseQrScannerStatus.Scanning
        }

    val camera = remember { UiseQrCamera() }
    val analysisThread = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(analysisThread) { onDispose { analysisThread.shutdown() } }
    val previewView =
        remember {
            PreviewView(context).apply {
                // A texture, so that it can be clipped, drawn over and copied.
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
        }

    var front by rememberSaveable { mutableStateOf(false) }

    val running = status == UiseQrScannerStatus.Scanning && state.active && !state.paused
    LaunchedEffect(running, front, lifecycleOwner, orientation) {
        if (!running) return@LaunchedEffect
        found = null
        still = null
        imageNotRecognized = false
        camera.run(
            context = context,
            lifecycleOwner = lifecycleOwner,
            view = previewView,
            front = front,
            analysisThread = analysisThread,
            decoder = { currentDecoder },
            onFound = { result, at ->
                if (!readingImage) {
                    if (currentIsPartial(result)) {
                        if (state.takeCameraResult(pause = false)) currentOnResult(result)
                    } else if (state.takeCameraResult()) {
                        // What the camera saw stays on screen after it is switched off.
                        still = previewView.bitmap
                        found = at
                        currentOnResult(result)
                    }
                }
            },
            onError = { cameraFailed = true },
        )
    }

    UiseQrScannerLayout(
        state =
            UiseQrScannerUiState(
                status = status,
                torchOn = camera.torchOn,
                canSwitchCamera = running && camera.canSwitch,
                canPickImage = imagePick,
                found = found.takeIf { state.paused },
                imageNotRecognized = imageNotRecognized,
            ),
        modifier = modifier,
        onToggleTorch = camera::toggleTorch,
        onSwitchCamera = { front = !front },
        onPickImage = {
            readingImage = true
            imageNotRecognized = false
            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onAllowCamera = { askPermission.launch(Manifest.permission.CAMERA) },
        onOpenSettings = {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        },
    ) {
        if (running) {
            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        } else if (state.paused) {
            still?.let {
                Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
            }
        }
    }
}

private fun permissionStatus(context: Context, activity: Activity?, askedBefore: Boolean): UiseQrScannerStatus =
    cameraPermissionStatus(
        granted =
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        askedBefore = askedBefore,
        showRationale =
            activity != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA),
    )
