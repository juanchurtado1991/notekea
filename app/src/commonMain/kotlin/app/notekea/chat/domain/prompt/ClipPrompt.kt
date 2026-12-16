package app.notekea.chat.domain.prompt

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

/** The question of which pages a request to clip one asks for, and the shape of its reply. */
internal object ClipPrompt {
    const val PAGES = "pages"
    const val EVERY = "every"
    const val LEVELS = "levels"
    const val SITE = "site"
    const val ONE = "one"
    const val LINKED = "linked"

    const val SCHEMA =
        "{\"type\":\"object\",\"properties\":{\"$PAGES\":{\"enum\":[\"unsaid\",\"$ONE\",\"$LINKED\"]}," +
            "\"$EVERY\":{\"type\":\"boolean\"},\"$LEVELS\":{\"type\":\"integer\"}," +
            "\"$SITE\":{\"type\":\"boolean\"}}," +
            "\"required\":[\"$PAGES\",\"$EVERY\",\"$LEVELS\",\"$SITE\"]}"

    private const val SYSTEM =
        "A person asks their notes app to clip a web page, in whatever language. Reply with JSON that says which " +
            "pages they ask for, only as their words say it.\n\n$PAGES: \"$ONE\" when the words say only this " +
            "page, \"$LINKED\" when they ask for the pages it links, its subpages or its section too, \"unsaid\" " +
            "when they do not say which, whatever else they ask.\n$EVERY: true when a word says that all or every " +
            "one of those pages is wanted.\n$LEVELS: how many levels of links they say, 0 when they say none.\n" +
            "$SITE: true when they ask for the whole documentation, manual or site."

    private val EXAMPLES = listOf(
        "guarda https://a.org/x" to
            """{"pages":"unsaid","every":false,"levels":0,"site":false}""",
        "clip https://a.org/x and all the pages under it" to
            """{"pages":"linked","every":true,"levels":0,"site":false}""",
        "rien que cette page https://a.org/x" to
            """{"pages":"one","every":false,"levels":0,"site":false}""",
        "clipea https://a.org/x con sus enlaces, dos niveles" to
            """{"pages":"linked","every":false,"levels":2,"site":false}""",
        "just save https://a.org/x please" to
            """{"pages":"unsaid","every":false,"levels":0,"site":false}""",
        "save the entire manual at https://a.org/x" to
            """{"pages":"linked","every":true,"levels":0,"site":true}"""
    )

    fun of(said: String): List<ChatMessage> {
        val shown = EXAMPLES.flatMap { (request, reply) ->
            listOf(askedOf(said = request), ChatMessage(role = ChatRole.ASSISTANT, text = reply))
        }

        return listOf(
            ChatMessage(role = ChatRole.SYSTEM, text = SYSTEM)
        ) + shown + askedOf(said = said)
    }

    private fun askedOf(said: String) = ChatMessage(role = ChatRole.USER, text = "Request: $said")
}
