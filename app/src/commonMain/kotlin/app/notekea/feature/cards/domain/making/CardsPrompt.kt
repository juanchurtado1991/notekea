package app.notekea.feature.cards.domain.making

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.feature.cards.domain.studied.StudiedLine

object CardsPrompt {
    const val LINE_CARDS = 3

    val SCHEMA = "{\"type\":\"object\",\"properties\":{\"cards\":{\"type\":\"array\",\"minItems\":1," +
        "\"maxItems\":$LINE_CARDS,\"items\":{\"type\":\"object\",\"properties\":{" +
        "\"subject\":{\"type\":\"string\"},\"question\":{\"type\":\"string\"}," +
        "\"answer\":{\"type\":\"string\"}},\"required\":[\"subject\",\"question\",\"answer\"]}}}," +
        "\"required\":[\"cards\"]}"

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

    fun messages(title: String, line: StudiedLine, language: String): List<ChatMessage> {
        val under = line.headings.joinToString(" › ")
        val place = if (under.isEmpty()) "" else ", under \"$under\""

        return listOf(
            ChatMessage(ChatRole.SYSTEM, INSTRUCTIONS),
            ChatMessage(ChatRole.USER, "Note \"$title\"$place\nLanguage: $language\nLine: ${line.shown}")
        )
    }
}
