package app.notekea.graph.presentation

import androidx.compose.ui.geometry.Offset
import app.notekea.core.notes.domain.RelativePath
import app.notekea.graph.presentation.model.GraphDot
import app.notekea.graph.presentation.view.noteAt
import kotlin.test.Test
import kotlin.test.assertEquals

/** Which dot a click picks where several overlap. */
class GraphHitTest {
    @Test
    fun `a click where dots overlap picks the one drawn on top, not the last in the vault`() {
        val center = dotOf(CENTER, 0)

        val neighbor = dotOf(NEIGHBOR, 1)

        val picked = noteAt(
            Offset.Zero,
            listOf(center, neighbor),
            mapOf(CENTER to Offset.Zero, NEIGHBOR to Offset(2f, 0f)),
            1f
        )

        assertEquals(CENTER, picked)
    }

    private fun dotOf(path: RelativePath, depth: Int) = GraphDot(
        path,
        path.nameWithoutExtension,
        "",
        0f,
        0f,
        10f,
        depth
    )

    private companion object {
        val CENTER = RelativePath("Center.md")
        val NEIGHBOR = RelativePath("Neighbor.md")
    }
}
