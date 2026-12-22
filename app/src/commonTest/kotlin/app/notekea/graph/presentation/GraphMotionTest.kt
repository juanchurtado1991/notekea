package app.notekea.graph.presentation

import androidx.compose.ui.geometry.Offset
import app.notekea.core.notes.domain.RelativePath
import app.notekea.graph.presentation.model.GraphDot
import app.notekea.graph.presentation.view.GraphMotion
import kotlin.test.Test
import kotlin.test.assertEquals

/** How the map moves between two sets of notes. */
class GraphMotionTest {
    @Test
    fun `the first notes arrive at once`() {
        val motion = GraphMotion.after(
            listOf(dotAt(A, 40f)),
            null,
            null
        )

        assertEquals(
            Offset(40f, 0f),
            motion.placeOf(dotAt(A, 40f))
        )
    }

    @Test
    fun `a note found on the vault leads its neighbors out of its place, and the rest fade`() {
        val vault = GraphMotion.after(
            listOf(dotAt(A, 300f), dotAt(B, -80f)),
            null,
            null
        )

        val dots = listOf(dotAt(A, 0f), dotAt(C, 170f))

        val around = GraphMotion.after(dots, vault, A)

        assertEquals(
            Offset(300f, 0f),
            around.placeOf(dotAt(A, 0f))
        )

        assertEquals(
            Offset(300f, 0f),
            around.placeOf(dotAt(C, 170f))
        )

        assertEquals(
            listOf(B),
            around.leaving.map { it.path }
        )
    }

    @Test
    fun `notes come out of the middle when nothing was on the map`() {
        val empty = GraphMotion.after(emptyList(), null, null)

        val around = GraphMotion.after(
            listOf(dotAt(C, 170f)),
            empty,
            A
        )

        assertEquals(
            Offset.Zero,
            around.placeOf(dotAt(C, 170f))
        )
    }

    private fun dotAt(path: RelativePath, x: Float) = GraphDot(
        path,
        path.nameWithoutExtension,
        "",
        x,
        0f,
        10f,
        0
    )

    private companion object {
        val A = RelativePath("A.md")
        val B = RelativePath("B.md")
        val C = RelativePath("C.md")
    }
}
