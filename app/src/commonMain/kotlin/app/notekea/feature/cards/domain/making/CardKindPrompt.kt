package app.notekea.feature.cards.domain.making

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

object CardKindPrompt {
    val SCHEMA = "{\"type\":\"object\",\"properties\":{\"kind\":{\"enum\":[" +
        CardKind.entries.joinToString(",") { "\"${it.id}\"" } +
        "]}},\"required\":[\"kind\"]}"

    private val INSTRUCTIONS =
        "You sort a study flashcard, made from a sentence of someone's notes, by what it asks. The person " +
            "studies the card alone, months later, without the note. Reply with JSON, in \"kind\" the one of " +
            "these that fits what the card asks and answers:\n" +
            CardKind.entries.joinToString("\n") { "- ${it.id}: ${it.told}." }

    fun messages(title: String, card: ProposedCard): List<ChatMessage> = listOf(
        ChatMessage(ChatRole.SYSTEM, INSTRUCTIONS),
        ChatMessage(
            ChatRole.USER,
            "Note: $title\nSentence: ${card.sentence}\nQuestion: ${card.question}\nAnswer: ${card.answer}"
        )
    )
}
