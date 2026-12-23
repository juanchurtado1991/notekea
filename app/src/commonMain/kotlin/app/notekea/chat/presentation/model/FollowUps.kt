package app.notekea.chat.presentation.model

import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.answer.CitationMarks
import app.notekea.core.notes.domain.WebSourcesFolder

/**
 * What to ask next after an answer: the headings of the notes it read, uncited ones first as those are what the answer
 * left unsaid; at most [MOST].
 */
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
