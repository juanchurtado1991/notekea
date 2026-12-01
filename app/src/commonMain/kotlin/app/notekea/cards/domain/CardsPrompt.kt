package app.notekea.cards.domain

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

/**
 * What the model is given to make flashcards of a note (4.6): the note, and how to write them: the note's sentence
 * first, copied exactly, then a question it answers and a short answer from it. The reply is JSON ([SCHEMA]).
 */
object CardsPrompt {
    // Every sentence worth studying gets its card (the developer, 2026-11-26: a note's cards cover all of it); eight
    // a part left two of three such sentences without one (the judge's cover, 32 %, 2026-11-27).
    const val MAX_CARDS = 16
    const val MAX_NOTE_CHARS = 8_000

    // The note's language first, named by the model: asked for the sentence first, the E4B wrote Spanish
    // questions for English notes (the cards' set, 2026-11-26).
    val SCHEMA =
        "{\"type\":\"object\",\"properties\":{\"language\":{\"type\":\"string\"},\"cards\":{\"type\":\"array\"," +
            "\"maxItems\":$MAX_CARDS,\"items\":{\"type\":\"object\",\"properties\":{\"sentence\":{\"type\":\"string\"}," +
            "\"question\":{\"type\":\"string\"},\"answer\":{\"type\":\"string\"}}," +
            "\"required\":[\"sentence\",\"question\",\"answer\"]}}},\"required\":[\"language\",\"cards\"]}"

    // A question that names what it asks about: "¿Cuál es la renta?" with no flat named was a card the developer
    // could not answer without the note, ten of forty in the review of 2026-11-27.
    private const val INSTRUCTIONS =
        "You make flashcards to study a note. First write in \"language\" the language the note is written " +
            "in. Then make one card for every sentence of the note with something worth remembering (a fact, a " +
            "figure, a name, a date, a definition, a rule), none for a sentence with nothing to study, up to " +
            "$MAX_CARDS. For each card, copy into \"sentence\" that sentence exactly as written, then write a " +
            "question it answers and its short answer of a few words, taken from that sentence, both in that " +
            "language. The question names what it asks about, so it is understood without the note: not " +
            "\"What is the rent?\" but \"What is the monthly rent of the flat on Calle Sol?\", taking the name " +
            "from the note when the sentence leaves it out. The answer keeps the sentence's limits (\"up to\", " +
            "\"each year\")."

    /** [text] is the note, or the part of it at [place] ("part 2 of 5") when it is cut into several. */
    fun messages(title: String, text: String, place: String? = null): List<ChatMessage> = listOf(
        ChatMessage(role = ChatRole.SYSTEM, text = INSTRUCTIONS),
        ChatMessage(
            role = ChatRole.USER,
            text = "Note \"$title\"${place?.let { ", $it" }.orEmpty()}:\n${text.take(n = MAX_NOTE_CHARS)}"
        )
    )
}
