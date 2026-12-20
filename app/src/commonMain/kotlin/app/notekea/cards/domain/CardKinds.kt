package app.notekea.cards.domain

import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion

/**
 * What kind of thing a card asks, asked of the model a card a call: sorting one written card is all it does there.
 * Choosing a note's lines in one call lets through cards nobody studies.
 */
class CardKinds(
    private val llmEngine: LlmEngine,
    private val reader: CardsReader
) {
    /** The kind of [card], of the note named [title]; null when the model fails or its reply is no kind. */
    suspend fun of(title: String, card: ProposedCard): CardKind? {
        val json = ModelQuestion.jsonOf(
            llmEngine = llmEngine,
            messages = CardKindPrompt.messages(title = title, card = card),
            maxTokens = KIND_TOKENS,
            schema = CardKindPrompt.SCHEMA
        ) ?: return null

        return reader.kind(json = json)
    }

    private companion object {
        // Room for one field, written on its own line as the model indents it.
        const val KIND_TOKENS = 32
    }
}
