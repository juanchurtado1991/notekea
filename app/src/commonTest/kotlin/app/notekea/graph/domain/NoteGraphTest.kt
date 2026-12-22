package app.notekea.graph.domain

import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The graph's shape and places, on a small vault. */
class NoteGraphTest {
    private val graph = NoteGraph(
        listOf(A, B, C, D, ORPHAN).map { GraphNode(it, 1) },
        listOf(GraphEdge.between(A, B), GraphEdge.between(B, C), GraphEdge.between(C, D))
    )

    @Test
    fun `depths count the links away, and stop where asked`() {
        assertEquals(
            listOf(mapOf(A to 0, B to 1), mapOf(A to 0, B to 1, C to 2)),
            listOf(
                graph.depthsFrom(A, 1),
                graph.depthsFrom(A, 2)
            )
        )
    }

    @Test
    fun `an edge has no direction, and related notes never replace a link`() {
        val related = graph.withRelated(
            A,
            listOf(B, D)
        )

        assertEquals(
            GraphEdge.between(A, B),
            GraphEdge.between(B, A)
        )

        assertEquals(
            listOf(GraphEdge(A, D, true)),
            related.edges.filter { it.isRelated }
        )
    }

    @Test
    fun `a link comes and goes with the count of both notes`() {
        val linked = graph.withLink(A, D)

        assertTrue(GraphEdge.between(A, D) in linked.edges)

        assertEquals(
            2,
            linked.nodes.first { it.path == A }.links
        )

        assertEquals(
            graph,
            linked.withoutLink(D, A)
        )
    }

    @Test
    fun `folders and orphans can be left out`() {
        assertEquals(
            listOf(listOf(A, B, D, ORPHAN), listOf(A, B, C, D)),
            listOf(
                graph
                    .withoutFolders(folders = setOf("Work"))
                    .nodes
                    .map { it.path },
                graph.withoutOrphans().nodes.map { it.path }
            )
        )
    }

    @Test
    fun `rings put the center in the middle and each ring farther out, the same way every time`() {
        val depths = graph.depthsFrom(A, 2)

        val around = graph.only(depths.keys)

        val points = GraphLayout().rings(around, depths)

        assertEquals(
            GraphPoint(0f, 0f),
            points[A]
        )

        assertTrue(distance(points.getValue(C)) > distance(points.getValue(B)))

        assertEquals(
            points,
            GraphLayout().rings(around, depths)
        )
    }

    @Test
    fun `a crowded inner ring stays inside a sparse outer one`() {
        val hub = RelativePath("Hub.md")
        val far = RelativePath("Far.md")
        val near = (0 until 30).map { RelativePath("Near $it.md") }

        val depths = mapOf(hub to 0, far to 2) + near.associateWith { 1 }

        val points = GraphLayout().rings(
            NoteGraph(
                (listOf(hub, far) + near).map { GraphNode(it, 1) },
                emptyList()
            ),
            depths
        )

        val isOutside = distance(points.getValue(far)) > distance(points.getValue(near.first()))

        assertTrue(isOutside)
    }

    @Test
    fun `a spread keeps linked notes closer than the rest, and a large vault stays fast`() = runTest {
        val points = GraphLayout().spread(graph)

        val large = NoteGraph(
            (0 until 2_000).map {
                GraphNode(RelativePath("$it.md"), 0)
            },
            emptyList()
        )

        val spread = GraphLayout().spread(large)

        assertTrue(gap(points, A, B) < gap(points, A, D))

        assertEquals(2_000, spread.size)
    }

    private fun distance(point: GraphPoint): Float = point.x * point.x + point.y * point.y

    private fun gap(
        points: Map<RelativePath, GraphPoint>,
        one: RelativePath,
        other: RelativePath
    ): Float {
        val first = points.getValue(one)
        val second = points.getValue(other)

        return distance(
            GraphPoint(
                first.x - second.x,
                first.y - second.y
            )
        )
    }

    private companion object {
        val A = RelativePath("A.md")
        val B = RelativePath("B.md")
        val C = RelativePath("Work/C.md")
        val D = RelativePath("D.md")
        val ORPHAN = RelativePath("Orphan.md")
    }
}
