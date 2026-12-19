package app.notekea.chat.domain.model

import app.notekea.core.notes.domain.TextFolder

/**
 * The words the model copied from a text, when the text writes them; "" when it does not. Accents and case aside, as
 * "buscalo en internet" is copied "búscalo en internet". How they come back is the caller's [Copy].
 */
internal object CopiedWords {
    /** How the words found come back, and how loosely they are looked for. */
    enum class Copy {
        /** The text's own characters where the words are, the words found exactly as folded. */
        AS_WRITTEN,

        /** Folded, with any run of spaces as one, and a copy whose last word slipped kept up to it. */
        FOLDED
    }

    fun of(words: String, text: String, copy: Copy): String = when (copy) {
        Copy.AS_WRITTEN -> asWrittenOf(words = words, text = text)
        Copy.FOLDED -> foldedOf(words = words, text = text)
    }

    // Folding keeps every letter in its place, so where the folded words are is where the text writes them.
    private fun asWrittenOf(words: String, text: String): String {
        val wanted = TextFolder.fold(text = words.trim())
        val at = TextFolder.fold(text = text).indexOf(string = wanted)

        return if (at < 0) {
            ""
        } else {
            text.substring(
                startIndex = at,
                endIndex = at + wanted.length
            )
        }
    }

    private fun foldedOf(words: String, text: String): String {
        val copied = spacedOf(text = words)
        val written = spacedOf(text = text)
        if (copied in written) return copied

        // A copy that slips in its last word ("… monastery in lis본" for "lisbon") is the text's words up to it. One
        // that differs before is not theirs.
        val whole = copied.substringBeforeLast(delimiter = " ", missingDelimiterValue = "")
        return if (" $whole " in " $written ") whole else ""
    }

    private fun spacedOf(text: String): String = TextFolder
        .fold(text = text)
        .lowercase()
        .replace(regex = SPACES, replacement = " ")
        .trim()

    private val SPACES = Regex(pattern = "\\s+")
}
