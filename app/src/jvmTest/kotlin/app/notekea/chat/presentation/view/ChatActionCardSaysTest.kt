package app.notekea.chat.presentation.view

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.presentation.model.ActionStatus
import app.notekea.chat.presentation.model.ChatAction
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test

/** What the card says of its steps in words, before Do it (the review of 2026-12-28). */
@OptIn(ExperimentalTestApi::class)
class ChatActionCardSaysTest {
    @Test
    fun `a note is named by its path, as another may have its name`() = runComposeUiTest {
        val plans = listOf(RelativePath("Klanten/Plan.md"), RelativePath("Reis/Plan.md"))

        show(
            ActionStep(ActionKind.SET_PROPERTY, plans, property = "status", value = "klaar"),
            ActionStep(ActionKind.CREATE_NOTE, title = "Overleg", template = RelativePath("Sjablonen/Plan.md"))
        )

        assertSaid("Klanten/Plan, Reis/Plan")
        assertSaid("from the template Sjablonen/Plan")
    }

    @Test
    fun `what a text left out or made up is said`() = runComposeUiTest {
        show(
            ActionStep(ActionKind.REWRITE_NOTE, gone = listOf("Touw", "Pagina 13"), dropped = listOf("13", "45")),
            ActionStep(ActionKind.REWRITE_NOTE, fewerLines = 30 to 24),
            ActionStep(ActionKind.NOTES_FROM_TEXT, dropped = listOf("380")),
            ActionStep(ActionKind.WRITE_FROM_NOTES, unbacked = listOf("4700"))
        )

        assertSaid("No longer in the note: Touw, Pagina 13, 45")
        assertSaid("It had 30 lines and will have 24.")
        assertSaid("Not in the notes: 380")
        assertSaid("Not in what it was written from: 4700")
    }

    private fun ComposeUiTest.show(vararg steps: ActionStep) = setContent {
        NotekeaTheme(false) { ChatActionCard(1, ChatAction(ActionStatus.PROPOSED, steps = steps.toList()), {}) }
    }

    private fun ComposeUiTest.assertSaid(text: String) = onNode(hasText(text, substring = true)).assertExists()
}
