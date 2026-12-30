package app.notekea.feature.cards.domain.making

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

object WorthPrompt {
    const val MAX_CARDS = 16
    const val MAX_NOTE_CHARS = 4_000

    val SCHEMA =
        "{\"type\":\"object\",\"properties\":{\"language\":{\"type\":\"string\"},\"lines\":{\"type\":\"array\"," +
            "\"maxItems\":$MAX_CARDS,\"items\":{\"type\":\"integer\"}}},\"required\":[\"language\",\"lines\"]}"

    // Without this, the E2B model sometimes thinks before its JSON, filling the reply's room and returning no cards.
    private const val AT_ONCE = "Reply with the JSON alone, at once."

    private const val INSTRUCTIONS =
        "You choose the lines of a note that are worth a study flashcard. Each line a card can come from has its " +
            "number before it, in square brackets, and a table's row has each cell after its column's name. " +
            "Write in \"language\" the language the note is written in, then in \"lines\" the numbers of the " +
            "lines that say knowledge to use again or a reference that stays (a definition, a parameter, a rate " +
            "or a finding; a rule or how something is done; a fixed price, a term of a contract, a legal date or " +
            "a warranty's end; a dose; who has which role; a lasting fact of a person, a place or a thing), " +
            "$MAX_CARDS at most. A property at the note's top, written after the note's name (Atlas, pages: 320), " +
            "is a line like any other when it says such a fact of what the note is about. Leave out " +
            "the notes' own data (when a note was made or changed, its tags or what kind of note it is, which " +
            "note holds what, a passing state such as pending or paid), stock or a rota that changes by the week " +
            "(what is left, who has a shift), a record of a day gone by (a receipt, a purchase, a sale, a row of " +
            "a log or of a trip's diary), a trivial preference or a passing remark, an open question, and what " +
            "one only looks up (a phone number, one amount of a budget). A note may have no such line. $AT_ONCE"

    fun messages(title: String, text: String, place: String? = null): List<ChatMessage> = listOf(
        ChatMessage(ChatRole.SYSTEM, INSTRUCTIONS),
        ChatMessage(ChatRole.USER, "Note \"$title\"${place?.let { ", $it" }.orEmpty()}:\n${text.take(MAX_NOTE_CHARS)}")
    )
}
