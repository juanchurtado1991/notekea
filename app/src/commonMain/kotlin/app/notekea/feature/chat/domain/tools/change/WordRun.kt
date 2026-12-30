package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.notes.domain.files.TextFolder

internal object WordRun {
    fun isIn(name: String, text: String): Boolean = startOf(TextFolder.words(name), TextFolder.words(text)) != null

    fun startOf(name: List<String>, words: List<String>): Int? {
        if (name.isEmpty()) return null

        return words
            .windowed(name.size)
            .indexOf(name)
            .takeIf { it >= 0 }
    }
}
