package app.notekea.chat.domain.guards

import app.notekea.chat.domain.context.ModelProfile
import app.notekea.chat.domain.frame.FramePrompts
import app.notekea.chat.domain.model.ModelJson
import app.notekea.chat.domain.model.YesNoMarks
import app.notekea.chat.domain.turn.Chosen
import app.notekea.chat.domain.turn.TurnState
import app.notekea.core.llm.domain.LlmEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.flow.toList

/**
 * Which things of a kind a request may mean: the model marks each, all in one call, and of each kind [MOST] times a
 * turn at most. The same question is not asked twice in a turn.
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
        NOTES_ADDED_TO("notes", wordsToAdd("notes", "note")),
        PLACES("lists and tables", wordsToAdd("lists and tables", "list or table"))
    }

    /** Those of [alike] the model marks, of as many as are [fitting]; null when it is not asked, or a mark is missing. */
    suspend fun markedOf(alike: Flow<Alike>, things: Things, state: TurnState): List<Alike>? {
        val shown = fitting(alike, things, state)
        if (shown.size < 2) return null

        val question = textOf(shown, things, state)
        // The same notes may be asked about in two ways, which are two questions.
        val kind = "${things.name}\n"
        val key = kind + question
        val asked = state.marks.keys.filter { it.startsWith(kind) }
        if (key !in asked && asked.size >= MOST) return null

        val ids = shown.indices.map { "${it + 1}" }

        val marks = state.marks.getOrPut(key) {
            YesNoMarks.of(llmEngine, modelJson, things.instructions, question, ids).orEmpty()
        }

        val isRead = marks.keys.containsAll(ids)
        return if (isRead) shown.filterIndexed { at, _ -> marks[ids[at]] == FramePrompts.YES } else null
    }

    /** The first of [alike] that one question has room for, in the vault's order; those past them are not read. */
    suspend fun fitting(alike: Flow<Alike>, things: Things, state: TurnState): List<Alike> {
        val fixed = llmEngine.countTokens(things.instructions + textOf(emptyList(), things, state))
        var left = ModelProfile.of(llmEngine).contextTokens - fixed - YesNoMarks.REPLY_TOKENS - MARGIN_TOKENS

        return alike
            .takeWhile { one ->
                left -= llmEngine.countTokens(one.text) + NUMBER_TOKENS + YesNoMarks.MARK_TOKENS
                left >= 0
            }.toList()
            .sortedWith(compareBy({ it.chosen.note.value }, { it.at }))
    }

    private fun textOf(shown: List<Alike>, things: Things, state: TurnState): String {
        val listed = shown.withIndex().joinToString("\n") { (at, one) -> "${at + 1}: ${one.text}" }
        return "The ${things.written}:\n$listed\n\nRequest: ${state.task.text}"
    }

    companion object {
        /**
         * The calls of a turn in the words of each of [Things], as one that changes many things one by one would else
         * make a call for each. Two, as a request of one thing seldom changes more than two; and each by itself, so
         * that the calls about notes never leave a list unasked.
         */
        const val MOST = 2

        // The number before each thing, and what the engine writes around the messages.
        private const val NUMBER_TOKENS = 4
        private const val MARGIN_TOKENS = 64
    }
}

// Which of the [things], each a [thing], something new is added to.
private fun wordsToAdd(things: String, thing: String): String =
    """A person asks their notes app to add something. Below are the $things of theirs it could be added to,
numbered. For each, say whether the request may mean it: "yes" when what the request says of where to add it is true of
it, "no" when some of it is not, or when nothing in it shows that it is meant. What is to be added is not there yet, and
is no reason for a "no". When what is added is a new $thing of its own, every one is "no". The request may be in another
language than the $things. Judge each alone: one, several or none may be meant. Reply with JSON, every number marked:
{"1":"yes","2":"no"}"""
