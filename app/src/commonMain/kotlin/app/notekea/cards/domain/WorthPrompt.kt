package app.notekea.cards.domain

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

/**
 * What the model is given to choose the lines of a note worth a flashcard (4.6), its one task in that call: the note,
 * a number before each line a card can come from, and the developer's rule of what is worth studying (2026-12-02).
 * It replies with the note's language and the lines' numbers, JSON ([SCHEMA]); each card is written in a call apart.
 */
object WorthPrompt {
    // A note's cards cover all of it, so a part has room for more than the few lines a short note holds. Parts of
    // 4 000 characters, not 8 000, the lines chosen the only cap: the E4B's long notes got 372 cards, not 216, cover
    // 49 % not 29 %, the judge passing 91 % of them as before (92 %, PR B, 2026-12-05).
    const val MAX_CARDS = 16
    const val MAX_NOTE_CHARS = 4_000

    // The note's language is written before its lines, and given to each card's writer: an English note gets
    // English questions.
    val SCHEMA =
        "{\"type\":\"object\",\"properties\":{\"language\":{\"type\":\"string\"},\"lines\":{\"type\":\"array\"," +
            "\"maxItems\":$MAX_CARDS,\"items\":{\"type\":\"integer\"}}},\"required\":[\"language\",\"lines\"]}"

    // Left to it, the E2B thought before its JSON on a note in eight, mostly notes with little worth a card, and its
    // thought took the reply's room or never ended: 27 of 217 notes got no cards. Told so, it wrote the JSON in all
    // eight notes tried (two before).
    private const val AT_ONCE = "Reply with the JSON alone, at once."

    private const val INSTRUCTIONS =
        "You choose the lines of a note that are worth a study flashcard. Each line a card can come from has its " +
            "number before it, in square brackets, and a table's row has each cell after its column's name. " +
            "Write in \"language\" the language the note is written in, then in \"lines\" the numbers of the " +
            "lines that say knowledge to use again or a reference that stays (a definition, a parameter, a rate " +
            "or a finding; a rule or how something is done; a fixed price, a term of a contract, a legal date or " +
            "a warranty's end; a dose; who has which role; a lasting fact of a person, a place or a thing), " +
            "$MAX_CARDS at most. A property at the note's top (a name, a colon, a value) is a line like any " +
            "other when it says such a fact of what the note is about (pages: 320, altitude: 2600 m). Leave out " +
            "the notes' own data (when a note was made or changed, its tags or what kind of note it is, which " +
            "note holds what, a passing state such as pending or paid), stock or a rota that changes by the week " +
            "(what is left, who has a shift), a record of a day gone by (a receipt, a purchase, a sale, a row of " +
            "a log or of a trip's diary), a trivial preference or a passing remark, an open question, and what " +
            "one only looks up (a phone number, one amount of a budget). A note may have no such line. $AT_ONCE"

    /**
     * [title] is the note's folders and title ("Trips/Norway 2023/Budget"); [text] is the note with its lines
     * numbered, or the part of it at [place] ("part 2 of 5") when it is cut into several.
     */
    fun messages(title: String, text: String, place: String? = null): List<ChatMessage> = listOf(
        ChatMessage(role = ChatRole.SYSTEM, text = INSTRUCTIONS),
        ChatMessage(
            role = ChatRole.USER,
            text = "Note \"$title\"${place?.let { ", $it" }.orEmpty()}:\n${text.take(n = MAX_NOTE_CHARS)}"
        )
    )
}
