package app.notekea.graph.presentation

import app.notekea.core.notes.domain.FuzzyMatcher
import app.notekea.core.notes.domain.RelativePath
import app.notekea.graph.domain.GraphNode
import app.notekea.graph.domain.GraphPoint
import app.notekea.graph.domain.NoteGraph
import app.notekea.graph.presentation.viewmodel.dotsOf
import app.notekea.graph.presentation.viewmodel.matchesOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What the graph tab draws. */
class GraphReducersTest {
    private val matcher = FuzzyMatcher()

    @Test
    fun `notes with as many links are smaller on a farther ring`() {
        val paths = listOf(NEAR, FAR)

        val dots = dotsOf(
            NoteGraph(
                paths.map { GraphNode(it, 4) },
                emptyList()
            ),
            paths.associateWith { GraphPoint(0f, 0f) },
            mapOf(NEAR to 1, FAR to 2)
        )

        assertTrue(
            dots.first { it.path == FAR }.radius < dots.first { it.path == NEAR }.radius
        )
    }

    @Test
    fun `matches go best first, ignore accents and need a search`() {
        val paths = listOf(FAR, NEAR, CAFE)

        assertEquals(
            listOf(NEAR),
            matchesOf("are", paths, matcher)
        )

        assertEquals(
            listOf(CAFE),
            matchesOf("cafe", paths, matcher)
        )

        assertEquals(
            emptyList(),
            matchesOf(" ", paths, matcher)
        )
    }

    private companion object {
        val NEAR = RelativePath("Arepas.md")
        val FAR = RelativePath("Menu.md")
        val CAFE = RelativePath("Café.md")
    }
}
