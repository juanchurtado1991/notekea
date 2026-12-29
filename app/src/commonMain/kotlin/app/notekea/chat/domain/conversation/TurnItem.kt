package app.notekea.chat.domain.conversation

import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.web.domain.WebSearchProblem

/**
 * One thing a turn holds after its question, in order: what it looked up, said or proposed, so the chat knows later
 * what it did.
 */
sealed interface TurnItem {
    /** A tool called: its [name] as the model names it, and what on ([target]). */
    data class Call(
        val name: String,
        val target: String,
        val isChange: Boolean = false
    ) : TurnItem

    /**
     * What the chat said, with the passages its `[n]` cite and the web [pages] it read, apart; the figures nothing
     * backs ([unbacked]), those read one of two ways ([assumed]) and why the web gave nothing ([webProblem]), told
     * under it. [isBeside] when it is the answer to a question asked beside a change.
     */
    data class Text(
        val text: String,
        val sources: List<AnswerSource>,
        val pages: List<ReadPage> = emptyList(),
        val unbacked: List<String> = emptyList(),
        val webProblem: WebSearchProblem? = null,
        val isBeside: Boolean = false,
        val assumed: List<String> = emptyList()
    ) : TurnItem

    /** The changes put on a card, how that ended, and the [problem] when they were not done. */
    data class Proposal(
        val changes: List<ProposedChange>,
        val outcome: ProposalOutcome,
        val problem: String?
    ) : TurnItem
}
