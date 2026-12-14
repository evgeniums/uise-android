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

package com.decfile.uise.emoji

import android.content.Context
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class UiseEmojiEntry(
    val emoji: UiseEmoji,
    val category: UiseEmojiCategoryId,
    val keywords: String,
) {
    /** What a search matches: the words of the name and of the keywords, and the icon id. */
    val words: List<String> by lazy {
        uiseEmojiWords(emoji.name) + uiseEmojiWords(keywords) + listOfNotNull(emoji.iconId?.lowercase())
    }
}

/**
 * The emoji of the picker and what is known about them. Read it with [load] or, in a composition, with
 * [rememberUiseEmojiCatalog].
 */
@Immutable
class UiseEmojiCatalog internal constructor(
    /** The version of Unicode the emoji come from. */
    val unicodeVersion: String,
    private val all: List<UiseEmojiEntry>,
    private val basicIds: List<String>,
    private val commonIds: List<String>,
) {
    private val entriesById: Map<String, UiseEmojiEntry> by lazy {
        all.filter { it.emoji.iconId != null }.associateBy { it.emoji.iconId!! }
    }

    private val emojiByText: Map<String, UiseEmoji> by lazy {
        buildMap {
            for (entry in all) {
                put(withoutSelectors(entry.emoji.base), entry.emoji)
                for (variant in entry.emoji.tones) {
                    put(withoutSelectors(variant), entry.emoji.copy(text = variant))
                }
            }
        }
    }

    /** The reactions offered when there is no history yet. */
    val defaultReactions: List<UiseEmoji> by lazy { basicIds.mapNotNull(::byIconId) }

    /** The basic and the other common emoji, in their order. */
    private val common: List<UiseEmojiEntry> by lazy { (basicIds + commonIds).mapNotNull(entriesById::get) }

    private val allCategories by lazy { buildCategories(UiseEmojiSet.All) }
    private val reactionCategories by lazy { buildCategories(UiseEmojiSet.Reactions) }

    /** Search results come in this order: the common emoji first, then the rest as in the table. */
    private val searchOrder: List<UiseEmojiEntry> by lazy { (common + all).distinct() }

    fun categories(set: UiseEmojiSet = UiseEmojiSet.All): List<UiseEmojiCategory> =
        if (set == UiseEmojiSet.All) allCategories else reactionCategories

    /** The emoji of a reaction, without skin tones; null when the id is unknown. */
    fun byIconId(iconId: String): UiseEmoji? = entriesById[iconId]?.emoji?.withoutTones()

    /** The emoji with this base as a picker of [set] offers it, or null when it does not. */
    internal fun find(base: String, set: UiseEmojiSet): UiseEmoji? =
        emojiByText[withoutSelectors(base)]
            ?.takeIf { it.text == it.base && (set == UiseEmojiSet.All || it.iconId != null) }
            ?.let { if (set == UiseEmojiSet.All) it else it.withoutTones() }

    /** The emoji a text consists of, in the tone of the text; variation selectors do not matter. */
    fun byText(text: String): UiseEmoji? = emojiByText[withoutSelectors(text)]

    /**
     * The emoji that have, for every word of [query], a word that starts with it. Case does not matter. A blank query
     * finds nothing: there is nothing to search for.
     */
    fun search(query: String, set: UiseEmojiSet = UiseEmojiSet.All): List<UiseEmoji> {
        val terms = uiseEmojiWords(query)
        if (terms.isEmpty()) return emptyList()
        return searchOrder
            .asSequence()
            .filter { it.isIn(set) }
            .filter { entry -> terms.all { term -> entry.words.any { it.startsWith(term) } } }
            .map { it.emojiIn(set) }
            .toList()
    }

    /** This catalog without the emoji and the tone variants that [availability] cannot draw. */
    fun filtered(availability: UiseEmojiAvailability): UiseEmojiCatalog =
        UiseEmojiCatalog(
            unicodeVersion = unicodeVersion,
            all =
                all
                    .filter { availability.canDraw(it.emoji.base) }
                    .map { entry ->
                        val tones = entry.emoji.tones.filter(availability::canDraw)
                        if (tones.size == entry.emoji.tones.size) {
                            entry
                        } else {
                            UiseEmojiEntry(entry.emoji.copy(tones = tones), entry.category, entry.keywords)
                        }
                    },
            basicIds = basicIds,
            commonIds = commonIds,
        )

    private fun UiseEmojiEntry.isIn(set: UiseEmojiSet) = set == UiseEmojiSet.All || emoji.iconId != null

    private fun UiseEmojiEntry.emojiIn(set: UiseEmojiSet) =
        if (set == UiseEmojiSet.All) emoji else emoji.withoutTones()

    private fun UiseEmoji.withoutTones() = if (tones.isEmpty()) this else copy(tones = emptyList())

    private fun buildCategories(set: UiseEmojiSet): List<UiseEmojiCategory> {
        val byCategory = all.filter { it.isIn(set) }.groupBy { it.category }
        return UiseEmojiCategoryId.entries.mapNotNull { id ->
            val members = if (id == UiseEmojiCategoryId.Common) common.filter { it.isIn(set) } else byCategory[id]
            members?.takeIf { it.isNotEmpty() }?.let { list -> UiseEmojiCategory(id, list.map { it.emojiIn(set) }) }
        }
    }

    companion object {
        private val lock = Any()

        @Volatile private var cached: UiseEmojiCatalog? = null

        /** Every emoji of the table, whether the device can draw it or not. Read once per process. */
        suspend fun load(context: Context): UiseEmojiCatalog =
            cached ?: withContext(Dispatchers.Default) { loadNow(context) }

        internal fun loadNow(context: Context): UiseEmojiCatalog =
            cached
                ?: synchronized(lock) {
                    cached
                        ?: parse(
                                context.applicationContext.resources
                                    .openRawResource(R.raw.uise_emoji)
                                    .bufferedReader()
                                    .use { it.readText() },
                            )
                            .also { cached = it }
                }

        /** Reads the table that tools/emoji/generate.py writes. */
        internal fun parse(table: String): UiseEmojiCatalog {
            var unicodeVersion = ""
            var basicIds = emptyList<String>()
            var commonIds = emptyList<String>()
            var category: UiseEmojiCategoryId? = null
            val entries = ArrayList<UiseEmojiEntry>(2048)
            val categories = UiseEmojiCategoryId.entries.associateBy { it.key }
            for (line in table.lineSequence()) {
                if (line.isEmpty() || line.startsWith("#")) continue
                val fields = line.split('\t')
                when (fields[0]) {
                    "V" -> unicodeVersion = fields[1]
                    "Q" -> basicIds = fields[1].split(' ')
                    "C" -> commonIds = fields[1].split(' ')
                    "G" -> category = requireNotNull(categories[fields[1]]) { "unknown group: $line" }
                    "E" -> {
                        val text = fields[1]
                        entries +=
                            UiseEmojiEntry(
                                emoji =
                                    UiseEmoji(
                                        text = text,
                                        base = text,
                                        name = fields[2],
                                        iconId = fields.getOrNull(4)?.takeIf { it.isNotEmpty() },
                                        tones = fields.getOrNull(5)?.split(' ').orEmpty(),
                                    ),
                                category = requireNotNull(category) { "an emoji before the first group: $line" },
                                keywords = fields.getOrNull(3).orEmpty(),
                            )
                    }
                    else -> error("unknown line: $line")
                }
            }
            return UiseEmojiCatalog(unicodeVersion, entries, basicIds, commonIds)
        }
    }
}

/** A text without the variation selectors 15 and 16. */
private fun withoutSelectors(text: String): String = text.filterNot { it == '\uFE0E' || it == '\uFE0F' }
