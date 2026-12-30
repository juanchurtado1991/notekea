package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkResolver

internal object SavedAnswer {
    fun isSavable(entry: ChatEntry): Boolean =
        isKeepable(entry) && entry.sources.isNotEmpty() && entry.pages.isEmpty()

    fun isKeepable(entry: ChatEntry): Boolean {
        val isAnswer = entry.outcome == TurnOutcome.ANSWERED && entry.answer.isNotBlank()
        val isAsked = entry.askedBack != null || entry.options.isNotEmpty()

        return isAnswer &&
            !isAsked &&
            !entry.isAnswering
    }

    fun requestOf(request: String, entry: ChatEntry, vault: Collection<RelativePath>): TurnTask {
        val links = LinkResolver.of(vault + entry.sources.map { it.note })

        val sources = entry
            .sources
            .distinctBy { it.number }
            .joinToString("\n") { "[${it.number}] ${links.linkTo(it.note, RelativePath.ROOT)}" }

        val cited = if (sources.isEmpty()) "" else "\n\n$sources"
        return TurnTask(request, kept = "${entry.answer.trim()}$cited")
    }
}
