package app.notekea.feature.chat.presentation.view

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
    fun `a new note is shown to its last line too`() = runComposeUiTest {
        setContent {
            NotekeaTheme(false) { ChatActionCard(1, proposed(ActionKind.WRITE_FROM_NOTES), {}) }
        }

        onNode(textHolding(LINES.last())).assertExists()
        onNodeWithText("Do it").assertIsDisplayed()
    }

    @Test
    fun `each of several notes shows its first lines, and opens whole`() = runComposeUiTest {
        val step = ActionStep(ActionKind.NOTES_FROM_TEXT, content = listOf(draftOf(NOTE), draftOf(OTHER)))
        val action = ChatAction(ActionStatus.PROPOSED, steps = listOf(step))
        setContent { NotekeaTheme(false) { ChatActionCard(1, action, {}) } }

        onAllNodes(textHolding(LINES[2])).assertCountEquals(2)
        onAllNodes(textHolding(LINES.last())).assertCountEquals(0)

        onAllNodesWithText("Read it all")[0].performClick()
        onAllNodes(textHolding(LINES.last())).assertCountEquals(1)

        onNodeWithText("Show less").performClick()
        onAllNodes(textHolding(LINES.last())).assertCountEquals(0)
    }

    @Test
    fun `Read it all is there only when more is written than is shown`() = runComposeUiTest {
        val short = NoteDraft(NOTE, LINES.take(n = 4).joinToString("\n"))
        val wrapped = NoteDraft(OTHER, LINES.joinToString(" "))
        val step = ActionStep(ActionKind.NOTES_FROM_TEXT, content = listOf(short, wrapped))
        val action = ChatAction(ActionStatus.PROPOSED, steps = listOf(step))
        setContent { NotekeaTheme(false) { ChatActionCard(1, action, {}) } }

        onAllNodesWithText("Read it all").assertCountEquals(1)

        onNodeWithText("Read it all").performClick()
        onAllNodesWithText("Show less").assertCountEquals(1)
        onAllNodesWithText("Read it all").assertCountEquals(0)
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
                content = listOf(draftOf(NOTE))
            )
        )
    )

    private fun draftOf(note: RelativePath) = NoteDraft(note, LINES.joinToString("\n"))

    private companion object {
        val NOTE = RelativePath("Work/Report.md")
        val OTHER = RelativePath("Work/Minutes.md")
        val LINES = List(size = 120) { "Line number $it of the report." }
    }
}
