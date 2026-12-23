package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkResolver

/**
 * An answer kept as a note, word for word: its text, and the notes its citations name as links, so "[1]" still leads
 * somewhere.
 */
internal object SavedAnswer {
    /** Whether [entry] is an answer from the notes, finished: no question back, no choice, no web page's answer. */
    fun isSavable(entry: ChatEntry): Boolean =
        isKeepable(entry) && entry.sources.isNotEmpty() && entry.pages.isEmpty()

    /**
     * Whether a typed message can ask to keep [entry] as a note: a finished answer with no question back nor choice; a
     * web answer and a vault overview count too.
     */
    fun isKeepable(entry: ChatEntry): Boolean {
        val isAnswer = entry.outcome == TurnOutcome.ANSWERED && entry.answer.isNotBlank()
        val isAsked = entry.askedBack != null || entry.options.isNotEmpty()

        return isAnswer &&
            !isAsked &&
            !entry.isAnswering
    }

    /**
     * [request] with [entry]'s answer to keep under it, as the text a new note is made of, its sources linked as the
     * [vault]'s files are.
     */
    fun requestOf(request: String, entry: ChatEntry, vault: Collection<RelativePath>): TurnTask {
        val links = LinkResolver.of(vault + entry.sources.map { it.note })

        // The new note's folder is not chosen yet, so each is linked as from the vault's root, where any note finds it.

        val sources = entry
            .sources
            .distinctBy { it.number }
            .joinToString("\n") { "[${it.number}] ${links.linkTo(it.note, RelativePath.ROOT)}" }

        val cited = if (sources.isEmpty()) "" else "\n\n$sources"
        return TurnTask(request, kept = "${entry.answer.trim()}$cited")
    }
}
