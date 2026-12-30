package app.notekea.feature.cards.domain.making

import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion

class CardKinds(private val llmEngine: LlmEngine, private val reader: CardsReader) {
    suspend fun of(title: String, card: ProposedCard): CardKind? {
        val json = ModelQuestion.jsonOf(
            llmEngine,
            CardKindPrompt.messages(title, card),
            KIND_TOKENS,
            CardKindPrompt.SCHEMA
        ) ?: return null

        return reader.kind(json)
    }

    private companion object {
        const val KIND_TOKENS = 32
    }
}
