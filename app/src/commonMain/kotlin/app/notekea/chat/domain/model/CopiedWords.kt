package app.notekea.chat.domain.model

import app.notekea.core.domain.StringPatterns
import app.notekea.core.notes.domain.TextFolder

/**
 * The words the model copied from a text, when the text writes them; "" when it copied none, null when the text does
 * not write them: that there are some was read, which was not. Accents and case aside, as "buscalo en internet" is
 * copied "búscalo en internet". How they come back is the caller's [Copy].
 */
internal object CopiedWords {
    /** How the words found come back, and how loosely they are looked for. */
    enum class Copy {
        /** The text's own characters where the words are, the words found exactly as folded. */
        AS_WRITTEN,

        /** Folded, with any run of spaces as one, and a copy whose last word slipped kept up to it. */
        FOLDED
    }

    fun of(words: String, text: String, copy: Copy): String? = when (copy) {
        Copy.AS_WRITTEN -> asWrittenOf(words, text)
        Copy.FOLDED -> foldedOf(words, text)
    }

    // Folding keeps every letter in its place, so where the folded words are is where the text writes them.
    private fun asWrittenOf(words: String, text: String): String? {
        val wanted = TextFolder.foldInPlace(words.trim())
        val at = TextFolder.foldInPlace(text).indexOf(wanted)

        return if (at < 0) {
            null
        } else {
            text.substring(
                at,
                at + wanted.length
            )
        }
    }

    private fun foldedOf(words: String, text: String): String? {
        val copied = spacedOf(words)
        val written = spacedOf(text)
        if (copied in written) return copied

        // A copy that slips in its last word ("… monastery in lis본" for "lisbon") is the text's words up to it. One
        // that differs before is not theirs.
        val whole = copied.substringBeforeLast(" ", "")
        return whole.takeIf { it.isNotEmpty() && " $it " in " $written " }
    }

    private fun spacedOf(text: String): String = TextFolder
        .fold(text = text)
        .replace(StringPatterns.WHITESPACE, " ")
        .trim()
}
