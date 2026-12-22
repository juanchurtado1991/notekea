package app.notekea.chat.domain.understand

import app.notekea.chat.domain.model.CopiedWords
import app.notekea.chat.domain.model.ModelJson
import app.notekea.chat.domain.model.fieldsOf
import app.notekea.chat.domain.writing.PastedText
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion

/**
 * What a request asks for, read once by the model instead of looked for in lists of words, which know only their own
 * words and languages. The model copies the person's words, and the code checks that they are theirs: a bare yes is
 * no copy of "a q hora abre el castillo de sintra?".
 */
internal class RequestReader(
    private val llmEngine: LlmEngine,
    private val modelJson: ModelJson
) {
    /**
     * What [task] asks for, null when a reply cannot be read. The messages a request goes on in are read apart, the
     * newest first, and what the newest leaves unsaid is taken from the one before: read together, "search how long
     * seeds take" and "add that to my garden plan" would be the search alone.
     */
    suspend fun of(task: String): Asked? {
        val messages = task.split(PastedText.GOES_ON).reversed()

        val read = messages.map { message ->
            readOf(PastedText.wordsOf(message)) ?: return null
        }

        val changes = read.firstOrNull { it.changes.isNotEmpty() }?.changes.orEmpty()

        return Asked(
            read.firstOrNull { it.isWeb }?.web.orEmpty(),
            changes,
            earlier = read.flatMap { it.changes }.toSet() - changes,
            // The newest message's own: the length the one before asked was of its answer.
            short = read.first().short,
            time = read.first().time,
            timed = read
                .map { it.time }
                .filter { it.isNotEmpty() }
                .joinToString(" "),
            place = read.firstOrNull { it.place.isNotEmpty() }?.place.orEmpty()
        )
    }

    private suspend fun readOf(said: String): Asked? {
        val fields = ModelQuestion.fieldsOf(
            llmEngine,
            modelJson,
            RequestPrompt.of(said),
            llmEngine.countTokens(RequestPrompt.longestOf(said)),
            RequestPrompt.SCHEMA
        ) ?: return null

        val changes = fields[RequestPrompt.CHANGES].orEmpty().lines()

        return Asked(
            copiedOf(
                words = fields[RequestPrompt.WEB],
                said = said
            ),
            AskedChange
                .entries
                .filter {
                    it.written in changes
                }.toSet(),
            copiedOf(
                said,
                fields[RequestPrompt.SHORT]
            ),
            copiedOf(
                said,
                fields[RequestPrompt.WHEN]
            ),
            place = copiedOf(
                said,
                fields[RequestPrompt.PLACE]
            )
        )
    }

    // The words the model copied, when the person wrote them.
    private fun copiedOf(said: String, words: String?): String = CopiedWords.of(
        words.orEmpty(),
        said,
        CopiedWords.Copy.FOLDED
    )
}
