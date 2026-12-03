package app.notekea.cards.domain

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

/**
 * What the model is given to say what kind of thing one card asks (4.6), its one task in that call: the card, its
 * sentence and its note's name, and the kinds to choose among ([CardKind]). It replies with one, JSON ([SCHEMA]).
 */
object CardKindPrompt {
    val SCHEMA = "{\"type\":\"object\",\"properties\":{\"kind\":{\"enum\":[" +
        CardKind.entries.joinToString(separator = ",") { "\"${it.id}\"" } +
        "]}},\"required\":[\"kind\"]}"

    private val INSTRUCTIONS =
        "You sort a study flashcard, made from a sentence of someone's notes, by what it asks. The person " +
            "studies the card alone, months later, without the note. Reply with JSON, in \"kind\" the one of " +
            "these that fits what the card asks and answers:\n" +
            CardKind.entries.joinToString(separator = "\n") { "- ${it.id}: ${it.told}." }

    /** [title] is the note's folders and title; [card] the card as it would be kept. */
    fun messages(title: String, card: ProposedCard): List<ChatMessage> = listOf(
        ChatMessage(role = ChatRole.SYSTEM, text = INSTRUCTIONS),
        ChatMessage(
            role = ChatRole.USER,
            text = "Note: $title\nSentence: ${card.sentence}\nQuestion: ${card.question}\nAnswer: ${card.answer}"
        )
    )
}
