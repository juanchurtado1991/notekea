package app.notekea.core.presentation.designsystem.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import app.notekea.core.presentation.designsystem.components.tabs.TabDrag
import app.notekea.core.presentation.designsystem.components.tabs.TabDropTargets
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A tab dragged along its row: the others slide aside by its width to open the place it would take,
 * it stays on the row's line while the pointer is on the row, follows the pointer off it, and glides into its place.
 */
class TabDropTargetsTest {
    private val targets = TabDropTargets().apply {
        row = Rect(0f, 0f, ROW_WIDTH, ROW_HEIGHT)

        (0..2).forEach {
            places[it] =
                Rect(
                    it * TAB_WIDTH,
                    0f,
                    (it + 1) * TAB_WIDTH,
                    ROW_HEIGHT
                )
        }
    }

    @Test
    fun `the tabs between the dragged one and the place it would take slide aside by its width`() {
        val right = drag(
            0,
            Offset(
                2.2f * TAB_WIDTH,
                0f
            )
        )

        val left = drag(
            2,
            Offset(
                -2.2f * TAB_WIDTH,
                0f
            )
        )

        assertEquals(
            listOf(2, 0) to listOf(-TAB_WIDTH, -TAB_WIDTH, TAB_WIDTH, TAB_WIDTH, 0f),
            listOf(targets.slotOf(right), targets.slotOf(left)) to listOf(
                targets.shiftOf(1, right),
                targets.shiftOf(2, right),
                targets.shiftOf(0, left),
                targets.shiftOf(1, left),
                targets.shiftOf(
                    1,
                    drag(
                        0,
                        Offset(
                            0.2f * TAB_WIDTH,
                            0f
                        )
                    )
                )
            )
        )
    }

    @Test
    fun `the dragged tab keeps to the row's line over the row and follows the pointer off it, moving no other tab`() {
        val along = drag(
            0,
            Offset(
                TAB_WIDTH,
                ROW_HEIGHT / 4
            )
        )

        val off = drag(
            0,
            Offset(
                TAB_WIDTH,
                ROW_HEIGHT * 3
            )
        )

        assertEquals(
            listOf(
                Offset(TAB_WIDTH, 0f),
                Offset(
                    TAB_WIDTH,
                    ROW_HEIGHT * 3
                )
            ) to 0f,
            listOf(targets.offsetOf(along), targets.offsetOf(off)) to
                targets.shiftOf(1, off)
        )
    }

    @Test
    fun `once let go, the tab glides into its place and that place holds while it moves`() {
        val drag = drag(
            index = 0,
            travel = Offset(
                1.6f * TAB_WIDTH,
                0f
            )
        ).apply { landing = 1 }

        drag.travel = Offset(
            TAB_WIDTH * 2,
            0f
        )

        assertEquals(
            listOf(TAB_WIDTH, -TAB_WIDTH * 2) to 1,
            listOf(
                targets.glideTo(1, drag),
                targets.glideTo(
                    0,
                    drag(2, Offset.Zero)
                )
            ) to targets.slotOf(drag)
        )
    }

    private fun drag(index: Int, travel: Offset) = TabDrag(
        index = index,
        keys = KEYS,
        start = Offset(
            (index + HALF) * TAB_WIDTH,
            ROW_HEIGHT / 2
        )
    ).apply { this.travel = travel }

    companion object {
        private const val HALF = 0.5f
        private const val ROW_HEIGHT = 34f
        private const val ROW_WIDTH = 600f
        private const val TAB_WIDTH = 100f
        private val KEYS = listOf("a", "b", "c")
    }
}
