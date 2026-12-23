package app.notekea.chat.domain.understand

import app.notekea.chat.domain.model.CopiedWords
import app.notekea.chat.domain.model.ModelJson
import app.notekea.chat.domain.model.fieldsOf
import app.notekea.chat.domain.tools.app.DayCode
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion

/**
 * Reads what a request asks for with the model rather than word lists; the code checks that the words it copies are the
 * person's.
 */
internal class RequestReader(
    private val llmEngine: LlmEngine,
    private val modelJson: ModelJson
) {
    /**
     * What [task] asks for; null when the reply cannot be read. Messages a request continues are read apart, newest
     * first, and what the newest leaves unsaid comes from the one before.
     */
    suspend fun of(task: TurnTask): Asked? {
        val read = task.messages.reversed().map { message ->
            readOf(message.words) ?: return null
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
            place = read.firstOrNull { it.place.isNotEmpty() }?.place.orEmpty(),
            days = read.flatMap { it.days }.distinct(),
            // The newest that tells it: "ok" is said in the language of the message before.
            language = read.firstOrNull { it.language.isNotEmpty() }?.language.orEmpty(),
            newest = read.first().changes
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
        val time = copiedOf(said, fields[RequestPrompt.WHEN])

        // Days only for words of the person's that name one.
        val days = fields[RequestPrompt.DAYS]
            .orEmpty()
            .lines()
            .filter { time.isNotEmpty() && DayCode.isCode(it) }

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
            time,
            place = copiedOf(
                said,
                fields[RequestPrompt.PLACE]
            ),
            days = days,
            language = fields[RequestPrompt.LANGUAGE].orEmpty().takeIf { RequestPrompt.isLanguage(it) }.orEmpty()
        )
    }

    // The words the model copied, when the person wrote them.
    private fun copiedOf(said: String, words: String?): String = CopiedWords.of(
        words.orEmpty(),
        said,
        CopiedWords.Copy.FOLDED
    )
}
