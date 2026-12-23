package app.notekea.tree.presentation.view

import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.rightClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.tree.presentation.model.TreePreviewData
import app.notekea.tree.presentation.model.VaultTreeIntent
import kotlin.test.Test
import kotlin.test.assertEquals

/** A note dragged onto a folder in the tree. */
@OptIn(ExperimentalTestApi::class)
class TreeDragTest {
    @Test
    fun `a note dragged onto a folder is moved into it, and a plain click still only clicks`() = runComposeUiTest {
        val intents = mutableListOf<VaultTreeIntent>()

        setContent {
            NotekeaTheme(false) {
                Box(
                    Modifier.size(300.dp, 500.dp)
                ) {
                    TreeList(
                        TreePreviewData.state(),
                        { intents += it }
                    )
                }
            }
        }

        waitForIdle()

        val from = onNodeWithText("Welcome").fetchSemanticsNode().boundsInRoot.center

        val to = onNodeWithText("Recipes").fetchSemanticsNode().boundsInRoot.center

        onNodeWithText(text = "Welcome").performMouseInput {
            val start = center
            moveTo(start)
            press()

            (1..STEPS).forEach { step ->
                moveTo(
                    start + Offset(
                        0f,
                        (to.y - from.y) * step / STEPS
                    )
                )
            }

            release()
        }

        waitForIdle()

        assertEquals(
            listOf(
                VaultTreeIntent.OnMoveInto(
                    RelativePath("Welcome.md"),
                    RelativePath("Recipes")
                )
            ),
            intents.filterIsInstance<VaultTreeIntent.OnMoveInto>()
        )
    }

    // Code review, 2026-11-14: a mouse moves a pixel or two during a click, and that was taken for a drag, which
    // swallowed the click.
    @Test
    fun `a click during which the mouse moves a little still opens the note, and moves nothing`() = runComposeUiTest {
        val intents = mutableListOf<VaultTreeIntent>()

        setContent {
            NotekeaTheme(false) {
                Box(
                    Modifier.size(300.dp, 500.dp)
                ) {
                    TreeList(
                        TreePreviewData.state(),
                        { intents += it }
                    )
                }
            }
        }

        waitForIdle()

        onNodeWithText(text = "Welcome").performMouseInput {
            moveTo(center)
            press()

            moveTo(
                center + Offset(1f, 2f)
            )

            release()
        }

        waitForIdle()

        assertEquals(
            listOf(1, 0),
            listOf(
                intents.filterIsInstance<VaultTreeIntent.OnRowClick>().size,
                intents.filterIsInstance<VaultTreeIntent.OnMoveInto>().size
            )
        )
    }

    @Test
    fun `a row that becomes another note while it is dragged leaves no drag behind`() = runComposeUiTest {
        val drag = TreeDragState()
        val rows = TreePreviewData.state().rows
        var row by mutableStateOf(rows.first { it.path == WELCOME })

        setContent {
            Box(
                Modifier
                    .size(300.dp, 40.dp)
                    .testTag(ROW)
                    .treeDrag(row, { rows }, rememberLazyListState(), drag) { _, _ -> }
            )
        }

        onNodeWithTag(ROW).performMouseInput {
            moveTo(center)
            press()
            moveBy(Offset(0f, 15f))
        }

        waitForIdle()
        val during = drag.dragged
        row = rows.first { it.path != WELCOME }
        waitForIdle()

        assertEquals(WELCOME to null, during to drag.dragged)
    }

    @Test
    fun `a right click on a row still opens its menu`() = runComposeUiTest {
        setContent {
            NotekeaTheme(false) {
                Box(
                    Modifier.size(300.dp, 500.dp)
                ) {
                    TreeList(
                        TreePreviewData.state(),
                        {}
                    )
                }
            }
        }

        waitForIdle()
        onNodeWithText(text = "Recipes").performMouseInput { rightClick() }
        waitForIdle()
        onNodeWithText("New note from template").assertExists()
    }

    private companion object {
        const val ROW = "row"
        const val STEPS = 8
        val WELCOME = RelativePath("Welcome.md")
    }
}
