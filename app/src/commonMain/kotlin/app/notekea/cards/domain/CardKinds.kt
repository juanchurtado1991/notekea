package app.notekea.cards.domain

import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText

/**
 * What kind of thing a card asks, asked of the model a card a call: sorting one written card is all it does there.
 * Choosing a note's lines in one call let through cards nobody studies (94 of the 12B's 300, 2026-12-02).
 */
class CardKinds(
    private val llmEngine: LlmEngine,
    private val reader: CardsReader
) {
    /** The kind of [card], of the note named [title]; null when the model fails or its reply is no kind. */
    suspend fun of(title: String, card: ProposedCard): CardKind? {
        val json = try {
            ReplyText.of(
                llmEngine = llmEngine,
                messages = CardKindPrompt.messages(title = title, card = card),
                options = GenerationOptions(
                    maxTokens = KIND_TOKENS,
                    temperature = 0f,
                    jsonSchema = CardKindPrompt.SCHEMA
                )
            )
        } catch (_: LlmException) {
            return null
        }

        return reader.kind(json = json)
    }

    private companion object {
        // Room for one field, written on its own line as the model indents it.
        const val KIND_TOKENS = 32
    }
}
