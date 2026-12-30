package app.notekea.feature.chat.domain.model

import app.notekea.core.common.StringPatterns
import app.notekea.core.notes.domain.files.TextFolder

/** "" when none was copied; null when the text does not write the copied words. Accents and case are ignored. */
internal object CopiedWords {
    enum class Copy {
        AS_WRITTEN,

        FOLDED
    }

    fun of(words: String, text: String, copy: Copy): String? = when (copy) {
        Copy.AS_WRITTEN -> asWrittenOf(words, text)
        Copy.FOLDED -> foldedOf(words, text)
    }

    // Folding keeps every letter in place, so the folded position is the position in the original text.
    private fun asWrittenOf(words: String, text: String): String? {
        val wanted = TextFolder.foldInPlace(words.trim())
        val at = TextFolder.foldInPlace(text).indexOf(wanted)

        return if (at < 0) {
            null
        } else {
            text.substring(at, at + wanted.length)
        }
    }

    private fun foldedOf(words: String, text: String): String? {
        val copied = spacedOf(words)
        val written = spacedOf(text)
        if (copied in written) return copied

        val whole = copied.substringBeforeLast(" ", "")
        return whole.takeIf { it.isNotEmpty() && " $it " in " $written " }
    }

    private fun spacedOf(text: String): String = TextFolder
        .fold(text = text)
        .replace(StringPatterns.WHITESPACE, " ")
        .trim()
}
