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

package com.decfile.uise.markdown.syntax

/** What a run of code is, for its colour. Everything else keeps the colour of the text. */
enum class UiseSyntaxKind { Keyword, Type, Literal, Callable, Comment }

/** Languages with constructs that the general scan does not know: selectors, keys, targets, labels, tags. */
internal enum class SyntaxDialect { Generic, Css, Yaml, Xml, Make, Asm, Ini }

/** How a language is scanned. */
internal class SyntaxLanguage(
    val id: String,
    private val words: () -> Map<String, UiseSyntaxKind> = { emptyMap() },
    val dialect: SyntaxDialect = SyntaxDialect.Generic,
    val lineComments: List<String> = emptyList(),
    val blockComment: Pair<String, String>? = null,
    val nestedBlockComments: Boolean = false,
    val singleQuotes: Boolean = true,
    val backticks: Boolean = false,
    val tripleQuotes: Boolean = false,
    /** The words of the table are in upper case then. */
    val ignoreCase: Boolean = false,
    val aliases: List<String> = emptyList(),
) {
    fun kindOf(word: String): UiseSyntaxKind? = words()[if (ignoreCase) word.uppercase() else word]
}

/** Reads the generated tables: words of one kind, separated by spaces. */
internal fun syntaxWords(vararg words: Pair<UiseSyntaxKind, String>): Map<String, UiseSyntaxKind> =
    HashMap<String, UiseSyntaxKind>().apply {
        for ((kind, text) in words) text.split(' ').forEach { if (it.isNotEmpty()) put(it, kind) }
    }

/** The languages, found by the word after the opening fence of a block of code. */
internal object SyntaxLanguages {
    private val slashes = listOf("//")
    private val hash = listOf("#")
    private val stars = "/*" to "*/"

    /** For a language that is not in the list: strings, numbers and the usual comments, no words. */
    val generic = SyntaxLanguage("generic", lineComments = listOf("//", "#"), blockComment = stars)

    private val all =
        listOf(
            generic,
            SyntaxLanguage(
                "cpp", { UiseSyntaxWords.cpp }, lineComments = slashes, blockComment = stars,
                aliases = listOf("c", "c++", "cxx", "cc", "h", "hpp", "hh", "hxx"),
            ),
            SyntaxLanguage("python", { UiseSyntaxWords.python }, lineComments = hash, tripleQuotes = true, aliases = listOf("py")),
            SyntaxLanguage(
                "javascript", { UiseSyntaxWords.javascript }, lineComments = slashes, blockComment = stars, backticks = true,
                aliases = listOf("js"),
            ),
            SyntaxLanguage(
                "typescript", { UiseSyntaxWords.typescript }, lineComments = slashes, blockComment = stars, backticks = true,
                aliases = listOf("ts"),
            ),
            SyntaxLanguage("shell", { UiseSyntaxWords.shell }, lineComments = hash, aliases = listOf("sh", "bash", "zsh")),
            SyntaxLanguage("php", { UiseSyntaxWords.php }, lineComments = listOf("//", "#"), blockComment = stars),
            SyntaxLanguage("qml", { UiseSyntaxWords.qml }, lineComments = slashes, blockComment = stars),
            SyntaxLanguage(
                "rust", { UiseSyntaxWords.rust }, lineComments = slashes, blockComment = stars, nestedBlockComments = true,
                aliases = listOf("rs"),
            ),
            SyntaxLanguage("java", { UiseSyntaxWords.java }, lineComments = slashes, blockComment = stars),
            SyntaxLanguage("csharp", { UiseSyntaxWords.csharp }, lineComments = slashes, blockComment = stars, aliases = listOf("cs", "c#")),
            SyntaxLanguage(
                "go", { UiseSyntaxWords.go }, lineComments = slashes, blockComment = stars, backticks = true,
                aliases = listOf("golang"),
            ),
            SyntaxLanguage("v", { UiseSyntaxWords.v }, lineComments = slashes, blockComment = stars),
            SyntaxLanguage("sql", { UiseSyntaxWords.sql }, lineComments = listOf("--"), blockComment = stars, ignoreCase = true),
            SyntaxLanguage("json", { UiseSyntaxWords.json }, singleQuotes = false),
            SyntaxLanguage("css", { UiseSyntaxWords.css }, SyntaxDialect.Css, blockComment = stars),
            SyntaxLanguage("yaml", { UiseSyntaxWords.yaml }, SyntaxDialect.Yaml, lineComments = hash, aliases = listOf("yml")),
            SyntaxLanguage("vex", { UiseSyntaxWords.vex }, lineComments = slashes, blockComment = stars),
            SyntaxLanguage("cmake", { UiseSyntaxWords.cmake }, lineComments = hash, aliases = listOf("cmakelists")),
            SyntaxLanguage("make", { UiseSyntaxWords.make }, SyntaxDialect.Make, lineComments = hash, aliases = listOf("makefile")),
            SyntaxLanguage("rhai", { UiseSyntaxWords.rhai }, lineComments = slashes, blockComment = stars),
            SyntaxLanguage("lua", { UiseSyntaxWords.lua }, lineComments = listOf("--"), blockComment = "--[[" to "]]"),
            SyntaxLanguage(
                "asm", { UiseSyntaxWords.asm }, SyntaxDialect.Asm, lineComments = listOf(";", "#"),
                aliases = listOf("nasm", "x86asm"),
            ),
            SyntaxLanguage("ini", dialect = SyntaxDialect.Ini, lineComments = listOf("#", ";"), aliases = listOf("cfg", "conf")),
            SyntaxLanguage(
                "xml", dialect = SyntaxDialect.Xml, blockComment = "<!--" to "-->",
                aliases = listOf("html", "htm", "svg"),
            ),
        )

    private val byName = HashMap<String, SyntaxLanguage>().apply {
        for (language in all) (language.aliases + language.id).forEach { put(it, language) }
    }

    /** The language of [tag]: `null` without one (no colours), [generic] for one that is not known. */
    fun find(tag: String?): SyntaxLanguage? {
        val name = tag?.trim()?.lowercase()?.removePrefix(".").orEmpty()
        return if (name.isEmpty()) null else byName[name] ?: generic
    }
}
