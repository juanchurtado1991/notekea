package app.notekea.tasks.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.tasks.domain.TaskGrouping
import app.notekea.tasks.domain.TaskList
import kotlin.test.Test
import kotlin.test.assertEquals

/** The Tasks tab on screen. */
@OptIn(ExperimentalTestApi::class)
class TasksContentTest {
    @Test
    fun `a task's text opens it, and By date changes the groups`() = runComposeUiTest {
        val intents = mutableListOf<TasksIntent>()

        setContent {
            NotekeaTheme(false) {
                TasksContent(
                    TasksPreviewData.state,
                    { intents += it }
                )
            }
        }

        onNodeWithText("Write the announcement").performClick()
        onNodeWithText("By date").performClick()
        waitForIdle()

        assertEquals(
            listOf(
                TasksIntent.OnTaskOpen(TasksPreviewData.row),
                TasksIntent.OnGroupingChange(TaskGrouping.DATE)
            ),
            intents
        )
    }

    @Test
    fun `the foot counts, and no task says what to do`() = runComposeUiTest {
        var state by mutableStateOf(TasksPreviewData.state)

        setContent {
            NotekeaTheme(false) { TasksContent(state, {}) }
        }

        onNodeWithText("1 open of 2 tasks").assertExists()
        state = state.copy(list = TaskList())
        waitForIdle()

        onNodeWithText("No open tasks here").assertExists()
    }
}
