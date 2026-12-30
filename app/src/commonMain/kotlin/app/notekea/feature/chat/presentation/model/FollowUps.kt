package app.notekea.feature.chat.presentation.model

import app.notekea.core.notes.domain.files.WebSourcesFolder
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.domain.answer.AnswerSource
import app.notekea.feature.chat.domain.answer.CitationMarks

object FollowUps {
    const val MOST = 3

    fun of(entry: ChatEntry): List<String> {
        if (entry.outcome != TurnOutcome.ANSWERED) return emptyList()

        val cited = CitationMarks
            .of(text = entry.answer)
            .map { it.number }
            .toSet()

        return entry
            .sources
            .sortedBy {
                it.number in cited
            }.filterNot { isClipOwn(it) }
            .mapNotNull { it.headingPath.lastOrNull()?.trim() }
            .filter { heading ->
                heading.isNotEmpty() && !heading.equals(entry.question, true)
            }.distinctBy { it.lowercase() }
            .take(MOST)
    }

    private fun isClipOwn(source: AnswerSource): Boolean =
        WebSourcesFolder.holds(source.note) && source.headingPath.lastOrNull()?.trim() in WebSourcesFolder.OWN_TITLES
}
