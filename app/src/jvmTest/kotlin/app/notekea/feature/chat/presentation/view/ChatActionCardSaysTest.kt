package app.notekea.feature.chat.presentation.view

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.presentation.model.ActionStatus
import app.notekea.feature.chat.presentation.model.ChatAction
import kotlin.test.Test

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
            ActionStep(ActionKind.WRITE_FROM_NOTES, unbacked = listOf("4700"), isCut = true)
        )

        assertSaid("No longer in the note: Touw, Pagina 13, 45")
        assertSaid("It had 30 lines and will have 24.")
        assertSaid("Not in the notes: 380")
        assertSaid("Not in what it was written from: 4700")
        assertSaid("This note was too long to write whole: its end is missing.")
    }

    @Test
    fun `a property's card says what each note has now, those alike together`() = runComposeUiTest {
        val (plan, trip, new) = listOf("Klanten/Plan.md", "Reis/Plan.md", "Neu.md").map { RelativePath(it) }

        show(
            ActionStep(
                ActionKind.SET_PROPERTY,
                listOf(plan, trip, new),
                property = "authors",
                value = "Marta",
                overwritten = mapOf(plan to "Ana, Luis", trip to "Ana, Luis")
            )
        )

        assertSaid("authors: Ana, Luis → Marta\nKlanten/Plan, Reis/Plan")
        assertSaid("authors: Marta\nNeu")
    }

    @Test
    fun `a value a step before writes is the one said, unless that step is left out`() = runComposeUiTest {
        val note = RelativePath("Neu.md")

        val steps = listOf("Eva", "Marta").map {
            ActionStep(
                ActionKind.SET_PROPERTY,
                listOf(note),
                property = "authors",
                value = it,
                overwritten = mapOf(note to "Ana")
            )
        }

        var action by mutableStateOf(ChatAction(ActionStatus.PROPOSED, steps = steps))
        setContent { NotekeaTheme(false) { ChatActionCard(1, action, {}) } }
        assertSaid("authors: Eva → Marta")

        action = action.copy(left = setOf(0))
        assertSaid("authors: Ana → Marta")
    }

    private fun ComposeUiTest.show(vararg steps: ActionStep) = setContent {
        NotekeaTheme(false) { ChatActionCard(1, ChatAction(ActionStatus.PROPOSED, steps = steps.toList()), {}) }
    }

    private fun ComposeUiTest.assertSaid(text: String) = onNode(hasText(text, substring = true)).assertExists()
}
