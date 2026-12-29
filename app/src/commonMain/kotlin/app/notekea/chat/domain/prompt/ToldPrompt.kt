package app.notekea.chat.domain.prompt

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

/** Whether an answer tells the person what they asked, or only that it is not known: read in any language. */
internal object ToldPrompt {
    const val TOLD = "told"

    const val SCHEMA = "{\"type\":\"object\",\"properties\":{\"$TOLD\":{\"enum\":[\"yes\",\"no\"]}}," +
        "\"required\":[\"$TOLD\"]}"

    private const val SYSTEM =
        "You are given what a person asked of their notes app and the answer it gave. Say whether the answer tells " +
            "them. Reply with JSON.\n\ntold: \"yes\" when the answer settles what was asked, also by saying that " +
            "there is none, that nobody has it, that it is not so, or what there is in its place; \"no\" when it " +
            "says that the thing asked is not known, not written or not found in the notes, whatever else it tells."

    // An answer to a change that was not made may say it was, and settles nothing.
    private const val UNCHANGED = "\n\nThe person asked for a change, and nothing was changed in their notes: an " +
        "answer that says it was made, or is about to be, is \"no\"."

    private val EXAMPLES = listOf(
        Triple(
            "¿Alguno de mis vecinos tiene perro?",
            "Ninguno tiene perro; Clara tiene dos gatos.",
            "yes"
        ),
        Triple(
            "what time does the pool open?",
            "Your notes mention the pool on Hill Street but not when it opens.",
            "no"
        ),
        Triple("have I any flight in May?", "No flights in May; the next one is on June 3.", "yes"),
        Triple("quel âge a Hugo ?", "Je n'ai rien trouvé sur l'âge de Hugo.", "no")
    )

    /** The question of the [answer] to [task]; [isUnchanged] when the turn changed nothing of what it was asked to. */
    fun of(task: String, answer: String, isUnchanged: Boolean = false): List<ChatMessage> {
        val shown = EXAMPLES.flatMap { (asked, given, told) ->
            listOf(
                askedOf(asked, given),
                ChatMessage(ChatRole.ASSISTANT, """{"$TOLD":"$told"}""")
            )
        }

        return listOf(
            ChatMessage(ChatRole.SYSTEM, if (isUnchanged) SYSTEM + UNCHANGED else SYSTEM)
        ) + shown + askedOf(task, answer)
    }

    private fun askedOf(task: String, answer: String) = ChatMessage(ChatRole.USER, "Asked: $task\nAnswer: $answer")
}
