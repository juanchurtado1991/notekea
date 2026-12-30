package app.notekea.feature.chat.domain.understand

import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.feature.chat.domain.model.CopiedWords
import app.notekea.feature.chat.domain.model.ModelJson
import app.notekea.feature.chat.domain.model.fieldsOf
import app.notekea.feature.chat.domain.turn.TurnTask

internal class RequestReader(private val llmEngine: LlmEngine, private val modelJson: ModelJson) {
    suspend fun of(task: TurnTask): Asked? {
        val read = task.messages.reversed().map { message ->
            readOf(message.words) ?: return null
        }

        val changes = read.firstOrNull { it.changes.isNotEmpty() }?.changes.orEmpty()
        val times = read.mapNotNull { it.time }

        return Asked(
            read.firstOrNull { it.isWeb }?.web.orEmpty(),
            changes,
            earlier = read.flatMap { it.changes }.toSet() - changes,
            short = read.first().short,
            time = read.first().time,
            timed = if (times.size < read.size) null else times.filter { it.isNotEmpty() }.joinToString(" "),
            place = read.firstOrNull { it.place.isNotEmpty() }?.place.orEmpty(),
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

        return Asked(
            copiedOf(words = fields[RequestPrompt.WEB], said = said).orEmpty(),
            AskedChange
                .entries
                .filter {
                    it.written in changes
                }.toSet(),
            copiedOf(said, fields[RequestPrompt.SHORT]).orEmpty(),
            copiedOf(said, fields[RequestPrompt.WHEN]),
            place = copiedOf(said, fields[RequestPrompt.PLACE]).orEmpty()
        )
    }

    private fun copiedOf(said: String, words: String?): String? = CopiedWords.of(
        words.orEmpty(),
        said,
        CopiedWords.Copy.FOLDED
    )
}
