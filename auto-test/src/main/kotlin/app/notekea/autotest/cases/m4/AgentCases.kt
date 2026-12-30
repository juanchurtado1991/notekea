package app.notekea.autotest.cases.m4

import app.notekea.autotest.ChatModels
import app.notekea.autotest.cases.m1.PLAYGROUND
import app.notekea.autotest.cases.m3.MODEL_CASE_TIMEOUT
import app.notekea.autotest.cases.m3.ask
import app.notekea.autotest.cases.m3.copiedChat
import app.notekea.autotest.cases.m3.expectInChat
import app.notekea.autotest.cases.m3.openChat
import app.notekea.autotest.cases.m3.replyTo
import com.testbuddy.SuiteBuilder

private const val NOTES_ABOUT = "me podes contar de que tratan las notas?"
private const val TASK = "find my recipe made with corn flour and tag it with latin"
private const val AREPAS = "$PLAYGROUND/Recipes/Arepas.md"
private const val STEP = "Step: "

fun SuiteBuilder.agentCases() {
    agentWorks()
    overviewByTheLoop()
}

private fun SuiteBuilder.agentWorks() {
    automated(
        "4.7-01",
        "The agent lists its steps, ends on the card, and changes nothing before Do it",
        MODEL_CASE_TIMEOUT,
        precondition = ChatModels.any
    ) {
        openChat()
        val before = file(AREPAS).toFile().readText()
        ask(TASK)

        expectInChat(replyTo(copiedChat(), TASK), STEP)

        expectText("Do it")

        expectFileStays(AREPAS, before)

        click("Do it")

        expectFile(AREPAS, containing = "latin")
    }
}

private fun SuiteBuilder.overviewByTheLoop() {
    automated(
        "4.7-03",
        "What the notes are about is told from the vault's folders, not searched",
        MODEL_CASE_TIMEOUT,
        precondition = ChatModels.any
    ) {
        openChat(false)
        ask(NOTES_ABOUT)
        val reply = replyTo(copiedChat(), NOTES_ABOUT)
        expectInChat(reply, "Recipes", "Recetas", "recetas")
    }
}
