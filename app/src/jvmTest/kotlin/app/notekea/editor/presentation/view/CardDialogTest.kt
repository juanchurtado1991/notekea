package app.notekea.editor.presentation.view

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.platform.domain.DialogButtonOrder
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.platform.LocalPlatformConventions
import app.notekea.editor.presentation.model.CardDraft
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The study card written by hand: its answer the selection, nothing added while a field is empty. */
@OptIn(ExperimentalTestApi::class)
class CardDialogTest {
    private val added = mutableListOf<Pair<String, String>>()

    @Test
    fun `a card is added only once both fields are written`() = runComposeUiTest {
        show(DialogButtonOrder.CANCEL_THEN_PRIMARY)
        onNodeWithText(ADD).performClick()
        onNodeWithText(MISSING).assertExists()
        onAllNodes(matcher = hasSetTextAction())[0].performTextInput(QUESTION)
        onNodeWithText(ADD).performClick()
        val expected = listOf(QUESTION to ANSWER)
        assertEquals(expected, added)
    }

    // The redundancy review of 2026-12-21: the buttons were laid out by hand, Cancel first on Windows too.
    @Test
    fun `Windows shows Add card before Cancel`() = runComposeUiTest {
        show(DialogButtonOrder.PRIMARY_THEN_CANCEL)
        val add = onNodeWithText(ADD).getUnclippedBoundsInRoot()
        val cancel = onNodeWithText(CANCEL).getUnclippedBoundsInRoot()
        assertTrue(add.left < cancel.left)
    }

    private fun ComposeUiTest.show(buttonOrder: DialogButtonOrder) = setContent {
        val conventions = PreviewPlatformConventions.linux.copy(dialogButtonOrder = buttonOrder)

        CompositionLocalProvider(LocalPlatformConventions provides conventions) {
            NotekeaTheme(false) {
                CardDialog(
                    CardDraft(ANSWER),
                    { question, answer -> added.add(question to answer) },
                    {}
                )
            }
        }
    }

    private companion object {
        const val ADD = "Add card"
        const val ANSWER = "650 USD"
        const val CANCEL = "Cancel"
        const val MISSING = "Write the question and the answer."
        const val QUESTION = "Monthly rent?"
    }
}
