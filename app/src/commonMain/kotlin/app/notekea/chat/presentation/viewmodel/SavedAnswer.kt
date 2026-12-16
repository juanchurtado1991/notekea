package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.presentation.model.ChatEntry

/**
 * An answer kept as a note, word for word: its text, and the notes its citations name as links, so "[1]" still leads
 * somewhere ("ok save that" saved nothing, the held-out suite of 2026-12-10).
 */
internal object SavedAnswer {
    /** Whether [entry] is an answer from the notes, finished: no question back, no choice, no web page's answer. */
    fun isSavable(entry: ChatEntry): Boolean {
        val isAnswer = entry.outcome == TurnOutcome.ANSWERED && entry.answer.isNotBlank()
        val isAsked = entry.askedBack != null || entry.options.isNotEmpty()
        val isFromNotes = entry.sources.isNotEmpty() && entry.pages.isEmpty()

        return isAnswer &&
            !isAsked &&
            isFromNotes &&
            !entry.isAnswering
    }

    /**
     * Whether a typed message can ask to keep [entry] as a note: a finished answer, no question back, choice or lack
     * alone. A web page's keeps its links ("save that to a new note" found no page to write from, practice web 11,
     * 2026-12-15), and an overview of the vault, which cites no note, is kept too.
     */
    fun isKeepable(entry: ChatEntry): Boolean {
        val isAnswer = entry.outcome == TurnOutcome.ANSWERED && entry.answer.isNotBlank()
        val isAsked = entry.askedBack != null || entry.options.isNotEmpty()

        return isAnswer &&
            !isAsked &&
            !AnswerPrompt.saysOnlyLack(text = entry.answer) &&
            !entry.isAnswering
    }

    /**
     * [request] with [entry]'s answer under it after a blank line, the text a new note is made of (`PastedText`) and
     * none of the person's own words; the request's markers it may hold lose their blank line, so none cuts it.
     */
    fun requestOf(request: String, entry: ChatEntry): String {
        val sources = entry
            .sources
            .distinctBy { it.number }
            .joinToString(separator = "\n") { "[${it.number}] [[${it.note.nameWithoutExtension}]]" }

        val cited = if (sources.isEmpty()) "" else "\n\n$sources"

        val answer = MARKERS.fold(initial = entry.answer.trim()) { text, marker ->
            text.replace(
                oldValue = marker,
                newValue = marker.removePrefix(prefix = "\n")
            )
        }

        return "$request${PastedText.KEPT}$answer$cited"
    }

    private val MARKERS = listOf(PastedText.ASKED_BACK, PastedText.GOES_ON)
}
