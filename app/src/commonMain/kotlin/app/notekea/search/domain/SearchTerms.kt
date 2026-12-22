package app.notekea.search.domain

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax

/** How the searches read what was typed and find it in a text. */
internal object SearchTerms {
    /** The typed tags (`#…`) and plain words, as written. */
    fun of(query: String): Pair<List<String>, List<String>> = query
        .trim()
        .split(StringPatterns.WHITESPACE)
        .filter { it.isNotEmpty() }
        .partition { MarkdownSyntax.isTagWritten(it) }

    /** Every place of [word] in [text], left to right, without overlaps. */
    fun occurrencesOf(
        text: String,
        word: String
    ): List<IntRange> = generateSequence(seed = text.indexOf(word)) { previous ->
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
