package app.notekea.chat.domain.context

/**
 * A file dropped on the chat, read: its [name], its [text] cut to what one turn can take, its [words] in all, and
 * whether the text was cut ([isCut]). A request made with it carries the text under it, as text pasted under a request.
 */
data class AttachedFile(
    val name: String,
    val text: String,
    val words: Int,
    val isCut: Boolean
) {
    /** [request] with the file's text under it: a new note takes it as its body, a split into notes its topics. */
    fun requestOf(request: String): String = "$request\n\n$text"

    companion object {
        // About four thousand tokens: room for the turn's instructions, the notes it reads and its answer.
        const val MOST_CHARS = 16_000

        private val WORD = Regex(pattern = "[\\p{L}\\p{N}]+")

        /** The file [name] of text [read]. */
        fun of(name: String, read: String): AttachedFile {
            val text = read.trim()

            return AttachedFile(
                name = name,
                text = text.take(n = MOST_CHARS),
                words = WORD.findAll(input = text).count(),
                isCut = text.length > MOST_CHARS
            )
        }
    }
}
