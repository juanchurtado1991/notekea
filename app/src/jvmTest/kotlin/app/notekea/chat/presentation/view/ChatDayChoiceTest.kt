package app.notekea.chat.presentation.view

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.presentation.model.ActionStatus
import app.notekea.chat.presentation.model.ChatAction
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** The card asks which note is today's: those that may be it by name, or a new one; Do it waits for the answer. */
@OptIn(ExperimentalTestApi::class)
class ChatDayChoiceTest {
    @Test
    fun `the question names the notes, and each button sends its choice`() = runComposeUiTest {
        val intents = mutableListOf<ChatIntent>()

        setContent {
            NotekeaTheme(false) {
                ChatActionView(1, asking(ActionStatus.PROPOSED), { intents += it })
            }
        }

        onNodeWithText("Today may already have its note: Diary/28 X 2026.", substring = true).assertExists()
        onNodeWithText("Do it").assertIsNotEnabled()
        onNodeWithText("Diary/28 X 2026").performClick()
        onNodeWithText("A new note for today").performClick()
        waitForIdle()

        assertEquals(
            listOf<ChatIntent>(ChatIntent.OnActionDayChoose(1, UNCLEAR), ChatIntent.OnActionDayChoose(1, null)),
            intents
        )
    }

    @Test
    fun `a card cancelled asks no more`() = runComposeUiTest {
        setContent {
            NotekeaTheme(false) {
                ChatActionView(1, asking(ActionStatus.CANCELLED), {})
            }
        }

        onNodeWithText("Today may already have its note", substring = true).assertDoesNotExist()
        onNodeWithText("A new note for today").assertDoesNotExist()
    }

    @Test
    fun `with the change to today's note left out nothing is asked, and Do it makes the others`() = runComposeUiTest {
        val asked = asking(ActionStatus.PROPOSED)
        val both = asked.copy(steps = asked.steps + ActionStep(ActionKind.CREATE_NOTE, title = "Trip"))
        val intents = mutableListOf<ChatIntent>()

        setContent {
            NotekeaTheme(false) {
                ChatActionView(1, both.toggled(0), { intents += it })
            }
        }

        onNodeWithText("Today may already have its note", substring = true).assertDoesNotExist()
        onNodeWithText("A new note for today").assertDoesNotExist()
        onNodeWithText("Do 1 of 2").assertIsEnabled()
        onNodeWithText("Do 1 of 2").performClick()
        waitForIdle()

        assertEquals(listOf<ChatIntent>(ChatIntent.OnActionConfirm(1)), intents)
    }

    private fun asking(status: ActionStatus): ChatAction = ChatAction(
        status,
        steps = listOf(ActionStep(ActionKind.ADD_TASK, text = "Call Ana")),
        problem = ActionProblem.DayUnclear(CalendarDate(2026, 12, 28), listOf(UNCLEAR))
    )

    private companion object {
        val UNCLEAR = RelativePath("Diary/28 X 2026.md")
    }
}
