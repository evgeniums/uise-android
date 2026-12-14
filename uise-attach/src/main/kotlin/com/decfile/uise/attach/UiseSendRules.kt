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

/** What the title of the send screen says. */
internal enum class UiseSendTitle {
    Empty,
    OneImage,
    OneFile,
    Images,
    Files,
}

/** The title for [count] items of which [photos] are shown as photos. */
internal fun uiseSendTitle(count: Int, photos: Int): UiseSendTitle =
    when {
        count == 0 -> UiseSendTitle.Empty
        count == 1 -> if (photos == 1) UiseSendTitle.OneImage else UiseSendTitle.OneFile
        photos == count -> UiseSendTitle.Images
        else -> UiseSendTitle.Files
    }

/** Which options the send screen offers. */
internal data class UiseSendOptionRows(
    val fullQuality: Boolean,
    val asDocuments: Boolean,
    val groupItems: Boolean,
    val rememberChoice: Boolean,
)

/**
 * The options that mean something for [count] items. [hasPhoto] says whether any of them is a photo, sent as a
 * document or not: the option that makes it one must stay in reach.
 */
internal fun uiseSendOptionRows(hasPhoto: Boolean, count: Int): UiseSendOptionRows =
    UiseSendOptionRows(
        fullQuality = hasPhoto,
        asDocuments = hasPhoto,
        groupItems = count > 1,
        rememberChoice = hasPhoto || count > 1,
    )

/** What comes first when the user asks for the camera. */
internal enum class UiseCameraStep {
    AskPermission,
    Shoot,
}

/**
 * An app that declares the camera permission must hold it before it may start a camera app; one that does not
 * declare it needs none.
 */
internal fun uiseCameraStep(declared: Boolean, granted: Boolean): UiseCameraStep =
    if (declared && !granted) UiseCameraStep.AskPermission else UiseCameraStep.Shoot
