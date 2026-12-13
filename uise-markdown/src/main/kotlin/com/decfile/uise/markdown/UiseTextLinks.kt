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

import org.nibor.autolink.LinkExtractor
import org.nibor.autolink.LinkType
import java.util.EnumSet

private val extractor =
    LinkExtractor.builder().linkTypes(EnumSet.of(LinkType.URL, LinkType.WWW, LinkType.EMAIL)).build()

/**
 * Finds the links typed into [text]: URLs with a scheme, `www.` addresses and e-mail addresses. It is the
 * default of [UiseMarkdownOptions.findLinks]; an app that finds more (mentions, tags, bare domains) calls it
 * and adds its own.
 */
fun uiseFindLinks(text: String): List<UiseTextLink> =
    extractor.extractLinks(text).map { span ->
        val found = text.substring(span.beginIndex, span.endIndex)
        val url =
            when (span.type) {
                LinkType.WWW -> "https://$found"
                LinkType.EMAIL -> "mailto:$found"
                else -> found
            }
        UiseTextLink(span.beginIndex, span.endIndex, url)
    }

/** Whether [url] has one of the [schemes] and nothing in it that does not belong into a URL. */
internal fun uiseIsLinkAllowed(url: String, schemes: Set<String>): Boolean {
    val colon = url.indexOf(':')
    if (colon <= 0 || url.any { it.isWhitespace() || it.isISOControl() }) return false
    val scheme = url.substring(0, colon)
    return schemes.any { it.equals(scheme, ignoreCase = true) }
}
