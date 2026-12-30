package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.feature.chat.domain.model.ModelJson
import app.notekea.feature.chat.domain.model.fieldsOf
import app.notekea.feature.chat.domain.turn.Chosen
import app.notekea.feature.chat.domain.turn.TurnState

internal class OneOrMore(private val llmEngine: LlmEngine, private val modelJson: ModelJson) {
    suspend fun openIn(state: TurnState): List<RelativePath> {
        val frame = state.frame?.takeIf { it.isEvery } ?: return emptyList()
        val notes = ChangedNotes.of(state.turn.work.changes, state)
        if (notes.size < 2 || state.task.isAnswered(notes.map { Chosen(it) })) return emptyList()

        val question = "Request: ${state.task.text}\n\nWhat it is about: ${frame.words.orEmpty()}"
        val number = state.marks.getOrPut(question) { fieldsOf(question) }[NUMBER]
        return if (number == MORE) emptyList() else notes
    }

    private suspend fun fieldsOf(question: String): Map<String, String> = ModelQuestion
        .fieldsOf(
            llmEngine,
            modelJson,
            listOf(ChatMessage(ChatRole.SYSTEM, INSTRUCTIONS), ChatMessage(ChatRole.USER, question)),
            REPLY_TOKENS,
            "{\"type\":\"object\",\"properties\":{\"$SHOWN\":{\"type\":\"string\"}," +
                "\"$NUMBER\":{\"enum\":[\"$ONE\",\"$MORE\",\"$UNCLEAR\"]}},\"required\":[\"$SHOWN\",\"$NUMBER\"]}"
        ).orEmpty()

    companion object {
        private const val REPLY_TOKENS = 100
        private const val SHOWN = "shown"
        private const val NUMBER = "number"
        private const val ONE = "one"
        private const val MORE = "more"
        private const val UNCLEAR = "unclear"

        const val INSTRUCTIONS =
            """A person asks their notes app for something. You get the request, and the words for what it is about,
which may be in another language: only the request counts. First write "shown": the words of the request that show
whether they speak of a single one or of more, copied as written (an article, a noun with its ending, "all", "every"),
or "" when its language marks no number and no word says it. Then write "number": "one" when those words are of a single
one, "more" when they are of several or of all there are, "unclear" when "shown" is "". How many there really are does
not matter. Reply with JSON: {"shown":"","number":"one"}"""
    }
}
