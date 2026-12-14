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

import androidx.annotation.DrawableRes
import com.decfile.uise.R as UiseR

/** The icon of a file, by the extension of its [name] and else by its [mimeType]. */
@DrawableRes
internal fun uiseFileIcon(name: String, mimeType: String): Int =
    when (extensionOf(name)) {
        "pdf" -> UiseR.drawable.uise_ic_file_type_pdf
        "doc" -> UiseR.drawable.uise_ic_file_type_doc
        "docx" -> UiseR.drawable.uise_ic_file_type_docx
        "txt" -> UiseR.drawable.uise_ic_file_type_txt
        "csv" -> UiseR.drawable.uise_ic_file_type_csv
        "xls",
        "xlsx" -> UiseR.drawable.uise_ic_file_type_xls
        "ppt",
        "pptx" -> UiseR.drawable.uise_ic_file_type_ppt
        "zip" -> UiseR.drawable.uise_ic_file_type_zip
        "rar",
        "7z",
        "tar",
        "gz",
        "tgz",
        "bz2",
        "tbz",
        "tbz2",
        "xz",
        "txz",
        "zst",
        "lz",
        "lzma",
        "cab" -> UiseR.drawable.uise_ic_file_zip
        "html",
        "htm" -> UiseR.drawable.uise_ic_file_type_html
        "css" -> UiseR.drawable.uise_ic_file_type_css
        "js" -> UiseR.drawable.uise_ic_file_type_js
        "jsx" -> UiseR.drawable.uise_ic_file_type_jsx
        "ts" -> UiseR.drawable.uise_ic_file_type_ts
        "tsx" -> UiseR.drawable.uise_ic_file_type_tsx
        "xml" -> UiseR.drawable.uise_ic_file_type_xml
        "svg" -> UiseR.drawable.uise_ic_file_type_svg
        "php" -> UiseR.drawable.uise_ic_file_type_php
        "sql" -> UiseR.drawable.uise_ic_file_type_sql
        "rs" -> UiseR.drawable.uise_ic_file_type_rs
        "vue" -> UiseR.drawable.uise_ic_file_type_vue
        else ->
            when {
                mimeType.startsWith("video/") -> UiseR.drawable.uise_ic_video
                mimeType.startsWith("image/") -> UiseR.drawable.uise_ic_photo
                else -> UiseR.drawable.uise_ic_file
            }
    }
