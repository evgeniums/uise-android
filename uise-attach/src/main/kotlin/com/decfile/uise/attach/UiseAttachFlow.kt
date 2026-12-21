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

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import java.io.File

/**
 * The whole way from asking for files to having them: the attach sheet, the pickers and the screen shown before
 * sending, drawn by [UiseAttachFlow]. It outlives a configuration change and the death of the process.
 */
@Stable
class UiseAttachController
internal constructor(
    private val context: Context,
    internal var options: UiseSendOptions,
    internal var limits: UiseSendLimits,
    camera: UiseCameraTarget?,
) {
    internal var camera by mutableStateOf(camera)

    /** The items and the comment of what is being put together; null when nothing is. */
    internal var session by mutableStateOf<UiseSendFilesState?>(null)
        private set

    internal var sheetOpen by mutableStateOf(false)
        private set

    internal var message by mutableStateOf<UiseAttachMessage?>(null)
        private set

    /**
     * Shows the attach sheet. [comment], such as the text already typed, goes into the comment field; it comes back
     * in [UiseSendFilesResult.Cancel] if nothing is sent.
     */
    fun openSheet(comment: String = "") {
        begin(comment)
        message = null
        sheetOpen = true
    }

    /**
     * Shows the send screen with [items] that no picker of this flow produced, such as those shared by another app
     * or pasted; they are added to those already listed. Too many of them show the sheet with a message.
     */
    fun open(items: List<UiseAttachItem>, comment: String = "") {
        val state = begin(comment)
        if (items.isEmpty()) {
            if (state.items.isEmpty()) sheetOpen = true
        } else {
            add(items, fromSheet = false)
        }
    }

    /** Puts the content of [edited] into the listed item of [key], which keeps its place and its name. */
    fun replaceImage(key: String, edited: UiseAttachItem) {
        val state = session ?: return
        val before = state.items.firstOrNull { it.key == key } ?: return
        state.replaceImage(key, edited)
        if (before.uri != edited.uri) release(listOf(before))
    }

    /** How many more items fit. */
    internal fun remaining(): Int = session?.remaining ?: Int.MAX_VALUE

    internal fun showSheet() {
        message = null
        sheetOpen = true
    }

    /** A source was chosen: what was said about the attempt before is over. */
    internal fun picking() {
        message = null
    }

    internal fun onPicked(result: UiseAttachPickResult) {
        if (session == null) {
            // It was given up while the picker was up.
            if (result is UiseAttachPickResult.Items) release(result.items)
            return
        }
        when (result) {
            is UiseAttachPickResult.Items -> {
                add(result.items, fromSheet = true)
                if (result.unreadable > 0) session?.unreadable = result.unreadable
            }
            UiseAttachPickResult.Cancelled -> Unit
            is UiseAttachPickResult.CameraDenied -> message = UiseAttachMessage.CameraDenied(result.permanently)
            UiseAttachPickResult.Failed -> message = UiseAttachMessage.Failed
        }
    }

    /** The sheet was closed. Returns how the flow ended, or null when the send screen is still there. */
    internal fun dismissSheet(): UiseSendFilesResult? {
        sheetOpen = false
        message = null
        val state = session ?: return null
        if (state.items.isNotEmpty()) return null
        session = null
        return UiseSendFilesResult.Cancel(state.comment.text)
    }

    /** The send screen ended. */
    internal fun finish(result: UiseSendFilesResult) {
        // What is sent stays readable: it is the caller's now.
        if (result is UiseSendFilesResult.Cancel) session?.let { uiseReleaseAttachAccess(context, it.items) }
        session = null
        sheetOpen = false
        message = null
    }

    private fun begin(comment: String): UiseSendFilesState {
        val current = session
        if (current != null) {
            if (current.comment.text.isEmpty() && comment.isNotEmpty()) current.comment = typed(comment)
            return current
        }
        return UiseSendFilesState(limits, options, typed(comment)).also(::adopt)
    }

    private fun typed(comment: String) = TextFieldValue(comment, TextRange(comment.length))

    private fun adopt(state: UiseSendFilesState) {
        state.onRemoved = { release(listOf(it)) }
        session = state
    }

    private fun add(items: List<UiseAttachItem>, fromSheet: Boolean) {
        val state = session ?: return
        when (val result = state.add(items)) {
            is UiseAddResult.Added -> {
                message = null
                sheetOpen = false
            }
            is UiseAddResult.TooMany -> {
                release(items)
                // With nothing listed there is no screen to say it on.
                if (fromSheet || state.items.isEmpty()) {
                    state.rejected = null
                    message = UiseAttachMessage.TooMany(state.limits.maxItems, result.rejected)
                    sheetOpen = true
                }
            }
        }
    }

    /** Gives up what of [items] is no longer listed. */
    private fun release(items: List<UiseAttachItem>) {
        val listed = session?.items.orEmpty().mapTo(HashSet()) { it.uri }
        uiseReleaseAttachAccess(context, items.filterNot { it.uri in listed })
    }

    internal companion object {
        fun saver(
            context: Context,
            options: UiseSendOptions,
            limits: UiseSendLimits,
            camera: UiseCameraTarget?,
        ): Saver<UiseAttachController, Any> =
            listSaver(
                save = { controller ->
                    val state = controller.session
                    listOf(
                        controller.sheetOpen,
                        controller.message?.save(),
                        state?.let { with(UiseSendFilesState.saver(controller.limits)) { save(it) } },
                    )
                },
                restore = { saved ->
                    UiseAttachController(context, options, limits, camera).apply {
                        sheetOpen = saved[0] as Boolean
                        message = (saved[1] as List<*>?)?.let(::restoreMessage)
                        saved[2]?.let { UiseSendFilesState.saver(limits).restore(it) }?.let(::adopt)
                    }
                },
            )
    }
}

private fun UiseAttachMessage.save(): ArrayList<Any> =
    when (this) {
        is UiseAttachMessage.TooMany -> arrayListOf("many", maxItems, rejected)
        is UiseAttachMessage.CameraDenied -> arrayListOf("denied", permanently)
        UiseAttachMessage.Failed -> arrayListOf("failed")
    }

private fun restoreMessage(saved: List<*>): UiseAttachMessage =
    when (saved[0]) {
        "many" -> UiseAttachMessage.TooMany(saved[1] as Int, saved[2] as Int)
        "denied" -> UiseAttachMessage.CameraDenied(saved[1] as Boolean)
        else -> UiseAttachMessage.Failed
    }

/**
 * Gives up what a pick holds on to for [items]: the persisted read access, and the files of camera shots, which
 * are deleted. After [UiseSendFilesResult.Send] the caller calls it once it has copied the content; a flow that
 * is cancelled does it itself.
 */
fun uiseReleaseAttachAccess(context: Context, items: List<UiseAttachItem>) {
    items.forEach { item ->
        runCatching {
            if (item.isOwnShot()) {
                if (item.uri.scheme == "file") {
                    item.uri.path?.let { File(it).delete() }
                } else {
                    context.contentResolver.delete(item.uri, null, null)
                }
            } else {
                context.contentResolver.releasePersistableUriPermission(
                    item.uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
        }
    }
}

/**
 * The controller of a [UiseAttachFlow]. [options] are the first values of the next send, [limits] what may be
 * sent, and [camera] where shots go; without it no camera is offered.
 */
@Composable
fun rememberUiseAttachController(
    options: UiseSendOptions = UiseSendOptions(),
    limits: UiseSendLimits = UiseSendLimits(),
    camera: UiseCameraTarget? = null,
): UiseAttachController {
    val context = LocalContext.current.applicationContext
    val controller =
        rememberSaveable(saver = UiseAttachController.saver(context, options, limits, camera)) {
            UiseAttachController(context, options, limits, camera)
        }
    SideEffect {
        controller.options = options
        controller.limits = limits
        controller.camera = camera
    }
    return controller
}

/**
 * Draws what [controller] has open. Keep it in the composition for as long as items may be asked for: the
 * results of the pickers come back to it.
 *
 * @param onResult the flow ended: something was sent, or the user left without sending
 * @param onEditImage hands an image out to be edited; give the result to [UiseAttachController.replaceImage]
 */
@Composable
fun UiseAttachFlow(
    controller: UiseAttachController,
    onResult: (UiseSendFilesResult) -> Unit,
    onEditImage: ((UiseAttachItem) -> Unit)? = null,
    commentSuggestions: (@Composable (UiseSendFilesState) -> Unit)? = null,
) {
    val context = LocalContext.current
    val pickers = rememberUiseAttachPickers(controller.camera, controller::remaining, controller::onPicked)

    val state = controller.session
    if (state != null && state.items.isNotEmpty()) {
        UiseSendFilesDialog(
            state = state,
            onResult = {
                controller.finish(it)
                onResult(it)
            },
            onAddMore = controller::showSheet,
            onEditImage = onEditImage,
            commentSuggestions = commentSuggestions,
        )
    }
    if (controller.sheetOpen) {
        UiseAttachSheet(
            onPick = {
                controller.picking()
                pickers.launch(it)
            },
            onDismiss = {
                pickers.abandon()
                controller.dismissSheet()?.let(onResult)
            },
            showCamera = controller.camera != null,
            message = controller.message,
            onOpenSettings = { openAppSettings(context) },
        )
    }
}

private fun openAppSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
