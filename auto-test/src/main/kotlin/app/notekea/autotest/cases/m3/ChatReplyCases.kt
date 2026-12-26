package app.notekea.autotest.cases.m3

import app.notekea.autotest.ChatModels
import app.notekea.autotest.openNote
import com.testbuddy.CaseFailure
import com.testbuddy.SuiteBuilder

private const val DENTIST = "When is my dentist appointment?"
private const val WATER_ES = "¿Cuánta agua lleva la masa de las arepas?"
private const val HELLO = "hola"
private const val HOW_TO = "How do I make arepas?"
private const val FOLLOW_UP = "and how long does it rest?"
private const val OPINION = "¿qué opinas de este viaje?"
private const val TRIPS = "what trips do I have?"

/** The cases on what the chat replies, with a chat model on the machine. */
internal fun SuiteBuilder.chatReplyCases() {
    notFound()
    talkAndFollowUps()
    copyChat()
}

private fun SuiteBuilder.notFound() {
    automated(
        "3.3-19",
        "A question the notes do not answer is declined, in the question's language",
        MODEL_CASE_TIMEOUT,
        precondition = ChatModels.any
    ) {
        openChat()
        ask(DENTIST)
        expectText(NOT_FOUND)
        ask(WATER_ES)
        val chat = copiedChat()
        val dentist = replyTo(chat, DENTIST)
        expectInChat(dentist, "Outcome: not_found")
        expectNoSources(dentist)
        val water = replyTo(chat, WATER_ES)
        expectInChat(water, "Outcome: answered")
        expectLanguage(water, SPANISH, true)

        // The unit its note measures in, "cups", in the question's language: the amount is read in 3.3-05.
        expectInChat(water, " taza")
        expectInChat(water, "] Recipes/Arepas")
    }
}

private fun SuiteBuilder.talkAndFollowUps() {
    automated(
        "3.3-20",
        "The chat talks, follows the conversation and looks further",
        MODEL_CASE_TIMEOUT,
        precondition = ChatModels.any
    ) {
        openChat()
        ask(HELLO)
        ask(HOW_TO)
        ask(FOLLOW_UP)

        openNote("Lisbon trip", "Alfama walk")

        ask(OPINION)
        ask(TRIPS)
        val chat = copiedChat()

        val hello = replyTo(chat, HELLO)

        expectInChat(hello, "Outcome: answered")
        expectLanguage(hello, SPANISH)
        expectNoSources(hello)

        // How long it rests is read by a person, in 3.3-07.
        expectInChat(replyTo(chat, FOLLOW_UP), "Outcome: answered")

        val opinion = replyTo(chat, OPINION)

        expectInChat(opinion, "] Travel/Lisbon trip")

        expectLanguage(opinion, SPANISH)

        expectInChat(
            replyTo(chat, TRIPS),
            "Lisbon",
            "Lisboa"
        )
    }
}

private fun SuiteBuilder.copyChat() {
    automated(
        "3.3-08",
        "Copy chat puts the whole conversation on the clipboard",
        MODEL_CASE_TIMEOUT,
        precondition = ChatModels.any
    ) {
        openChat()
        ask(WATER)
        ask(REST)
        val chat = copiedChat()
        expectInChat(chat, "# Notekea chat")

        listOf(WATER, REST).forEach { question ->
            val reply = replyTo(chat, question)
            expectInChat(reply, "Outcome: answered")
            expectInChat(reply, "Sources:")
            expectInChat(reply, "] Recipes/Arepas")
        }
    }
}

/** Fails if [reply] (a [replyTo]) cites any note. */
private fun expectNoSources(reply: String) {
    if (reply.contains("Sources:")) {
        throw CaseFailure("expected no sources, the reply cited some:\n$reply")
    }
}
