package app.notekea.query.presentation.kanban

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.layout
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.query.domain.BoardCard
import kotlin.test.Test
import kotlin.test.assertEquals

/** A card of the board under the pointer. */
@OptIn(ExperimentalTestApi::class)
class KanbanDragTest {
    private val drag = KanbanDrag()
    private var card by mutableStateOf(BoardCard(RelativePath("Read Dune.md"), tags = listOf("books")))
    private var above by mutableStateOf(0)

    @Test
    fun `a card whose note changes while it is dragged is not left lifted`() = runComposeUiTest {
        show()
        dragCard()
        val during = drag.card
        card = card.copy(tags = listOf("read"))
        waitForIdle()

        assertEquals("Read Dune.md" to null, during?.path?.value to drag.card)
    }

    @Test
    fun `a card scrolled half out of its column is held where the pointer took it`() = runComposeUiTest {
        above = 20
        show()
        dragCard()

        assertEquals(drag.grab.y - above + MOVED, drag.at.y, 1.5f)
    }

    // The card drawn [above] pixels over the top of what shows it, as a scrolled column does.
    private fun ComposeUiTest.show() = setContent {
        NotekeaTheme(false) {
            Box(Modifier.size(300.dp, 200.dp).clipToBounds()) {
                Box(
                    Modifier.layout { measurable, _ ->
                        val placed = measurable.measure(Constraints.fixedWidth(300))
                        layout(placed.width, placed.height) { placed.place(0, -above) }
                    }
                ) {
                    KanbanCard(card, 0, drag, {}, {}, {})
                }
            }
        }
    }

    private fun ComposeUiTest.dragCard() {
        onNodeWithText("Read Dune").performMouseInput {
            moveTo(bottomCenter - Offset(0f, 2f))
            press()
            moveBy(Offset(0f, MOVED))
        }

        waitForIdle()
    }

    private companion object {
        const val MOVED = 30f
    }
}
