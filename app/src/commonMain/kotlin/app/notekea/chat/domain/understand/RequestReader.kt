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
            readOf(said = PastedText.wordsOf(request = message)) ?: return null
        }

        val changes = read.firstOrNull { it.changes.isNotEmpty() }?.changes.orEmpty()

        return Asked(
            web = read.firstOrNull { it.isWeb }?.web.orEmpty(),
            changes = changes,
            earlier = read.flatMap { it.changes }.toSet() - changes,
            // The newest message's own: the length the one before asked was of its answer.
            short = read.first().short,
            time = read.first().time,
            timed = read
                .map { it.time }
                .filter { it.isNotEmpty() }
                .joinToString(separator = " "),
            place = read.firstOrNull { it.place.isNotEmpty() }?.place.orEmpty()
        )
    }

    private suspend fun readOf(said: String): Asked? {
        val fields = ModelQuestion.fieldsOf(
            llmEngine = llmEngine,
            modelJson = modelJson,
            messages = RequestPrompt.of(said = said),
            maxTokens = llmEngine.countTokens(text = RequestPrompt.longestOf(said = said)),
            schema = RequestPrompt.SCHEMA
        ) ?: return null

        val changes = fields[RequestPrompt.CHANGES].orEmpty().lines()

        return Asked(
            web = copiedOf(
                words = fields[RequestPrompt.WEB],
                said = said
            ),
            changes = AskedChange
                .entries
                .filter {
                    it.written in changes
                }
                .toSet(),
            short = copiedOf(
                said = said,
                words = fields[RequestPrompt.SHORT]
            ),
            time = copiedOf(
                said = said,
                words = fields[RequestPrompt.WHEN]
            ),
            place = copiedOf(
                said = said,
                words = fields[RequestPrompt.PLACE]
            )
        )
    }

    // The words the model copied, when the person wrote them.
    private fun copiedOf(said: String, words: String?): String = CopiedWords.of(
        words = words.orEmpty(),
        text = said,
        copy = CopiedWords.Copy.FOLDED
    )
}
