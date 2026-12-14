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
                        onFind = {},
                        actions = ChartCardActions()
                    )
                }
            }

            onNodeWithText(text = "Make your first chart").assertExists()
            onNodeWithText(text = "New chart").performClick()
            assertEquals(expected = 1, actual = created)
        }

    @Test
    fun `Find shows the charts whose name holds the words typed, and says when none does`() =
        runComposeUiTest {
            val orders = RelativePath(value = "charts/Orders.canvas")
            val study = RelativePath(value = "charts/Study plan.canvas")

            var state by mutableStateOf(
                ChartsState(
                    paths = listOf(orders, study),
                    listed = mapOf(orders to ChartSamples.ORDERS),
                    isLoading = false
                )
            )

            setContent {
                NotekeaTheme(darkTheme = false) {
                    ChartsContent(
                        state = state,
                        onCreate = {},
                        onFind = { state = state.copy(find = it) },
                        actions = ChartCardActions()
                    )
                }
            }

            onNode(matcher = hasSetTextAction()).performTextInput(text = "study")
            onNodeWithText(text = "Study plan").assertExists()
            onNodeWithText(text = "Orders").assertDoesNotExist()
            onNode(matcher = hasSetTextAction()).performTextClearance()
            onNode(matcher = hasSetTextAction()).performTextInput(text = "budget")
            onNodeWithText(text = "No chart is called “budget”").assertExists()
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

    @Test
    fun `a box double-clicked is written in, and Enter says its words`() = runComposeUiTest {
        val chart = ChartSamples.ORDERS
        val id = chart.nodes.first().id
        val edits = mutableListOf<ChartEdit>()

        val editing = ChartEditing(chart = { chart }).apply {
            fit(
                size = Size(width = 600f, height = 400f),
                density = 1f
            )

            click(at = 0L, doubleTap = 1L, isAdding = false, id = id)
            click(at = 1L, doubleTap = 1L, isAdding = false, id = id)
        }

        setContent {
            NotekeaTheme(darkTheme = false) {
                Box(modifier = Modifier.size(width = 600.dp, height = 400.dp)) {
                    ChartWords(
                        chart = chart,
                        editing = editing,
                        onEdit = { edits.add(it) }
                    )
                }
            }
        }

        waitForIdle()
        val field = onNode(matcher = hasSetTextAction())
        field.performTextClearance()
        field.performTextInput(text = "Paid?")
        field.performKeyInput { pressKey(key = Key.Enter) }
        val written: List<ChartEdit> = listOf(ChartEdit.Write(id = id, text = "Paid?"))

        assertEquals(
            expected = written,
            actual = edits.toList()
        )
    }

    @Test
    fun `the one name dialog renames a chart from its own name`() = runComposeUiTest {
        val names = mutableListOf<String>()

        setContent {
            NotekeaTheme(darkTheme = false) {
                ChartNameDialog(
                    charts = emptyList(),
                    platformConventions = PreviewPlatformConventions.linux,
                    onName = { names += it },
                    onPick = {},
                    onDismiss = {},
                    error = null,
                    current = "Orders"
                )
            }
        }

        onNodeWithText(text = "Rename chart").assertExists()
        onNode(matcher = hasSetTextAction()).performTextClearance()
        onNode(matcher = hasSetTextAction()).performTextInput(text = "Orders 2")
        onNodeWithText(text = "Rename").performClick()
        assertEquals(expected = listOf("Orders 2"), actual = names)
    }
}
