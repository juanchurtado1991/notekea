package app.notekea.chat.domain.prompt

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

/**
 * What the model is given to turn a pasted text into notes (`notes_from_text`, 3.9): one part of the text at a time,
 * a note per topic, each rewritten in its own words and nothing invented; the reply is JSON shaped by [SCHEMA].
 */
object TextNotesPrompt {
    const val MAX_NOTES_PER_PART = 6

    val SCHEMA = schemaOf(most = MAX_NOTES_PER_PART)

    /** One note's reply: the whole part kept in it, for a task that asks for one note. */
    val ONE_SCHEMA = schemaOf(most = 1)

    private fun schemaOf(most: Int): String =
        "{\"type\":\"object\",\"properties\":{\"notes\":{\"type\":\"array\",\"minItems\":1," +
            "\"maxItems\":$most,\"items\":{\"type\":\"object\",\"properties\":{\"title\":" +
            "{\"type\":\"string\"},\"text\":{\"type\":\"string\"}},\"required\":[\"title\",\"text\"]}}}," +
            "\"required\":[\"notes\"]}"

    private const val INSTRUCTIONS =
        "You split a text into notes for a notes app, one note per topic, in the language of the text. Each note " +
            "has a short title (a few words, no slashes or colons) and a Markdown text that keeps every fact, name, " +
            "number and date of its part, organized with short headings and lists, in your own words; never invent. " +
            "Make at most $MAX_NOTES_PER_PART notes; a short text is one or two notes. Link related notes with " +
            "[[Title]]. ${WritePrompt.FORMATTING} Titles already used: %s."

    fun messages(
        request: String,
        part: String,
        usedTitles: List<String>,
        isOne: Boolean = false
    ): List<ChatMessage> {
        val instructions = if (isOne) ONE_NOTE else instructionsOf(usedTitles = usedTitles)

        return listOf(
            ChatMessage(role = ChatRole.SYSTEM, text = instructions),
            ChatMessage(
                role = ChatRole.USER,
                text = "Request: ${request.lines().first().take(n = REQUEST_LINE)}\n\nText:\n$part"
            )
        )
    }

    private fun instructionsOf(usedTitles: List<String>): String =
        INSTRUCTIONS.replace("%s", usedTitles.ifEmpty { listOf("none") }.joinToString())

    private const val REQUEST_LINE = 200

    private const val ONE_NOTE =
        "You turn a text into one note for a notes app, in the language of the text: a Markdown text that keeps " +
            "every fact, name, number and date, organized with short headings and lists, in your own words; never " +
            "invent. Reply with one note: its title and its text. ${WritePrompt.FORMATTING}"
}
