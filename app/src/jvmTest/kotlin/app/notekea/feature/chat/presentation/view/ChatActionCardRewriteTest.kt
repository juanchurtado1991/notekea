package app.notekea.feature.chat.presentation.view

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.writing.NoteDraft
import app.notekea.feature.chat.presentation.model.ActionStatus
import app.notekea.feature.chat.presentation.model.ChatAction
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ChatActionCardRewriteTest {
    @Test
    fun `a note written again is shown to its last line, and Do it stays in sight`() = runComposeUiTest {
        setContent {
            NotekeaTheme(false) { ChatActionCard(1, proposed(ActionKind.REWRITE_NOTE), {}) }
        }

        val box = onNode(hasScrollAction())
        val shown = onNode(textHolding(LINES.last()))

        assertEquals(
            Triple(true, false, true),
            Triple(
                box.getUnclippedBoundsInRoot().height <= 320.dp,
                shown.layout().hasVisualOverflow,
                shown.layout().lineCount >= LINES.size
            )
        )

        onNodeWithText("Do it").assertIsDisplayed()
    }

    @Test
    fun `a new note's card shows its first lines alone`() = runComposeUiTest {
        setContent {
            NotekeaTheme(false) { ChatActionCard(1, proposed(ActionKind.WRITE_FROM_NOTES), {}) }
        }

        onNode(textHolding(LINES[2])).assertIsDisplayed()
        onNode(textHolding(LINES.last())).assertDoesNotExist()
    }

    private fun textHolding(line: String): SemanticsMatcher = hasText(line, substring = true)

    private fun androidx.compose.ui.test.SemanticsNodeInteraction.layout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        return results.single()
    }

    private fun proposed(kind: ActionKind) = ChatAction(
        ActionStatus.PROPOSED,
        steps = listOf(
            ActionStep(
                kind,
                listOf(NOTE),
                title = "Report",
                content = listOf(NoteDraft(NOTE, LINES.joinToString("\n")))
            )
        )
    )

    private companion object {
        val NOTE = RelativePath("Work/Report.md")
        val LINES = List(size = 120) { "Line number $it of the report." }
    }
}
