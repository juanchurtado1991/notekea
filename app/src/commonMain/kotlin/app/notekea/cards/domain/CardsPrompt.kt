package app.notekea.cards.domain

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

/**
 * What the model is given to write the flashcards of one line of a note (4.6), its one task in that call: the note's
 * name, the headings the line is under, the note's language and the line. Which lines get a card is chosen in a call
 * apart ([WorthPrompt]): one thing a call, as a small model does one well and several badly. JSON ([SCHEMA]).
 */
object CardsPrompt {
    // A line with two facts gets a card for each: a start and an end, an amount and its deadline.
    const val LINE_CARDS = 3

    // A card's subject is written before the question that must name it.
    val SCHEMA =
        "{\"type\":\"object\",\"properties\":{\"cards\":{\"type\":\"array\",\"minItems\":1," +
            "\"maxItems\":$LINE_CARDS,\"items\":{\"type\":\"object\",\"properties\":{" +
            "\"subject\":{\"type\":\"string\"},\"question\":{\"type\":\"string\"}," +
            "\"answer\":{\"type\":\"string\"}},\"required\":[\"subject\",\"question\",\"answer\"]}}}," +
            "\"required\":[\"cards\"]}"

    // A card is studied alone, without the note's title or folder: its question names its subject and asks one fact,
    // and its answer says only what its line says. The developer's review of 2026-12-02: of forty cards, twelve
    // asked two things at once.
    private const val INSTRUCTIONS =
        "You write a study flashcard from one line of a note. The card is studied alone, later, without the " +
            "note. Write in \"subject\" who or what the line is about, in a few words, from the note's name or " +
            "the headings it is under when the line leaves it out, and whose or which it is when a name alone " +
            "would not tell (\"the Norway 2023 trip\", \"Leo, the neighbours' son\"). Then write a question " +
            "that names the subject and asks one fact of the line (\"What is the monthly rent of the flat on " +
            "Calle Sol?\", never \"What is the rent?\", never two questions joined by \"and\", never one that " +
            "gives its answer), and its short answer, both in the language given. The answer takes its words " +
            "from the line only, whole when the line gives a list, with the line's limits (\"up to\", \"each " +
            "year\"). A line with two facts (a date and a place, an amount and its deadline, a start and an " +
            "end) gets a card for each, $LINE_CARDS at most."

    /** [title] is the note's folders and title; [line] one of its lines, with the headings it is under. */
    fun messages(title: String, line: StudiedLine, language: String): List<ChatMessage> {
        val under = line.headings.joinToString(separator = " › ")
        val place = if (under.isEmpty()) "" else ", under \"$under\""

        return listOf(
            ChatMessage(role = ChatRole.SYSTEM, text = INSTRUCTIONS),
            ChatMessage(
                role = ChatRole.USER,
                text = "Note \"$title\"$place\nLanguage: $language\nLine: ${line.shown}"
            )
        )
    }
}
