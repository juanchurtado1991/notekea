package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.frame.FrameQuestions
import app.notekea.chat.domain.frame.Wording
import app.notekea.chat.domain.frame.WordsTold
import app.notekea.chat.domain.turn.TurnState
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * Which line the turn changed the person is asked about at its end ([UnsettledEnd]). Before they are, the model is
 * asked what the code cannot know of the words, and the same rule judges again by its answer. It is never asked which
 * line.
 *
 * 1. When a line has a word alike one of the thing, the basic form of each, and the code compares the two: "tomatoes"
 *    and "tomato" are one word, "Luis" and "Luisa" are not. It is not shown the line.
 * 2. When the changed line writes no word of the request, or only words that every line has, what the request says in
 *    the language of the note, if it is another: a line of an English note is told by a request in Spanish. It is shown
 *    the start of the note to name its language, and not to translate, or it would copy a line.
 */
internal class LineDoubts(
    private val questions: FrameQuestions,
    private val textsOf: suspend (vaultPath: String, notes: List<NoteEntry>) -> Map<RelativePath, String>
) {
    /** The lines [changed], by all the model told of the words, and the one in [doubt], null when none is. */
    class Judged(val changed: List<UnsettledEnd.Changed>, val doubt: UnsettledEnd.Doubt?)

    /**
     * The changes [state] holds judged, those of the notes written again by their [rewrites]; a reply that cannot be
     * read leaves the doubt.
     */
    suspend fun of(state: TurnState, rewrites: List<ActionStep>): Judged {
        val told = mutableMapOf<RelativePath, WordsTold>()
        var judged = judged(UnsettledEnd.changedIn(state, rewrites, readOf(state)), state)

        // It ends: a round asks of a note what was not asked of it yet, a pair of words or its language, or returns.
        while (true) {
            val doubt = judged.doubt ?: return judged
            val note = doubt.changed.on.meant ?: return judged
            val texts = readOf(state, note)
            told[note] = askedMore(state, doubt, told[note] ?: WordsTold(), texts[note]) ?: return judged
            judged = judged(UnsettledEnd.changedIn(state, rewrites, texts, told), state)
        }
    }

    private fun judged(changed: List<UnsettledEnd.Changed>, state: TurnState): Judged =
        Judged(changed, UnsettledEnd.doubtOf(changed, state))

    private suspend fun readOf(state: TurnState, note: RelativePath? = null): Map<RelativePath, String> =
        textsOf(state.turn.vaultPath, UnsettledEnd.toRead(state, note))

    // What is [told] of the words for the note of [text] with one more answer; null when no question is left for it, or
    // the answer adds nothing.
    private suspend fun askedMore(
        state: TurnState,
        doubt: UnsettledEnd.Doubt,
        told: WordsTold,
        text: String?
    ): WordsTold? {
        val on = doubt.changed.on
        val lines = on.lines ?: return null
        val pairs = lines.alikeWords() - told.askedPairs

        if (pairs.isNotEmpty()) {
            val written = lines.entries.joinToString("\n") { it.label }
            val same = questions.sameWordsOf(pairs.toList(), on.wordingOf(state.task), written)
            return told.copy(askedPairs = told.askedPairs + pairs, sameWords = told.sameWords + same)
        }

        if (told.translated != null || !lines.isUnsaid(doubt.changed.line)) return null
        return translatedOf(state, text)?.let { told.copy(translated = it) }
    }

    // The request in the language of the note of [text], when it is another.
    private suspend fun translatedOf(state: TurnState, text: String?): Wording? {
        val own = state.frame?.wordingOf(state.task)
        if (text == null || own == null) return null
        return questions.otherLanguageOf(text, own.request)?.let { questions.translated(own, it) }
    }
}
