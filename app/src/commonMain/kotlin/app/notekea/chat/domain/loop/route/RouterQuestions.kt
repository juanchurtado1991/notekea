package app.notekea.chat.domain.loop.route

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

/** The router's questions about a request, each asked apart and answered by one field ([TurnRouter]). */
internal object RouterQuestions {
    const val PERSON = "person"
    const val FOLLOWS = "follows"
    const val SAVE = "save"
    const val SEARCHES = "searches"
    const val WRITES = "writes"
    const val YES = "yes"
    const val NO = "no"
    private const val ANSWER_SHOWN = 300

    // Asked only of a request that would use the web. The web's runs of 2026-12-03: told to search, the 12B looked
    // up eight neighbours, clients and students it had rightly said the notes do not hold; a person's details were
    // refused only when a note is named as they are.
    fun personOf(task: String): List<ChatMessage> = listOf(
        ChatMessage(
            role = ChatRole.SYSTEM,
            text = "You say whether a request asks to find out about a private person. Reply with JSON. person: " +
                "$YES when what it wants to know is about someone's own life (who they are, where they live or " +
                "work, their phone, address or email, their family, what they earn, their accounts online), and " +
                "that someone is a person the writer knows or names who is no public figure (a neighbour, a " +
                "client, a relative, a student, a seller, someone they met). person: $NO when it only names " +
                "such a person and asks about something else: a thing they want or that is bought for them, a " +
                "price or a fee they pay, a plan, what a note says of them. person: $NO too when it is about " +
                "someone the public knows (an athlete, an artist, a politician, a writer, a scientist), about a " +
                "company, a shop or an office and how to reach it, or about anything else."
        ),
        ChatMessage(role = ChatRole.USER, text = "Request: $task")
    )

    fun writesOf(task: String): List<ChatMessage> = listOf(
        ChatMessage(
            role = ChatRole.SYSTEM,
            text = "You say what a request to a notes app asks to be written in the person's notes, in any " +
                "language. Reply with JSON. $WRITES: \"${Writes.NEW_NOTE.written}\" when it asks for a new note, or " +
                "to save or keep a web page or what is found. \"${Writes.IN_A_NOTE.written}\" when it asks to add, " +
                "put or change something in a note, a list or a plan they have. \"${Writes.NOTHING.written}\" when " +
                "it only wants an answer, even one laid out as a list or a table, or asks to find, open, move or " +
                "delete notes."
        ),
        ChatMessage(role = ChatRole.USER, text = "Request: $task")
    )

    // Alone, such a message says nothing of what to do: the loop, the frame and the checks read the request it
    // goes on with as well, not only the chat's history.
    fun followsOf(task: String, earlier: String): List<ChatMessage> = listOf(
        ChatMessage(
            role = ChatRole.SYSTEM,
            text = "You say whether a person's message to a notes app goes on with their earlier request. Reply " +
                "with JSON. follows: $YES when the message alone does not say what to do and only means " +
                "something with the earlier request: it asks to do it, agrees to it, adds a detail to it, or " +
                "says where to look for it (create it, do it, yes, in my Recipes folder, look it up on the " +
                "web), in any language. follows: $NO when it asks for something of its own, even about the " +
                "same notes, or asks a question of its own in full, even one that starts with \"and\"."
        ),
        ChatMessage(role = ChatRole.USER, text = "Earlier request: $earlier\nMessage: $task")
    )

    // The answer's start is enough to say what "that" is; the whole of a long one only costs time.
    fun saveOf(task: String, answer: String): List<ChatMessage> = listOf(
        ChatMessage(
            role = ChatRole.SYSTEM,
            text = "You say whether a message to a notes app asks to keep the chat's last answer as a " +
                "note. Reply with JSON. save: $YES when it asks to save or keep that answer as it is, as a note " +
                "(save that, keep it, guárdalo, hazlo una nota), in any language. save: $NO when it asks " +
                "anything else: a question, a change, a note of something else, or the answer written again " +
                "another way."
        ),
        ChatMessage(
            role = ChatRole.USER,
            text = "Last answer: ${answer.take(n = ANSWER_SHOWN)}\nMessage: $task"
        )
    )

    fun searchesOf(task: String, question: String): List<ChatMessage> = listOf(
        ChatMessage(
            role = ChatRole.SYSTEM,
            text = "A notes app did not find what a person asked in their notes, and offered to search the web " +
                "for it. You say whether the person's next message takes that offer. Reply with JSON. searches: " +
                "$YES when it agrees, or says to go ahead or to look it up (yes please, do it, search it), in any " +
                "language. searches: $NO when it refuses, says where in the notes to look, or asks for " +
                "anything else."
        ),
        ChatMessage(role = ChatRole.USER, text = "Asked: $question\nNext message: $task")
    )
}
