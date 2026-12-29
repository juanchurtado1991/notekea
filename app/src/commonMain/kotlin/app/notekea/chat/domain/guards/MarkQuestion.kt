package app.notekea.chat.domain.guards

import app.notekea.chat.domain.context.ModelProfile
import app.notekea.chat.domain.frame.FramePrompts
import app.notekea.chat.domain.model.ModelJson
import app.notekea.chat.domain.model.fieldsOf
import app.notekea.chat.domain.turn.Chosen
import app.notekea.chat.domain.turn.TurnState
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.flow.toList

/**
 * Which things of a kind a request may mean: the model marks each, all in one call, and [MOST] times a turn at most.
 * The same question is not asked twice in a turn.
 */
internal class MarkQuestion(
    private val llmEngine: LlmEngine,
    private val modelJson: ModelJson
) {
    /** What an option stands for ([chosen]), as the model is shown it ([text]); [at] is its place in its note. */
    class Alike(val chosen: Chosen, val text: String, val at: Int = 0)

    /** The kinds of things, each asked about in the words measured best for it (docs/agent-frame.md). */
    enum class Things(val written: String, val instructions: String) {
        NOTES(
            "notes",
            """A person asks their notes app for a change, and the app has to know which of their notes it is
made to. Below are those there are, numbered. Someone who knows only the request and these notes is asked which it could be.
Mark "yes" each one they could not rule out by what the request says, in whatever language it is said, and "no" each one
the request rules out or has nothing to do with. When the request asks to add something new, none of what is written is
changed: every one is "no". Reply with JSON, every number marked: {"1":"yes","2":"no"}"""
        ),
        LINES(
            "lines",
            """A person asks their notes app for a change. Below are the lines of theirs it could be made to,
numbered. For each, say whether the request may mean it: "yes" when what the request says of the thing to change is true
of it, "no" when some of it is not, or when nothing in it shows that it is meant. What the request wants it to become is
not there yet, and is no reason for a "no". The request may be in another language than the lines. Judge each alone:
one, several or none may be meant. Reply with JSON, every number marked: {"1":"yes","2":"no"}"""
        ),
        NOTES_ADDED_TO(
            "notes",
            """A person asks their notes app to add something. Below are the notes of theirs it could be added to,
numbered. For each, say whether the request may mean it: "yes" when what the request says of where to add it is true of
it, "no" when some of it is not, or when nothing in it shows that it is meant. What is to be added is not there yet, and
is no reason for a "no". When what is added is a new note of its own, every one is "no". The request may be in another
language than the notes. Judge each alone: one, several or none may be meant. Reply with JSON, every number marked:
{"1":"yes","2":"no"}"""
        ),
        PLACES(
            "lists and tables",
            """A person asks their notes app to add something. Below are the lists and tables of theirs it could be added to,
numbered. For each, say whether the request may mean it: "yes" when what the request says of where to add it is true of
it, "no" when some of it is not, or when nothing in it shows that it is meant. What is to be added is not there yet, and
is no reason for a "no". When what is added is a new list or table of its own, every one is "no". The request may be in another
language than the lists and tables. Judge each alone: one, several or none may be meant. Reply with JSON, every number marked:
{"1":"yes","2":"no"}"""
        )
    }

    /** Those of [alike] the model marks, of as many as are [fitting]; null when it is not asked, or a mark is missing. */
    suspend fun markedOf(alike: Flow<Alike>, things: Things, state: TurnState): List<Alike>? {
        val shown = fitting(alike, things, state)
        if (shown.size < 2) return null

        val question = textOf(shown, things, state)
        val isOneTooMany = question !in state.marks && state.marks.size >= MOST
        if (isOneTooMany) return null

        val marks = state.marks.getOrPut(question) { marksOf(question, things, shown.size) }
        val isRead = shown.indices.all { "${it + 1}" in marks }
        return if (isRead) shown.filterIndexed { at, _ -> marks["${at + 1}"] == FramePrompts.YES } else null
    }

    /** The first of [alike] that one question has room for, in the vault's order; those past them are not read. */
    suspend fun fitting(alike: Flow<Alike>, things: Things, state: TurnState): List<Alike> {
        val fixed = llmEngine.countTokens(things.instructions + textOf(emptyList(), things, state))
        var left = ModelProfile.of(llmEngine).contextTokens - fixed - REPLY_TOKENS - MARGIN_TOKENS

        return alike
            .takeWhile { one ->
                left -= llmEngine.countTokens(one.text) + NUMBER_TOKENS + MARK_TOKENS
                left >= 0
            }.toList()
            .sortedWith(compareBy({ it.chosen.note.value }, { it.at }))
    }

    private fun textOf(shown: List<Alike>, things: Things, state: TurnState): String {
        val listed = shown.withIndex().joinToString("\n") { (at, one) -> "${at + 1}: ${one.text}" }
        return "The ${things.written}:\n$listed\n\nRequest: ${state.task.text}"
    }

    private suspend fun marksOf(question: String, things: Things, size: Int): Map<String, String> {
        val ids = (1..size).map { "\"$it\"" }
        val mark = "{\"enum\":[\"${FramePrompts.YES}\",\"${FramePrompts.NO}\"]}"

        return ModelQuestion
            .fieldsOf(
                llmEngine,
                modelJson,
                listOf(
                    ChatMessage(ChatRole.SYSTEM, things.instructions),
                    ChatMessage(ChatRole.USER, question)
                ),
                REPLY_TOKENS + MARK_TOKENS * size,
                "{\"type\":\"object\",\"properties\":{" +
                    ids.joinToString(",") { "$it:$mark" } +
                    "},\"required\":[${ids.joinToString(",")}]}"
            ).orEmpty()
    }

    companion object {
        /** Of the note a turn changes, and of the line or the list. */
        const val MOST = 2
        private const val REPLY_TOKENS = 40
        private const val MARK_TOKENS = 10

        // The number before each thing, and what the engine writes around the messages.
        private const val NUMBER_TOKENS = 4
        private const val MARGIN_TOKENS = 64
    }
}
