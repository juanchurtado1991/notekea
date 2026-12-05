package app.notekea.charts.presentation.view

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartEdit
import app.notekea.charts.domain.ChartShape
import app.notekea.charts.presentation.ChartsState
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** The Charts tab with none yet, and the editor's shapes. */
@OptIn(ExperimentalTestApi::class)
class ChartsScreensTest {
    @Test
    fun `with no chart the tab invites to make the first, and New chart makes it`() =
        runComposeUiTest {
            var created = 0

            setContent {
                NotekeaTheme(darkTheme = false) {
                    ChartsContent(
                        state = ChartsState(isLoading = false),
                        onCreate = {
                            created++
                        },
                        onOpen = {}
                    )
                }
            }

            onNodeWithText(text = "Make your first chart").assertExists()
            onNodeWithText(text = "New chart").performClick()
            assertEquals(expected = 1, actual = created)
        }

    @Test
    fun `a shape clicked in the palette is added to the chart`() = runComposeUiTest {
        val edits = mutableListOf<ChartEdit>()

        setContent {
            NotekeaTheme(darkTheme = false) {
                ChartEditor(
                    chart = Chart.EMPTY,
                    actions = ChartEditorActions(onEdit = { edits.add(it) }),
                    description = "Flow"
                )
            }
        }

        waitForIdle()
        onNodeWithContentDescription(label = "Decision").performClick()
        val shapes = edits.filterIsInstance<ChartEdit.Add>().map { it.shape }
        assertEquals(expected = listOf(ChartShape.DIAMOND), actual = shapes)
    }
}
