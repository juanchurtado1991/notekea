package app.notekea.feature.chat.presentation.view

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.presentation.model.ChatEntry
import app.notekea.feature.chat.presentation.model.ChatPreviewData
import app.notekea.feature.chat.presentation.viewmodel.after
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ChatAnswerBesideCardTest {
    private val changes = listOf(ActionStep(ActionKind.ADD_TAG, listOf(RelativePath("Books/Dune.md")), tag = "später"))

    private val answered = ChatPreviewData.writing
        .after(AgentStep.Proposed(changes, SAID, isAnswer = true))

    @Test
    fun `the answer is over the card`() = runComposeUiTest {
        show(answered)

        val answerBottom = onNodeWithText(SAID).fetchSemanticsNode().boundsInRoot.bottom
        val buttonTop = onNodeWithText(DO_IT).fetchSemanticsNode().boundsInRoot.top

        assertTrue(answerBottom <= buttonTop)
    }

    @Test
    fun `an answer that was cut says so over the card`() = runComposeUiTest {
        show(answered.copy(isCut = true))
        onNodeWithText(CUT).assertExists()
        onNodeWithText(DO_IT).assertExists()
    }

    @Test
    fun `the answer is there when the chat is opened again`() = runComposeUiTest {
        show(ChatEntry.of(answered.toTurn(), answered.id))
        onNodeWithText(SAID).assertExists()
    }

    @Test
    fun `the answer is over the line that says the notes lack what was to be written`() = runComposeUiTest {
        show(ChatPreviewData.writing.after(AgentStep.Finished("", beside = SAID)))

        val answerBottom = onNodeWithText(SAID).fetchSemanticsNode().boundsInRoot.bottom
        val lineTop = onNodeWithText(NOT_FOUND).fetchSemanticsNode().boundsInRoot.top

        assertTrue(answerBottom <= lineTop)
    }

    @Test
    fun `a line on the change is not shown, as the card says it`() = runComposeUiTest {
        show(ChatPreviewData.writing.after(AgentStep.Proposed(changes, SAID)))

        onNodeWithText(DO_IT).assertExists()
        onNodeWithText(SAID).assertDoesNotExist()
    }

    private fun ComposeUiTest.show(entry: ChatEntry) {
        setContent {
            NotekeaTheme(false) {
                ChatMessages(listOf(entry), {})
            }
        }

        waitForIdle()
    }

    private companion object {
        const val CUT = "This answer was too long and ends here. Ask about one part to get the rest."
        const val SAID = "Frank Herbert hat Dune geschrieben."
        const val DO_IT = "Do it"
        const val NOT_FOUND = "I couldn't find this in your notes."
    }
}
