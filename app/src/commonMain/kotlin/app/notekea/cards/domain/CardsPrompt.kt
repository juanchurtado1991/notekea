package app.notekea.cards.domain

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

/**
 * What the model is given to make flashcards of a note (4.6): the note, a number before each line a card can come
 * from, and how to write each card: its line's number, its subject, whether it lasts, then a question naming that
 * subject and a short answer. JSON ([SCHEMA]).
 */
object CardsPrompt {
    // Every sentence worth studying gets its card: a note's cards cover all of it, so a part of a note has room
    // for more than the few sentences a short note holds.
    const val MAX_CARDS = 16
    const val MAX_NOTE_CHARS = 8_000

    // Each field is written before the ones that depend on it: the note's language before any card (so an English
    // note gets English questions), and of a card, its line, what it is about and whether it lasts before the
    // question that must name that subject.
    val SCHEMA =
        "{\"type\":\"object\",\"properties\":{\"language\":{\"type\":\"string\"},\"cards\":{\"type\":\"array\"," +
            "\"maxItems\":$MAX_CARDS,\"items\":{\"type\":\"object\",\"properties\":{\"line\":{\"type\":\"integer\"}," +
            "\"subject\":{\"type\":\"string\"},\"lasting\":{\"enum\":[\"yes\",\"no\"]}," +
            "\"question\":{\"type\":\"string\"},\"answer\":{\"type\":\"string\"}}," +
            "\"required\":[\"line\",\"subject\",\"lasting\",\"question\",\"answer\"]}}}," +
            "\"required\":[\"language\",\"cards\"]}"

    // A card is studied alone, without the note's title or folder: its question names its subject ("What is the
    // monthly rent of the flat on Calle Sol?", never "What is the rent?") and asks one fact, what is worth knowing
    // for long, and its answer says only what its line says. The developer's review of 2026-12-02: of forty cards,
    // twelve asked two things at once and nine were of what nobody studies. A task and a dated row are not named:
    // they never reach the model ([StudiedText]).
    private const val INSTRUCTIONS =
        "You make flashcards to study a note. Each card is studied alone, later, without the note's title or " +
            "folder. Each line of the note a card can come from has its number before it, in square brackets. " +
            "First write in \"language\" the language the note is written in. Then make cards for what the note " +
            "says that is worth remembering for long (a fact, a name, a rule or how something is done, a " +
            "definition, a figure that stays true), up to $MAX_CARDS, one fact a card: a line with two facts (a " +
            "date and a place, an amount and its deadline, a start and an end) gets a card for each. Make none " +
            "for a record of a day gone by (a receipt, a purchase, a shift, a row of a log or of a trip's diary), " +
            "a figure that changes, an open question or a pointer to another note, how the notes themselves are " +
            "kept, or what one only looks up (a phone number, one amount of a budget). For each card: write in " +
            "\"line\" the number of the line it is from; write in \"subject\" who or what it is about, in a few " +
            "words of the note, from its title or its folders when the line leaves it out, and whose or which it " +
            "is when a name alone would not tell (\"the Norway 2023 trip\", \"Leo, the neighbours' son\"); say " +
            "in \"lasting\" yes when it stays worth knowing, no when it is one of those; then write a question " +
            "that names the subject and asks that one fact (\"What is the monthly rent of the flat on Calle " +
            "Sol?\", never \"What is the rent?\", never two questions joined by \"and\"), and its short answer, " +
            "both in that language. The answer takes its words from that line only, with the line's limits " +
            "(\"up to\", \"each year\")."

    /**
     * [title] is the note's folders and title ("Trips/Norway 2023/Budget"), which say whose or which it is; [text] is
     * the note with its lines numbered, or the part of it at [place] ("part 2 of 5") when it is cut into several.
     */
    fun messages(title: String, text: String, place: String? = null): List<ChatMessage> = listOf(
        ChatMessage(role = ChatRole.SYSTEM, text = INSTRUCTIONS),
        ChatMessage(
            role = ChatRole.USER,
            text = "Note \"$title\"${place?.let { ", $it" }.orEmpty()}:\n${text.take(n = MAX_NOTE_CHARS)}"
        )
    )
}
