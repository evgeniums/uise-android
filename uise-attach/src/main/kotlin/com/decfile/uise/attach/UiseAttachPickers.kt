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

package com.decfile.uise.attach

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Where items come from. */
enum class UiseAttachSource {
    /** The system's picker of photos and videos. */
    Photos,
    /** The system's picker of documents. */
    File,
    /** A camera app. */
    Camera,
}

/**
 * Where a camera app writes its shots. [authority] is that of a `FileProvider` of the app, whose paths cover
 * [directory].
 */
@Immutable
class UiseCameraTarget
internal constructor(
    val authority: String,
    val directory: (Context) -> File,
    internal val uriFor: (Context, File) -> Uri,
) {
    constructor(
        authority: String,
        directory: (Context) -> File = { File(it.cacheDir, "uise-attach") },
    ) : this(authority, directory, { context, file -> FileProvider.getUriForFile(context, authority, file) })
}

/** What came of asking for items. */
@Immutable
sealed interface UiseAttachPickResult {
    /** [items] were picked; [unreadable] more could not be opened and are not among them. */
    data class Items(val items: List<UiseAttachItem>, val unreadable: Int = 0) : UiseAttachPickResult

    /** The user came back without picking anything. */
    data object Cancelled : UiseAttachPickResult

    /** The camera permission was not granted; [permanently]: only the app's settings can change that. */
    data class CameraDenied(val permanently: Boolean) : UiseAttachPickResult

    /** No app could be started, or nothing of what was picked could be opened. */
    data object Failed : UiseAttachPickResult
}

/** Starts the system's pickers and camera. */
@Stable
class UiseAttachPickers
internal constructor(private val start: (UiseAttachSource) -> Unit, private val forget: () -> Unit) {
    fun launch(source: UiseAttachSource) = start(source)

    /** Drops a pick that is still being read. */
    internal fun abandon() = forget()
}

/** The key of a camera shot, which marks the file as one this library made. */
private const val ShotKeyPrefix = "uise-shot:"

internal fun UiseAttachItem.isOwnShot(): Boolean = key == "$ShotKeyPrefix$uri"

internal fun UiseAttachItem.asOwnShot(): UiseAttachItem = copy(key = "$ShotKeyPrefix$uri")

/** The platform's picker takes no larger number. */
private const val PickerMaximum = 100

/** The Photo Picker for up to as many photos and videos as the input says. */
internal class UisePickVisuals : ActivityResultContract<Int, List<Uri>>() {
    private val unbounded = ActivityResultContracts.PickMultipleVisualMedia()

    override fun createIntent(context: Context, input: Int): Intent {
        val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
        return when {
            // The picker of several refuses to be asked for one.
            input <= 1 -> ActivityResultContracts.PickVisualMedia().createIntent(context, request)
            input < PickerMaximum -> ActivityResultContracts.PickMultipleVisualMedia(input).createIntent(context, request)
            else -> unbounded.createIntent(context, request)
        }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): List<Uri> = unbounded.parseResult(resultCode, intent)
}

/**
 * The pickers of the system and the camera. Call it from a composable that stays on screen while they are up:
 * their results come back to it, also after a rotation or after the process was killed behind them.
 *
 * Read access to what was picked is kept for as long as the app holds it; give it up with
 * [uiseReleaseAttachAccess] when the items are done with.
 *
 * @param camera where shots are written; without it the camera cannot be used
 * @param remaining how many more items fit, which the Photo Picker is told. The others cannot be limited, so the
 *   limit still has to be checked when the items arrive
 */
@Composable
fun rememberUiseAttachPickers(
    camera: UiseCameraTarget?,
    remaining: () -> Int,
    onResult: (UiseAttachPickResult) -> Unit,
): UiseAttachPickers {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val currentCamera by rememberUpdatedState(camera)
    val currentRemaining by rememberUpdatedState(remaining)
    val currentOnResult by rememberUpdatedState(onResult)

    // What has been picked and is still to be read, and the file a camera is writing. All saved.
    var reading by rememberSaveable { mutableStateOf<ArrayList<String>?>(null) }
    var readingShot by rememberSaveable { mutableStateOf(false) }
    var shotUri by rememberSaveable { mutableStateOf<String?>(null) }
    var shotPath by rememberSaveable { mutableStateOf<String?>(null) }

    fun picked(uris: List<Uri>) {
        if (uris.isEmpty()) {
            currentOnResult(UiseAttachPickResult.Cancelled)
            return
        }
        // Now, while the grant that came with the result is certainly there.
        uris.forEach { uri ->
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        readingShot = false
        reading = ArrayList(uris.map(Uri::toString))
    }

    LaunchedEffect(reading) {
        val uris = reading ?: return@LaunchedEffect
        val items = uris.mapNotNull { readUiseAttachItem(context, Uri.parse(it)) }
        val shot = readingShot
        reading = null
        currentOnResult(
            if (items.isEmpty()) {
                UiseAttachPickResult.Failed
            } else {
                UiseAttachPickResult.Items(
                    items = if (shot) items.map { it.asOwnShot() } else items,
                    unreadable = uris.size - items.size,
                )
            }
        )
    }

    val visuals = remember { UisePickVisuals() }
    val openDocuments = remember { ActivityResultContracts.OpenMultipleDocuments() }
    val takePicture = remember { ActivityResultContracts.TakePicture() }
    val requestPermission = remember { ActivityResultContracts.RequestPermission() }

    val media = rememberLauncherForActivityResult(visuals) { picked(it) }
    val documents = rememberLauncherForActivityResult(openDocuments) { picked(it) }
    val take =
        rememberLauncherForActivityResult(takePicture) { taken ->
            val uri = shotUri
            val path = shotPath
            shotUri = null
            shotPath = null
            if (taken && uri != null) {
                readingShot = true
                reading = arrayListOf(uri)
            } else {
                path?.let { File(it).delete() }
                currentOnResult(UiseAttachPickResult.Cancelled)
            }
        }

    fun shoot() {
        val target = currentCamera ?: return
        var file: File? = null
        runCatching {
                val shot = newShotFile(target.directory(context).apply { mkdirs() })
                file = shot
                val uri = target.uriFor(context, shot)
                shotUri = uri.toString()
                shotPath = shot.path
                take.launch(uri)
            }
            .onFailure {
                file?.delete()
                shotUri = null
                shotPath = null
                currentOnResult(UiseAttachPickResult.Failed)
            }
    }

    val permission =
        rememberLauncherForActivityResult(requestPermission) { granted ->
            if (granted) {
                shoot()
            } else {
                val askAgain =
                    activity != null &&
                        ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
                currentOnResult(UiseAttachPickResult.CameraDenied(permanently = !askAgain))
            }
        }

    return remember(media, documents, permission) {
        UiseAttachPickers(
            start = { source ->
                runCatching {
                        when (source) {
                            UiseAttachSource.Photos -> media.launch(maxOf(1, currentRemaining()))
                            UiseAttachSource.File -> documents.launch(arrayOf("*/*"))
                            UiseAttachSource.Camera -> {
                                val granted =
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                                        PackageManager.PERMISSION_GRANTED
                                when (uiseCameraStep(context.declaresCamera(), granted)) {
                                    UiseCameraStep.AskPermission -> permission.launch(Manifest.permission.CAMERA)
                                    UiseCameraStep.Shoot -> shoot()
                                }
                            }
                        }
                    }
                    .onFailure { currentOnResult(UiseAttachPickResult.Failed) }
            },
            forget = { reading = null },
        )
    }
}

@Suppress("DEPRECATION") // The replacement needs Android 13.
private fun Context.declaresCamera(): Boolean =
    runCatching {
            packageManager
                .getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
                .requestedPermissions
                ?.contains(Manifest.permission.CAMERA) == true
        }
        .getOrDefault(false)

private fun newShotFile(directory: File): File {
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    var file = File(directory, "IMG_$stamp.jpg")
    var copy = 2
    while (file.exists()) file = File(directory, "IMG_${stamp}_${copy++}.jpg")
    return file
}
