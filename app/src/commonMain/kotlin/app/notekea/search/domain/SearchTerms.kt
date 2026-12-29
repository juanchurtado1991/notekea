package app.notekea.search.domain

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.TextFolder

/** How the searches read what was typed and find it in a text. */
internal object SearchTerms {
    /** The typed tags (`#…`) and plain words, as written. */
    fun of(query: String): Pair<List<String>, List<String>> = query
        .trim()
        .split(StringPatterns.WHITESPACE)
        .filter { it.isNotEmpty() }
        .partition { MarkdownSyntax.isTagWritten(it) }

    /** Every place of the folded [word] in [text], folded in place, left to right, without overlaps. */
    fun occurrencesOf(text: String, word: String): List<IntRange> = if (TextFolder.hasLooseMarks(text)) {
        Regex(word.map { Regex.escape(it.toString()) }.joinToString("${TextFolder.LOOSE_MARKS}*"))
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
            .indexOf(
                string = word,
                startIndex = previous + word.length
            ).takeIf { it >= 0 }
    }.takeWhile { it >= 0 }
        .map {
            it until it + word.length
        }.toList()
}
