package app.notekea.editor.presentation.view

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.presentation.model.CardDraft
import kotlin.test.Test
import kotlin.test.assertEquals

/** The study card written by hand: its answer the selection, nothing added while a field is empty. */
@OptIn(ExperimentalTestApi::class)
class CardDialogTest {
    @Test
    fun `a card is added only once both fields are written`() = runComposeUiTest {
        val added = mutableListOf<Pair<String, String>>()

        setContent {
            NotekeaTheme(darkTheme = false) {
                CardDialog(
                    draft = CardDraft(answer = ANSWER),
                    onAdd = { question, answer -> added.add(question to answer) },
                    onClose = {}
                )
            }
        }

        onNodeWithText(text = ADD).performClick()
        onNodeWithText(text = MISSING).assertExists()
        onAllNodes(matcher = hasSetTextAction())[0].performTextInput(text = QUESTION)
        onNodeWithText(text = ADD).performClick()
        val expected = listOf(QUESTION to ANSWER)
        assertEquals(expected = expected, actual = added)
    }

    private companion object {
        const val ADD = "Add card"
        const val ANSWER = "650 USD"
        const val MISSING = "Write the question and the answer."
        const val QUESTION = "Monthly rent?"
    }
}
