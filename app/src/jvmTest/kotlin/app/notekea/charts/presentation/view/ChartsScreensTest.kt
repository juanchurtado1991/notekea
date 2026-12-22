package app.notekea.charts.presentation.view

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartEdit
import app.notekea.charts.domain.ChartShape
import app.notekea.charts.presentation.ChartsState
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.presentation.ChartNameDialog
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** The Charts tab with none yet, and the editor's shapes. */
@OptIn(ExperimentalTestApi::class)
class ChartsScreensTest {
    @Test
    fun `with no chart the tab invites to make the first, and New chart makes it`() = runComposeUiTest {
        var created = 0

        setContent {
            NotekeaTheme(false) {
                ChartsContent(
                    ChartsState(isLoading = false),
                    {
                        created++
                    },
                    {},
                    ChartCardActions()
                )
            }
        }

        onNodeWithText("Make your first chart").assertExists()
        onNodeWithText("New chart").performClick()
        assertEquals(1, created)
    }

    @Test
    fun `Find shows the charts whose name holds the words typed, and says when none does`() = runComposeUiTest {
        val orders = RelativePath("charts/Orders.canvas")
        val study = RelativePath("charts/Study plan.canvas")

        var state by mutableStateOf(
            ChartsState(
                listOf(orders, study),
                mapOf(orders to ChartSamples.ORDERS),
                isLoading = false
            )
        )

        setContent {
            NotekeaTheme(false) {
                ChartsContent(
                    state,
                    {},
                    { state = state.copy(find = it) },
                    ChartCardActions()
                )
            }
        }

        onNode(matcher = hasSetTextAction()).performTextInput("study")
        onNodeWithText("Study plan").assertExists()
        onNodeWithText("Orders").assertDoesNotExist()
        onNode(hasSetTextAction()).performTextClearance()
        onNode(matcher = hasSetTextAction()).performTextInput("budget")
        onNodeWithText("No chart is called “budget”").assertExists()
    }

    @Test
    fun `a shape clicked in the palette is added to the chart`() = runComposeUiTest {
        val edits = mutableListOf<ChartEdit>()

        setContent {
            NotekeaTheme(false) {
                ChartEditor(
                    Chart.EMPTY,
                    ChartEditorActions({ edits.add(it) }),
                    "Flow"
                )
            }
        }

        waitForIdle()
        onNodeWithContentDescription("Decision").performClick()
        val shapes = edits.filterIsInstance<ChartEdit.Add>().map { it.shape }
        assertEquals(listOf(ChartShape.DIAMOND), shapes)
    }

    @Test
    fun `a box double-clicked is written in, and Enter says its words`() = runComposeUiTest {
        val chart = ChartSamples.ORDERS
        val id = chart.nodes.first().id
        val edits = mutableListOf<ChartEdit>()

        val editing = ChartEditing(chart = { chart }).apply {
            fit(
                Size(600f, 400f),
                1f
            )

            click(0L, 1L, false, id)
            click(1L, 1L, false, id)
        }

        setContent {
            NotekeaTheme(false) {
                Box(Modifier.size(600.dp, 400.dp)) {
                    ChartWords(
                        chart,
                        editing,
                        { edits.add(it) }
                    )
                }
            }
        }

        waitForIdle()
        val field = onNode(hasSetTextAction())
        field.performTextClearance()
        field.performTextInput("Paid?")
        field.performKeyInput { pressKey(Key.Enter) }
        val written: List<ChartEdit> = listOf(ChartEdit.Write(id, "Paid?"))

        assertEquals(
            written,
            edits.toList()
        )
    }

    @Test
    fun `the one name dialog renames a chart from its own name`() = runComposeUiTest {
        val names = mutableListOf<String>()

        setContent {
            NotekeaTheme(false) {
                ChartNameDialog(
                    emptyList(),
                    PreviewPlatformConventions.linux,
                    { names += it },
                    {},
                    {},
                    null,
                    "Orders"
                )
            }
        }

        onNodeWithText("Rename chart").assertExists()
        onNode(hasSetTextAction()).performTextClearance()
        onNode(matcher = hasSetTextAction()).performTextInput("Orders 2")
        onNodeWithText("Rename").performClick()
        assertEquals(listOf("Orders 2"), names)
    }
}
