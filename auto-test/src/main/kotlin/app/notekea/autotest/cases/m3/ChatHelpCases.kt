package app.notekea.autotest.cases.m3

import app.notekea.autotest.ChatModels
import com.testbuddy.CaseFailure
import com.testbuddy.SuiteBuilder

private const val HOW_TO_NOTE = "¿cómo creo una nota nueva?"
private const val WHAT_CAN = "what can you do?"
private const val WHAT_IS_IN = "explícame qué hay en las notas"
private const val IN_ENGLISH = "what is in my notes?"
private const val IN_SPANISH = "en español"

/**
 * The chat on how to use Notekea and on the vault as a whole (the developer's smoke of 2026-11-11), with a chat
 * model on the machine: explained from the app's guide with the system's shortcuts, never done.
 */
internal fun SuiteBuilder.chatHelpCases() {
    howTo()
    overview()
    sayAgain()
}

private fun SuiteBuilder.howTo() {
    automated(
        "3.3-09",
        "How to do something is explained with the system's shortcut and offered, never done",
        MODEL_CASE_TIMEOUT,
        precondition = ChatModels.any
    ) {
        openChat(false)
        ask(HOW_TO_NOTE)
        ask(WHAT_CAN)
        val chat = copiedChat()
        val howTo = replyTo(chat, HOW_TO_NOTE)
        expectInChat(howTo, "Ctrl+N", "⌘N")
        expectInChat(howTo, "Outcome: answered")
        expectNoAction(howTo)
        val whatCan = replyTo(chat, WHAT_CAN)
        expectInChat(whatCan, "card", "Undo", "cite", "notes")
        expectNoAction(whatCan)
        click("Hazlo por mí")
        expectText("create a note called", true)
    }
}

private fun SuiteBuilder.overview() {
    automated(
        "3.3-10",
        "What is in the notes is told from the vault's folders, in the question's language",
        MODEL_CASE_TIMEOUT,
        precondition = ChatModels.any
    ) {
        openChat(false)
        ask(WHAT_IS_IN)
        val reply = replyTo(copiedChat(), WHAT_IS_IN)
        expectInChat(reply, "Outcome: answered")
        expectInChat(reply, "Recipes", "Recetas", "recetas")
        expectInChat(reply, "Travel", "Viaje", "viaje")
        expectInChat(reply, " las ", " tus ", " notas")
        expectNoAction(reply)
    }
}

private fun SuiteBuilder.sayAgain() {
    automated(
        "3.3-11",
        "\"en español\" says the last reply again in Spanish, without searching or acting",
        MODEL_CASE_TIMEOUT,
        precondition = ChatModels.any
    ) {
        openChat(false)
        ask(IN_ENGLISH)
        ask(IN_SPANISH)
        val reply = replyTo(copiedChat(), IN_SPANISH)
        expectInChat(reply, "Outcome: answered")
        expectInChat(reply, " las ", " tus ", " notas")
        expectInChat(reply, "Recipes", "Recetas", "recetas", "Travel", "viaje")
        expectNoAction(reply)
    }
}

/** Fails when [reply] (a [replyTo]) shows the chat planned or did an action: how to is explained, never done. */
private fun expectNoAction(reply: String) {
    if ("Action:" in reply) throw CaseFailure("expected an explanation and no action, it acted:\n$reply")
}
