package app.notekea.chat.domain.understand

import app.notekea.chat.domain.model.ModelJson
import app.notekea.chat.domain.writing.PastedText
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText
import app.notekea.core.notes.domain.TextFolder

/**
 * What a request asks for, read once by the model instead of looked for in lists of words, which know only their own
 * words and languages (the developer, 2026-12-16). The model copies the person's words, and the code checks that they
 * are theirs: a bare yes was given to "a q hora abre el castillo de sintra?" (held-out case 10).
 */
internal class RequestReader(
    private val llmEngine: LlmEngine,
    private val modelJson: ModelJson
) {
    /**
     * What [task] asks for, null when a reply cannot be read. The messages a request goes on in are read apart, the
     * newest first, and what the newest leaves unsaid is taken from the one before: read together, "search how long
     * seeds take" and "add that to my garden plan" were the search alone (first batch's web 1, 2026-12-16).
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
            isTimed = read.any { it.isTimed },
            place = read.firstOrNull { it.place.isNotEmpty() }?.place.orEmpty()
        )
    }

    private suspend fun readOf(said: String): Asked? {
        val json = try {
            ReplyText.of(
                llmEngine = llmEngine,
                messages = RequestPrompt.of(said = said),
                options = GenerationOptions(
                    maxTokens = llmEngine.countTokens(text = RequestPrompt.longestOf(said = said)),
                    temperature = 0f,
                    jsonSchema = RequestPrompt.SCHEMA
                )
            )
        } catch (_: LlmException) {
            return null
        }

        val fields = modelJson.fields(json = json) ?: return null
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

    // The words the model copied, when the person wrote them; accents, case and spacing aside, as "buscalo en
    // internet" is copied "búscalo en internet".
    private fun copiedOf(said: String, words: String?): String {
        val copied = foldedOf(text = words.orEmpty())
        val written = foldedOf(text = said)
        if (copied in written) return copied

        // A copy that slips in its last word ("… monastery in lis본" for "lisbon", fresh web 4, 2026-12-16) is the
        // person's words up to it. One that differs before is not theirs.
        val whole = copied.substringBeforeLast(delimiter = " ", missingDelimiterValue = "")
        return if (" $whole " in " $written ") whole else ""
    }

    private fun foldedOf(text: String): String = TextFolder
        .fold(text = text)
        .lowercase()
        .replace(regex = SPACES, replacement = " ")
        .trim()

    private companion object {
        val SPACES = Regex(pattern = "\\s+")
    }
}
