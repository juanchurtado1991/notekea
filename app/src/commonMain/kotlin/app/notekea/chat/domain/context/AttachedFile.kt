package app.notekea.chat.domain.context

import app.notekea.core.llm.domain.LlmEngine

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
    companion object {
        const val MOST_CHARS = 16_000

        // What a turn keeps for the rest: its instructions, tools and names (3,000), its reply (1,800) and what it
        // finds (1,000).
        private const val KEPT_TOKENS = 5_800

        // The share of a prompt too small to keep all that, which the file still gets.
        private const val LEAST_SHARE = 8

        private val WORD = Regex("[\\p{L}\\p{N}]+")

        fun of(name: String, read: String): AttachedFile {
            val text = read.trim()

            return AttachedFile(
                name,
                text.take(MOST_CHARS),
                WORD.findAll(text).count(),
                text.length > MOST_CHARS
            )
        }

        /** As [of], cut to what a turn of the model in use can read beside its own work. */
        suspend fun fitting(name: String, read: String, llmEngine: LlmEngine): AttachedFile {
            val file = of(name, read)
            val tokens = ModelProfile.of(llmEngine).loopTokens
            val room = (tokens - KEPT_TOKENS).coerceAtLeast(tokens / LEAST_SHARE)
            val text = cutTo(room, file.text, llmEngine)
            return file.copy(text = text, isCut = file.isCut || text.length < file.text.length)
        }

        // A text of no more characters than [room] is never counted, which would load the model.
        private tailrec suspend fun cutTo(room: Int, text: String, llmEngine: LlmEngine): String {
            if (text.length <= room) return text
            val size = llmEngine.countTokens(text)
            if (size <= room) return text
            val length = (text.length.toLong() * room / size).toInt()
            return cutTo(room, text.take(length), llmEngine)
        }
    }
}
