package app.notekea.core.domain

import app.notekea.core.platform.composed

/**
 * Words written whole, with no letter or digit beside them: "Ana" is not in "mañana". Not `\b`, ASCII on the JVM, which
 * never finds a name that starts with "Á".
 */
object WholeWord {
    const val START = "(?<![\\p{L}\\p{N}])"
    const val END = "(?![\\p{L}\\p{N}])"

    fun of(words: String, isCaseIgnored: Boolean = false): Regex = Regex(
        START + Regex.escape(words) + END,
        if (isCaseIgnored) setOf(RegexOption.IGNORE_CASE) else emptySet()
    )

    /** Whether [text] writes [words] whole, in any case and however their accents are written. */
    fun isIn(text: String, words: String): Boolean = of(words.composed(), true).containsMatchIn(text.composed())
}
