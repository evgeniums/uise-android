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

package com.decfile.uise.markdown

import com.decfile.uise.components.GalleryScreenshotTest

class UiseMarkdownInlineScreenshotTest : GalleryScreenshotTest("markdown_inline", { UiseMarkdownInlineGallery() })

class UiseMarkdownBlocksScreenshotTest : GalleryScreenshotTest("markdown_blocks", { UiseMarkdownBlocksGallery() })

class UiseMarkdownTableScreenshotTest : GalleryScreenshotTest("markdown_table", { UiseMarkdownTableGallery() })

class UiseMarkdownWideScreenshotTest : GalleryScreenshotTest("markdown_wide", { UiseMarkdownWideGallery() })

class UiseCodeViewerScreenshotTest : GalleryScreenshotTest("viewer_code", { UiseBlockViewerGallery(UiseMarkdownSamples.KOTLIN) })

class UiseCodeViewerWrapScreenshotTest :
    GalleryScreenshotTest("viewer_code_wrap", { UiseBlockViewerGallery(UiseMarkdownSamples.KOTLIN, wrap = true) })

class UiseTableViewerScreenshotTest : GalleryScreenshotTest("viewer_table", { UiseBlockViewerGallery(UiseMarkdownSamples.WIDE_TABLE) })

class UiseMarkdownEmojiScreenshotTest : GalleryScreenshotTest("markdown_emoji", { UiseMarkdownEmojiGallery() })
