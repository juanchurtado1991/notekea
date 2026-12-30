package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.frame.FrameQuestions
import app.notekea.feature.chat.domain.frame.Wording
import app.notekea.feature.chat.domain.frame.WordsTold
import app.notekea.feature.chat.domain.turn.TurnState

internal class LineDoubts(
    private val questions: FrameQuestions,
    private val textsOf: suspend (vaultPath: String, notes: List<NoteEntry>) -> Map<RelativePath, String>
) {
    class Judged(val changed: List<UnsettledEnd.Changed>, val doubt: UnsettledEnd.Doubt?)

    suspend fun of(state: TurnState, rewrites: List<ActionStep>): Judged {
        val told = mutableMapOf<RelativePath, WordsTold>()
        var judged = judged(UnsettledEnd.changedIn(state, rewrites, readOf(state)), state)

        // The loop ends because each round asks something not asked before, or returns.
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

    private suspend fun translatedOf(state: TurnState, text: String?): Wording? {
        val own = state.frame?.wordingOf(state.task)
        if (text == null || own == null) return null
        return questions.otherLanguageOf(text, own.request)?.let { questions.translated(own, it) }
    }
}
