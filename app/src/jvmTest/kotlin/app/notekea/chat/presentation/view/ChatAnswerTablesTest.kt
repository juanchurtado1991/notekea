package app.notekea.chat.presentation.view

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.presentation.model.ActionStatus
import app.notekea.chat.presentation.model.ChatAction
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.model.ChatPreviewData
import app.notekea.chat.presentation.viewmodel.after
import app.notekea.core.memory.domain.MemoryNote
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What the chat says is shown beside what it found or kept. */
@OptIn(ExperimentalTestApi::class)
class ChatAnswerTablesTest {
    private val table = ChatPreviewData.found.found.single()

    private fun ComposeUiTest.show(entry: ChatEntry, intents: MutableList<ChatIntent> = mutableListOf()) = setContent {
        NotekeaTheme(false) {
            Box(Modifier.size(WIDTH_DP.dp, HEIGHT_DP.dp)) {
                ChatMessages(listOf(entry), { intents += it })
            }
        }
    }

    // The final review of 2026-12-28: the tables took the answer's place, and it was only in what the model read.
    @Test
    fun `an answer is shown above the tables it is from, whose rows open their notes`() = runComposeUiTest {
        val intents = mutableListOf<ChatIntent>()

        val answered = ChatPreviewData.writing
            .after(AgentStep.Finished(ANSWER, listOf(table), ChatPreviewData.sources))

        show(answered, intents)

        val answerBottom = onNodeWithText(ANSWER).fetchSemanticsNode().boundsInRoot.bottom
        val tableTop = onNodeWithText(ROW).fetchSemanticsNode().boundsInRoot.top
        onNodeWithText(ROW).performClick()

        assertTrue(answerBottom <= tableTop)
        assertEquals(listOf<ChatIntent>(ChatIntent.OnFoundClick(table.rows.first())), intents)
    }

    @Test
    fun `a line kept in a memory too long to read whole says so under its card`() = runComposeUiTest {
        val step = ActionStep(ActionKind.REMEMBER, listOf(MemoryNote.PATH), text = "my dentist is Dr. Ruiz")

        val action = ChatAction(
            ActionStatus.DONE,
            steps = listOf(step),
            leftOut = listOf(ActionProblem.MemoryFull)
        )

        show(ChatPreviewData.answered.copy(outcome = TurnOutcome.ACTED, action = action))

        onNodeWithText("My memory is now longer", substring = true).assertExists()
    }

    private companion object {
        const val WIDTH_DP = 340
        const val HEIGHT_DP = 900
        const val ANSWER = "You rated two books four or more."
        const val ROW = "Dune"
    }
}
