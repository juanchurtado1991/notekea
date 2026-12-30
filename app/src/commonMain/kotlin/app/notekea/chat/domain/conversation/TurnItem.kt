package app.notekea.chat.domain.conversation

import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.web.domain.WebSearchProblem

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
        val assumed: List<String> = emptyList()
    ) : TurnItem

    data class Proposal(
        val changes: List<ProposedChange>,
        val outcome: ProposalOutcome,
        val problem: String?
    ) : TurnItem
}
