package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.presentation.model.ChatEntry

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
