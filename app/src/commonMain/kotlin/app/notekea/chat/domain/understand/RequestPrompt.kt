package app.notekea.chat.domain.understand

import app.notekea.chat.domain.prompt.ExamplesPrompt
import app.notekea.chat.domain.tools.app.DayCode
import app.notekea.core.llm.domain.ChatMessage

/** The one question [RequestReader] asks of a message, its examples and the shape of its reply. */
internal object RequestPrompt {
    const val WEB = "web"
    const val CHANGES = "changes"
    const val SHORT = "short"
    const val PLACE = "place"
    const val WHEN = "when"
    const val DAYS = "days"
    const val LANGUAGE = "language"
    private const val MOST_WORDS = 60
    private const val MOST_CHANGES = 4
    private const val MOST_DAYS = 3

    // A word or two, each with its capital: a regular expression the reply's grammar can hold too.
    private const val NAME = "[A-Z][a-z]{2,19}( [A-Z][a-z]{2,19})?"
    private const val LONGEST_NAME = "Brazilian Portuguese"
    private val LANGUAGE_NAME = Regex(NAME)

    private const val SYSTEM =
        "You read what a person's message to their notes app asks for, in whatever language it is " +
            "written. Reply with JSON. Every field but changes, $DAYS and $LANGUAGE is the message's own words, " +
            "copied exactly as written and never translated, or \"\" when no words of it say that.\n\n" +
            "web: the words that ask to search, research or look something up on the internet. \"\" when it" +
            " only asks or wants to know something, even a price, opening hours or a fact of the world; " +
            "when what is searched or found is the person's own notes, tasks or recipes; and when the " +
            "words are part of a task or a text to write down.\n" +
            "changes: what it asks done to the notes, and only that: new_note (a note, list or page made," +
            " or something saved or kept), add_text (text put in a note or list there is), edit_text " +
            "(text of a note rewritten or replaced), add_task (something to do added, or to be reminded " +
            "of), finish_task (a task or an item of a list marked done), tag, property (a field of a note" +
            " set: status, rating, a date), link, move, rename, delete. Empty when it only wants an " +
            "answer, a summary or a search.\n" +
            "short: the words that say how short or how bare the answer or text must be.\n" +
            "$PLACE: only when changes holds something: the words that name the note, list or folder to " +
            "change, or where something is to be put. \"\" for a question, whatever note it is about.\n" +
            "when: the words that name a day, a date or a period of time.\n" +
            "$DAYS: each day, month or period of when as ${DayCode.HOW}; empty when it names none.\n" +
            "$LANGUAGE: the English name of the language to reply in: the one the message asks for, else the one " +
            "it is written in. \"\" when it is too short to tell."

    private val EXAMPLES = listOf(
        "busca en internet cuánto dura el cemento y ponlo en la nota Obra" to replyOf(
            web = "busca en internet",
            change = AskedChange.ADD_TEXT,
            place = "en la nota Obra",
            language = "Spanish"
        ),
        "how late is the pharmacy open?" to replyOf(language = "English"),
        "ajoute la tâche chercher un hôtel en ligne pour samedi" to replyOf(
            change = AskedChange.ADD_TASK,
            day = "pour samedi" to "sat",
            language = "French"
        ),
        "verschieb das Treffen mit Jonas auf übermorgen" to replyOf(
            change = AskedChange.EDIT_TEXT,
            day = "auf übermorgen" to "+2d",
            language = "German"
        ),
        "encuentra las notas de clientes y muévelas a Archivo" to replyOf(
            change = AskedChange.MOVE,
            place = "a Archivo",
            language = "Spanish"
        ),
        "the Berlin trip in ten words" to replyOf(short = "in ten words", language = "English"),
        "o que anotei sobre o jardim? responda em inglês" to replyOf(language = "English"),
        "ok" to replyOf()
    )

    private val NAMES = AskedChange.entries.joinToString(",") { "\"${it.written}\"" }

    private const val TEXT = "{\"type\":\"string\",\"maxLength\":$MOST_WORDS}"

    val SCHEMA = "{\"type\":\"object\",\"properties\":{\"$WEB\":$TEXT,\"$CHANGES\":{\"type\":\"array\"," +
        "\"items\":{\"enum\":[$NAMES]},\"maxItems\":$MOST_CHANGES},\"$SHORT\":$TEXT,\"$PLACE\":$TEXT," +
        "\"$WHEN\":$TEXT,\"$DAYS\":{\"type\":\"array\",\"items\":${DayCode.SCHEMA}," +
        "\"maxItems\":$MOST_DAYS},\"$LANGUAGE\":{\"type\":\"string\",\"pattern\":\"^($NAME)?$\"}}," +
        "\"required\":[\"$WEB\",\"$CHANGES\",\"$SHORT\",\"$PLACE\",\"$WHEN\",\"$DAYS\",\"$LANGUAGE\"]}"

    // An example's reply: its [change], and its [day] by the message's words and its code.
    private fun replyOf(
        web: String = "",
        change: AskedChange? = null,
        short: String = "",
        place: String = "",
        day: Pair<String, String>? = null,
        language: String = ""
    ): String {
        val changes = change?.let { "\"${it.written}\"" }.orEmpty()
        val days = day?.let { "\"${it.second}\"" }.orEmpty()

        return "{\"$WEB\":\"$web\",\"$CHANGES\":[$changes],\"$SHORT\":\"$short\",\"$PLACE\":\"$place\"," +
            "\"$WHEN\":\"${day?.first.orEmpty()}\",\"$DAYS\":[$days],\"$LANGUAGE\":\"$language\"}"
    }

    /** Whether [name] looks like a language's English name: "Spanish", "Brazilian Portuguese". */
    fun isLanguage(name: String): Boolean = LANGUAGE_NAME.matches(name)

    fun of(said: String): List<ChatMessage> = ExamplesPrompt.of(SYSTEM, EXAMPLES, said)

    /** The longest reply to [said], a field a line: one with less room is cut before its "}", and not read. */
    fun longestOf(said: String): String {
        val words = said.take(MOST_WORDS)
        val change = AskedChange.entries.maxBy { it.written.length }.written

        val changes = List(size = MOST_CHANGES) { "    \"$change\"" }.joinToString(",\n")

        val days = List(size = MOST_DAYS) { "    \"${DayCode.LONGEST}\"" }.joinToString(",\n")

        return "{\n  \"$WEB\": \"$words\",\n  \"$CHANGES\": [\n$changes\n  ],\n  \"$SHORT\": \"$words\",\n" +
            "  \"$PLACE\": \"$words\",\n  \"$WHEN\": \"$words\",\n" +
            "  \"$DAYS\": [\n$days\n  ],\n  \"$LANGUAGE\": \"$LONGEST_NAME\"\n}\n"
    }
}
