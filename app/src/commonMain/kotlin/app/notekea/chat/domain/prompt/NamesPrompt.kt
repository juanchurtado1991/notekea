package app.notekea.chat.domain.prompt

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

/** Which names a text writes, in any language: the words the model copies, the code looks for. */
internal object NamesPrompt {
    const val NAMES = "names"

    const val SCHEMA =
        "{\"type\":\"object\",\"properties\":{\"$NAMES\":{\"type\":\"array\",\"maxItems\":12,\"items\":" +
            "{\"type\":\"string\",\"maxLength\":60}}},\"required\":[\"$NAMES\"]}"

    private const val SYSTEM =
        "You list the names a text writes, in whatever language it is written: what one person, animal, place, " +
            "company, brand or work is called. Reply with JSON, names: each one copied exactly as written, or an " +
            "empty list. A common noun is no name, though its language writes it with a capital, nor is a day, a " +
            "month, a date or a figure."

    private val EXAMPLES = listOf(
        "Die Fristen stehen im Vertrag mit Jonas Weber." to """{"names":["Jonas Weber"]}""",
        "The boiler was mended in March by Fennel & Sons." to """{"names":["Fennel & Sons"]}""",
        "Ninguna receta lleva huevo." to """{"names":[]}"""
    )

    fun of(text: String): List<ChatMessage> {
        val shown = EXAMPLES.flatMap { (given, names) ->
            listOf(textOf(given), ChatMessage(ChatRole.ASSISTANT, names))
        }

        return listOf(ChatMessage(ChatRole.SYSTEM, SYSTEM)) + shown + textOf(text)
    }

    private fun textOf(text: String) = ChatMessage(ChatRole.USER, "Text: $text")
}
