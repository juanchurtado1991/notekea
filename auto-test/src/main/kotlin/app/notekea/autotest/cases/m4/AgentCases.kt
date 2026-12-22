package app.notekea.autotest.cases.m4

import androidx.compose.ui.test.hasText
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
private const val STEP_MILLIS = 60_000L
private val STEPS = listOf("Read Recipes/Arepas", "Searched the notes", "Listed notes")

/**
 * The cases of 4.7, the agent (`MVP_SMOKE_TEST.md`), with Medium: a task that needs a look-up lists its steps, ends on
 * the card, and changes the note only once Do it is clicked.
 */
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
        ask(TASK)

        // Its steps vary (a search, notes listed, the recipe read): one of them is listed before the card.
        ui.waitUntil(timeoutMillis = STEP_MILLIS) {
            STEPS.any { step ->
                ui
                    .onAllNodes(
                        hasText(step, true)
                    ).fetchSemanticsNodes()
                    .isNotEmpty()
            }
        }

        expectText("Do it")

        expectFileStays(
            AREPAS,
            file(AREPAS).toFile().readText()
        )

        click("Do it")

        expectFile(AREPAS, containing = "latin")
    }
}

// The developer's chat of 2026-11-11: with the agent "what are my notes about?" was searched for the word "notes".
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
