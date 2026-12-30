package app.notekea.feature.search.domain

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.files.TextFolder

internal object SearchTerms {
    // An emoji or rare ideograph is one character but two chars of a string.
    private val CHARACTER = Regex(".")

    fun of(query: String): Pair<List<String>, List<String>> = query
        .trim()
        .split(StringPatterns.WHITESPACE)
        .filter { it.isNotEmpty() }
        .partition { MarkdownSyntax.isTagWritten(it) }

    fun occurrencesOf(text: String, word: String): List<IntRange> = if (TextFolder.hasLooseMarks(text)) {
        Regex(CHARACTER.findAll(word).joinToString("${TextFolder.LOOSE_MARKS}*") { Regex.escape(it.value) })
            .findAll(text)
            .map { it.range }
            .toList()
    } else {
        placesOf(text, word)
    }

    private fun placesOf(text: String, word: String): List<IntRange> = generateSequence(
        text.indexOf(word)
    ) { previous ->
        text
            .indexOf(string = word, startIndex = previous + word.length)
            .takeIf { it >= 0 }
    }.takeWhile { it >= 0 }
        .map {
            it until it + word.length
        }.toList()
}
