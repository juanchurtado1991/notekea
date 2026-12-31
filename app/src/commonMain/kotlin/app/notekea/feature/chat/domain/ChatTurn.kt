package app.notekea.feature.chat.domain

import app.notekea.core.web.domain.WebSearchProblem
import app.notekea.feature.chat.domain.answer.AnswerSource
import app.notekea.feature.chat.domain.conversation.TurnAsked
import app.notekea.feature.chat.domain.conversation.TurnItem
import app.notekea.feature.chat.domain.writing.ReadPage

data class ChatTurn(
    val question: String,
    val scope: ChatScope,
    val outcome: TurnOutcome,
    val items: List<TurnItem>,
    val scopeName: String?,
    val feedback: AnswerFeedback? = null,
    val asked: TurnAsked? = null
) {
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

    val isCut: Boolean get() = said.any { it.isCut }

    val readInPart: List<String> get() = said.flatMap { it.readInPart }

    val webProblem: WebSearchProblem? get() = said.firstNotNullOfOrNull { it.webProblem }

    val isAnswered: Boolean get() = said.any { it.isBeside }

    val calls: List<TurnItem.Call> get() = items.filterIsInstance<TurnItem.Call>()

    val proposal: TurnItem.Proposal?
        get() = items.filterIsInstance<TurnItem.Proposal>().lastOrNull()

    companion object {
        fun saidOf(said: TurnItem.Text): List<TurnItem> {
            val isSilent =
                said.text.isBlank() &&
                    said.sources.isEmpty() &&
                    said.unbacked.isEmpty() &&
                    said.readInPart.isEmpty() &&
                    said.webProblem == null

            return if (isSilent) emptyList() else listOf(said)
        }
    }
}
