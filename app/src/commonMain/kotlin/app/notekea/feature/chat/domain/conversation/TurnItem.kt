package app.notekea.feature.chat.domain.conversation

import app.notekea.core.web.domain.WebSearchProblem
import app.notekea.feature.chat.domain.answer.AnswerSource
import app.notekea.feature.chat.domain.writing.ReadPage

sealed interface TurnItem {
    data class Call(
        val name: String,
        val target: String,
        val isChange: Boolean = false
    ) : TurnItem

    data class Text(
        val text: String,
        val sources: List<AnswerSource>,
        val pages: List<ReadPage> = emptyList(),
        val unbacked: List<String> = emptyList(),
        val webProblem: WebSearchProblem? = null,
        val isBeside: Boolean = false,
        val assumed: List<String> = emptyList(),
        val isCut: Boolean = false,
        val readInPart: List<String> = emptyList()
    ) : TurnItem

    data class Proposal(
        val changes: List<ProposedChange>,
        val outcome: ProposalOutcome,
        val problem: String?
    ) : TurnItem
}
