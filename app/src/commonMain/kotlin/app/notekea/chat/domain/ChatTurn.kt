package app.notekea.chat.domain

import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.conversation.TurnAsked
import app.notekea.chat.domain.conversation.TurnItem
import app.notekea.chat.domain.writing.ReadPage

/**
 * A question of the chat and all that followed: asked of [scope] (the note or folder [scopeName] names, when not the
 * vault), the [items] it looked up, said and proposed, in order, how it ended, the person's [feedback] and
 * the [language] it was answered in, by its English name (null in an older history). Kept in the vault's chat history.
 */
data class ChatTurn(
    val question: String,
    val scope: ChatScope,
    val outcome: TurnOutcome,
    val items: List<TurnItem>,
    val scopeName: String?,
    val feedback: AnswerFeedback? = null,
    val language: String? = null,
    // The options it ended asking to choose from, and the request they are for; null when it asked nothing.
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
        saidOf(answer, sources),
        scopeName
    )

    private val said: List<TurnItem.Text> get() = items.filterIsInstance<TurnItem.Text>()

    val answer: String get() = said.joinToString("\n") { it.text }

    val sources: List<AnswerSource> get() = said.flatMap { it.sources }

    val pages: List<ReadPage> get() = said.flatMap { it.pages }

    val calls: List<TurnItem.Call> get() = items.filterIsInstance<TurnItem.Call>()

    val proposal: TurnItem.Proposal?
        get() = items.filterIsInstance<TurnItem.Proposal>().lastOrNull()

    companion object {
        /** What a turn said as its items: none when it said nothing. */
        fun saidOf(
            answer: String,
            sources: List<AnswerSource>,
            pages: List<ReadPage> = emptyList()
        ): List<TurnItem> {
            val isSilent = answer.isBlank() && sources.isEmpty()
            if (isSilent) return emptyList()
            val text = TurnItem.Text(answer, sources, pages)
            return listOf(text)
        }
    }
}
