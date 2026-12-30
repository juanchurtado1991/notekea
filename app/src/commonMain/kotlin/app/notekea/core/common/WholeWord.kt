package app.notekea.core.common

import app.notekea.core.common.text.composed

/** Not `\b`: it is ASCII on the JVM and never finds a name starting with "Á". */
object WholeWord {
    const val START = "(?<![\\p{L}\\p{N}])"
    const val END = "(?![\\p{L}\\p{N}])"

    fun of(words: String, isCaseIgnored: Boolean = false): Regex = Regex(
        START + Regex.escape(words) + END,
        if (isCaseIgnored) setOf(RegexOption.IGNORE_CASE) else emptySet()
    )

    fun isIn(text: String, words: String): Boolean = of(words.composed(), true).containsMatchIn(text.composed())
}
