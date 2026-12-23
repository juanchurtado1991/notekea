package app.notekea.charts.presentation.view

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import app.notekea.charts.domain.ChartEdit
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** What a press on the canvas finds. */
@OptIn(ExperimentalTestApi::class)
class ChartCanvasPressTest {
    @Test
    fun `a box added after the last press is dragged by the next one, from where it is`() = runComposeUiTest {
        val whole = ChartSamples.ORDERS
        val box = whole.nodes.last()
        var chart by mutableStateOf(whole.copy(nodes = whole.nodes - box, edges = emptyList()))
        val edits = mutableListOf<ChartEdit>()
        val editing = ChartEditing({ whole })

        setContent {
            NotekeaTheme(false) {
                ChartCanvas(chart, editing, { edits += it }, {}, CANVAS, Modifier.size(600.dp, 400.dp))
            }
        }

        onNodeWithContentDescription(CANVAS).performMouseInput {
            moveTo(Offset(5f, 5f))
            press()
            release()
        }

        waitForIdle()
        chart = whole.copy(edges = emptyList())
        waitForIdle()

        val middle = requireNotNull(editing.view).screenOf(
            box.x + box.width / 2f,
            box.y + box.height / 2f
        )

        onNodeWithContentDescription(CANVAS).performMouseInput {
            moveTo(middle)
            press()
            moveBy(Offset(10f, 0f))
            release()
        }

        waitForIdle()

        assertEquals(
            listOf(box.id),
            edits
                .filterIsInstance<ChartEdit.MoveAll>()
                .flatMap { edit -> edit.moves.map { it.id } }
                .distinct()
        )
    }

    private companion object {
        const val CANVAS = "Orders"
    }
}
