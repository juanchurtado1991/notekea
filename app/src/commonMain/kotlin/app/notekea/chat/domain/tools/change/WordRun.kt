package app.notekea.chat.domain.tools.change

import app.notekea.core.notes.domain.TextFolder

/** The words of a name, whole and in their order, in a text, accents and case aside: "art" is not in "start". */
internal object WordRun {
    /** Whether [text] writes [name]. */
    fun isIn(name: String, text: String): Boolean = startOf(TextFolder.words(name), TextFolder.words(text)) != null

    /** At which of the [words] of a text the words of [name] start; null when they are not there, or are none. */
    fun startOf(name: List<String>, words: List<String>): Int? {
        if (name.isEmpty()) return null

        return words
            .windowed(name.size)
            .indexOf(name)
            .takeIf { it >= 0 }
    }
}
