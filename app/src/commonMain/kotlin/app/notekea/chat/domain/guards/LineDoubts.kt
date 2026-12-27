package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.frame.FrameQuestions
import app.notekea.chat.domain.frame.SaidWords
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.turn.TurnState
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * Which line the person is asked about at the end of a turn ([UnsettledEnd]). Before they are, the model is asked what
 * the code cannot know of the words, and the same rule judges again by its answer. The model tells no line, nor is
 * shown any.
 *
 * 1. When a line has a word alike one of the thing, whether both are one word: "tomatoes" and "tomato" are, "Luis" and
 *    "Luisa" are not.
 * 2. When the changed line writes no word of the request, or only words that every line has, what the request says in
 *    the language of the note, if it is another: a line of an English note is told by a request in Spanish.
 */
internal class LineDoubts(
    private val questions: FrameQuestions,
    private val textsOf: suspend (vaultPath: String, notes: List<NoteEntry>) -> Map<RelativePath, String>
) {
    /**
     * The frame that asks, or null when nothing is in doubt, of the changes [state] holds, those of the notes
     * written again by their [rewrites]; a reply that cannot be read leaves the doubt.
     */
    suspend fun of(state: TurnState, rewrites: List<ActionStep>): TaskFrame? {
        val said = mutableMapOf<RelativePath, SaidWords>()
        val judged = mutableSetOf<Pair<RelativePath, Pair<String, String>>>()
        val translated = mutableSetOf<RelativePath>()
        var doubt = UnsettledEnd.of(state, readOf(state), said, rewrites)

        // Each is asked once of a note: judged by the answer, the doubt goes, stays, or is of another note.
        while (true) {
            val note = doubt?.meant ?: return doubt
            val texts = readOf(state, note)
            val alike = doubt.alikeWords.filter { (note to it) !in judged }

            val answer = when {
                alike.isNotEmpty() -> {
                    judged += alike.map { note to it }
                    SaidWords("", "", questions.sameWordsOf(state.task.own, alike))
                }

                doubt.isUnsaid && translated.add(note) -> {
                    saidIn(state, texts[note]) ?: return doubt
                }

                else -> {
                    return doubt
                }
            }

            said[note] = said[note]?.with(answer) ?: answer
            doubt = UnsettledEnd.of(state, texts, said, rewrites)
        }
    }

    private suspend fun readOf(state: TurnState, note: RelativePath? = null): Map<RelativePath, String> =
        textsOf(state.turn.vaultPath, UnsettledEnd.toRead(state, note))

    // What the request says in the language of the note of [text], when it is another.
    private suspend fun saidIn(state: TurnState, text: String?): SaidWords? {
        val own = state.frame?.saidOf(state.task)
        if (text == null || own == null) return null
        return questions.otherLanguageOf(text, own.request)?.let { questions.saidIn(it, own) }
    }
}
