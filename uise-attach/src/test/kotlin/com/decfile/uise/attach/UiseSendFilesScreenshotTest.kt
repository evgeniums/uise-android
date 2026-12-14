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

import com.decfile.uise.components.GalleryScreenshotTest
import org.robolectric.annotation.Config

private const val Phone = "w360dp-h800dp-xxhdpi"

@Config(sdk = [34], qualifiers = Phone)
class UiseSendFilesOneImageScreenshotTest : GalleryScreenshotTest("sendfiles_one_image", { UiseSendFilesOneImageGallery() })

@Config(sdk = [34], qualifiers = Phone)
class UiseSendFilesManyScreenshotTest : GalleryScreenshotTest("sendfiles_many", { UiseSendFilesManyGallery() })

@Config(sdk = [34], qualifiers = Phone)
class UiseSendFilesMixedScreenshotTest : GalleryScreenshotTest("sendfiles_mixed", { UiseSendFilesMixedGallery() })

@Config(sdk = [34], qualifiers = Phone)
class UiseSendFilesFileScreenshotTest : GalleryScreenshotTest("sendfiles_file", { UiseSendFilesFileGallery() })

@Config(sdk = [34], qualifiers = Phone)
class UiseSendFilesLongNamesScreenshotTest : GalleryScreenshotTest("sendfiles_long_names", { UiseSendFilesLongNamesGallery() })

@Config(sdk = [34], qualifiers = Phone)
class UiseSendFilesLimitScreenshotTest : GalleryScreenshotTest("sendfiles_limit", { UiseSendFilesLimitGallery() })

@Config(sdk = [34], qualifiers = Phone)
class UiseSendFilesCommentScreenshotTest : GalleryScreenshotTest("sendfiles_comment", { UiseSendFilesCommentGallery() })
