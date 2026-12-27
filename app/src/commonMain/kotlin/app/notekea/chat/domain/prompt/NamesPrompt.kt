package app.notekea.chat.domain.prompt

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

/**
 * Which names a text writes, in any language: the words the model copies, the code looks for. Those the text says
 * are no part of the answer to the request go in a list of their own.
 */
internal object NamesPrompt {
    const val NAMES = "names"
    const val ASIDE = "aside"

    private const val TEXTS = "{\"type\":\"array\",\"items\":{\"type\":\"string\"}}"

    const val SCHEMA = "{\"type\":\"object\",\"properties\":{\"$NAMES\":$TEXTS,\"$ASIDE\":$TEXTS}," +
        "\"required\":[\"$NAMES\",\"$ASIDE\"]}"

    // Measured as it is with the 12B, against four other wordings (docs/HANDOFF.md).
    private const val SYSTEM =
        "You list the names a text writes, in whatever language it is written: what one person, animal, place, " +
            "company, brand or work is called. Reply with JSON, each one copied exactly as written: names, those it " +
            "gives as its answer, and aside, those it only sets apart from it. A common noun is no name, though its " +
            "language writes it with a capital, nor is a day, a month, a date or a figure."

    private val EXAMPLES = listOf(
        textOf("Bis wann?", "Die Fristen stehen im Vertrag mit Jonas Weber.") to
            """{"names":["Jonas Weber"],"aside":[]}""",
        textOf("who still has to sign?", "Fennel & Sons still has to sign; Harrow Ltd already has.") to
            """{"names":["Fennel & Sons"],"aside":["Harrow Ltd"]}""",
        textOf("¿qué recetas llevan huevo?", "Ninguna receta lleva huevo.") to """{"names":[],"aside":[]}"""
    )

    /** The question of the names of [text], written for the request [asked]. */
    fun of(asked: String, text: String): List<ChatMessage> {
        val shown = EXAMPLES.flatMap { (given, names) -> listOf(given, ChatMessage(ChatRole.ASSISTANT, names)) }
        return listOf(ChatMessage(ChatRole.SYSTEM, SYSTEM)) + shown + textOf(asked, text)
    }

    private fun textOf(asked: String, text: String) = ChatMessage(ChatRole.USER, "Request: $asked\nText: $text")
}
