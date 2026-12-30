package app.notekea.feature.editor.domain.note

data class NoteStats(
    val words: Int,
    val links: Int,
    val tags: Int,
    val tasks: Int,
    val doneTasks: Int
) {
    val readingMinutes: Int
        get() = (words + WORDS_PER_MINUTE - 1) / WORDS_PER_MINUTE

    companion object {
        const val WORDS_PER_MINUTE = 200
    }
}
