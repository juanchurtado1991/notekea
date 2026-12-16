package app.notekea.chat.domain.tool.change

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

/** The two questions [ModelChangeWords] asks of a request, with their examples and the shape of their replies. */
internal object ChangeWordsPrompt {
    const val TAG = "tag"
    const val TEMPLATE = "template"
    const val HOLDS = "holds"

    private const val COPIED =
        "You read what a person's message to their notes app asks for, in whatever language it is written. Reply " +
            "with JSON. Every field is the message's own words, copied exactly as written and never translated, or " +
            "\"\" when no words of it say that.\n\n"

    private const val OF_TAG = COPIED +
        "tag: the tag to put on notes, alone, without the words around it. \"\" when the message leaves the tag to " +
        "you, or when the words only say which notes are meant."

    private const val OF_NOTE = COPIED +
        "template: the words that name a template or model note the new note is to be made from.\n" +
        "holds: the words that say what the new note must have inside, beyond its name: a text, a list, a summary, " +
        "facts to gather. \"\" when the message only gives the note's name, place, day or template, or only says " +
        "who or what it is for or about."

    const val TAG_SCHEMA =
        "{\"type\":\"object\",\"properties\":{\"$TAG\":{\"type\":\"string\",\"maxLength\":60}}," +
            "\"required\":[\"$TAG\"]}"

    const val NOTE_SCHEMA =
        "{\"type\":\"object\",\"properties\":{\"$TEMPLATE\":{\"type\":\"string\",\"maxLength\":60}," +
            "\"$HOLDS\":{\"type\":\"string\",\"maxLength\":120}},\"required\":[\"$TEMPLATE\",\"$HOLDS\"]}"

    private val TAGGED = listOf(
        "étiquette avec voyage les notes sur Rome" to """{"tag":"voyage"}""",
        "tag the recipes with eggs as breakfast" to """{"tag":"breakfast"}""",
        "ponle una etiqueta que le quede a mi nota de Dune" to """{"tag":""}""",
        "tag the notes I wrote with Pablo" to """{"tag":""}""",
        "etiqueta la nota de las arepas con lo que mejor le vaya" to """{"tag":""}"""
    )

    private val NOTED = listOf(
        "crée une note Courses dans Maison" to """{"template":"","holds":""}""",
        "crea una nota Autores con cada libro y su autor" to
            """{"template":"","holds":"con cada libro y su autor"}""",
        "crie uma nota de cliente para Durand com o modelo Cliente" to
            """{"template":"o modelo Cliente","holds":""}""",
        "new empty note called Weekly list" to """{"template":"","holds":""}""",
        "Notiz für das Gartenprojekt in Projekte" to """{"template":"","holds":""}"""
    )

    fun tag(said: String): List<ChatMessage> = of(system = OF_TAG, examples = TAGGED, said = said)

    fun newNote(said: String): List<ChatMessage> = of(
        system = OF_NOTE,
        examples = NOTED,
        said = said
    )

    private fun of(
        system: String,
        examples: List<Pair<String, String>>,
        said: String
    ): List<ChatMessage> {
        val shown = examples.flatMap { (request, reply) ->
            listOf(askedOf(said = request), ChatMessage(role = ChatRole.ASSISTANT, text = reply))
        }

        return listOf(
            ChatMessage(role = ChatRole.SYSTEM, text = system)
        ) + shown + askedOf(said = said)
    }

    private fun askedOf(said: String) = ChatMessage(role = ChatRole.USER, text = "Request: $said")
}
