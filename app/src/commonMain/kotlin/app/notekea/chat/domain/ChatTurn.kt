package app.notekea.chat.domain

import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.conversation.TurnAsked
import app.notekea.chat.domain.conversation.TurnItem
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.web.domain.WebSearchProblem

/**
 * A question of the chat and all that followed: asked of [scope] (the note or folder [scopeName] names, when not the
 * vault), the [items] it looked up, said and proposed, in order, how it ended, and the person's [feedback]. Kept in
 * the vault's chat history.
 */
data class ChatTurn(
    val question: String,
    val scope: ChatScope,
    val outcome: TurnOutcome,
    val items: List<TurnItem>,
    val scopeName: String?,
    val feedback: AnswerFeedback? = null,
    // The request it worked on and the options it ended asking to choose from; null when nothing was chosen or asked.
    val asked: TurnAsked? = null
) {
    /** A question that was only answered: its [answer] text and the [sources] it cites as `[n]`. */
    constructor(
        question: String,
        scope: ChatScope,
        outcome: TurnOutcome,
        answer: String,
        sources: List<AnswerSource>,
        scopeName: String?
    ) : this(
        question,
        scope,
        outcome,
        saidOf(TurnItem.Text(answer, sources)),
        scopeName
    )

    private val said: List<TurnItem.Text> get() = items.filterIsInstance<TurnItem.Text>()

    val answer: String get() = said.joinToString("\n") { it.text }

    val sources: List<AnswerSource> get() = said.flatMap { it.sources }

    val pages: List<ReadPage> get() = said.flatMap { it.pages }

    val unbacked: List<String> get() = said.flatMap { it.unbacked }

    val assumed: List<String> get() = said.flatMap { it.assumed }

    val webProblem: WebSearchProblem? get() = said.firstNotNullOfOrNull { it.webProblem }

    /** Whether its [answer] is that to a question asked beside a change. */
    val isAnswered: Boolean get() = said.any { it.isBeside }

    val calls: List<TurnItem.Call> get() = items.filterIsInstance<TurnItem.Call>()

    val proposal: TurnItem.Proposal?
        get() = items.filterIsInstance<TurnItem.Proposal>().lastOrNull()

    companion object {
        /** What a turn [said] as its items: none when it said nothing. */
        fun saidOf(said: TurnItem.Text): List<TurnItem> {
            val isSilent =
                said.text.isBlank() &&
                    said.sources.isEmpty() &&
                    said.unbacked.isEmpty() &&
                    said.webProblem == null

            return if (isSilent) emptyList() else listOf(said)
        }
    }
}
