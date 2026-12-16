package app.notekea.chat.domain.loop.route

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

/** The one question [RequestReader] asks of a message, its examples and the shape of its reply. */
internal object RequestPrompt {
    const val WEB = "web"
    const val CHANGES = "changes"
    const val SHORT = "short"
    const val PLACE = "place"
    const val WHEN = "when"
    private const val MOST_WORDS = 60
    private const val MOST_CHANGES = 4

    private const val SYSTEM =
        "You read what a person's message to their notes app asks for, in whatever language it is " +
            "written. Reply with JSON. Every field but changes is the message's own words, copied exactly" +
            " as written and never translated, or \"\" when no words of it say that.\n\n" +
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
            "when: the words that name a day, a date or a period of time."

    private val EXAMPLES = listOf(
        "busca en internet cuánto dura el cemento y ponlo en la nota Obra" to
            """{"web":"busca en internet","changes":["add_text"],"short":"","place":"en la nota Obra","when":""}""",
        "how late is the pharmacy open?" to
            """{"web":"","changes":[],"short":"","place":"","when":""}""",
        "ajoute la tâche chercher un hôtel en ligne pour samedi" to
            """{"web":"","changes":["add_task"],"short":"","place":"","when":"pour samedi"}""",
        "encuentra las notas de clientes y muévelas a Archivo" to
            """{"web":"","changes":["move"],"short":"","place":"a Archivo","when":""}""",
        "the Berlin trip in ten words" to
            """{"web":"","changes":[],"short":"in ten words","place":"","when":""}"""
    )

    private val NAMES = AskedChange.entries.joinToString(separator = ",") { "\"${it.written}\"" }

    private const val TEXT = "{\"type\":\"string\",\"maxLength\":$MOST_WORDS}"

    val SCHEMA =
        "{\"type\":\"object\",\"properties\":{\"$WEB\":$TEXT,\"$CHANGES\":{\"type\":\"array\"," +
            "\"items\":{\"enum\":[$NAMES]},\"maxItems\":$MOST_CHANGES},\"$SHORT\":$TEXT,\"$PLACE\":$TEXT," +
            "\"$WHEN\":$TEXT},\"required\":[\"$WEB\",\"$CHANGES\",\"$SHORT\",\"$PLACE\",\"$WHEN\"]}"

    fun of(said: String): List<ChatMessage> {
        val shown = EXAMPLES.flatMap { (request, reply) ->
            listOf(askedOf(said = request), ChatMessage(role = ChatRole.ASSISTANT, text = reply))
        }

        return listOf(
            ChatMessage(role = ChatRole.SYSTEM, text = SYSTEM)
        ) + shown + askedOf(said = said)
    }

    /** The longest reply to [said], a field a line: one with less room is cut before its "}", and not read. */
    fun longestOf(said: String): String {
        val words = said.take(n = MOST_WORDS)
        val change = AskedChange.entries.maxBy { it.written.length }.written

        val changes =
            List(size = MOST_CHANGES) { "    \"$change\"" }.joinToString(separator = ",\n")

        return "{\n  \"$WEB\": \"$words\",\n  \"$CHANGES\": [\n$changes\n  ],\n  \"$SHORT\": \"$words\",\n" +
            "  \"$PLACE\": \"$words\",\n  \"$WHEN\": \"$words\"\n}\n"
    }

    private fun askedOf(said: String) = ChatMessage(role = ChatRole.USER, text = "Request: $said")
}
