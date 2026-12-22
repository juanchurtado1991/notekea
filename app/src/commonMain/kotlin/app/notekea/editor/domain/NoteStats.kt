package app.notekea.editor.domain

/**
 * What a note holds, for Note info: [tags] are distinct, from the text or the properties, and [doneTasks] are the
 * checked [tasks].
 */
data class NoteStats(
    val words: Int,
    val links: Int,
    val tags: Int,
    val tasks: Int,
    val doneTasks: Int
) {
    /** Minutes to read it at [WORDS_PER_MINUTE], rounded up: at least one for any text, zero for an empty note. */
    val readingMinutes: Int
        get() = (words + WORDS_PER_MINUTE - 1) / WORDS_PER_MINUTE

    companion object {
        const val WORDS_PER_MINUTE = 200
    }
}
