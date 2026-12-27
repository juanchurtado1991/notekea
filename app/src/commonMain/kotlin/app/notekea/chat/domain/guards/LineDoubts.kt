package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.frame.FrameQuestions
import app.notekea.chat.domain.frame.SaidWords
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.turn.TurnState
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * Which line the person is asked about at the end of a turn ([UnsettledEnd]). When the request writes no word of that
 * line, or only words that every line has, the model is asked first for the request in the language of the note, and
 * the same rule judges by those words too: a line of an English note is told by a request in Spanish. The model tells
 * no line, nor is shown any when it says it.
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
        var doubt = UnsettledEnd.of(state, readOf(state), said, rewrites)

        // Each note is translated for once: judged by those words, the doubt goes, stays, or is of another note.
        while (true) {
            val note = doubt?.takeIf { it.isUnsaid }?.meant
            if (note == null || note in said) return doubt

            val texts = readOf(state, note)
            said[note] = saidIn(state, texts[note]) ?: return doubt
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
