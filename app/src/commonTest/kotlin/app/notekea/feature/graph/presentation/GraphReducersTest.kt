package app.notekea.feature.graph.presentation

import app.notekea.core.common.Point
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.match.FuzzyMatcher
import app.notekea.feature.graph.domain.GraphNode
import app.notekea.feature.graph.domain.NoteGraph
import app.notekea.feature.graph.presentation.viewmodel.dotsOf
import app.notekea.feature.graph.presentation.viewmodel.matchesOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GraphReducersTest {
    private val matcher = FuzzyMatcher()

    @Test
    fun `notes with as many links are smaller on a farther ring`() {
        val paths = listOf(NEAR, FAR)

        val dots = dotsOf(
            NoteGraph(paths.map { GraphNode(it, 4) }, emptyList()),
            paths.associateWith { Point(0f, 0f) },
            mapOf(NEAR to 1, FAR to 2)
        )

        assertTrue(dots.first { it.path == FAR }.radius < dots.first { it.path == NEAR }.radius)
    }

    @Test
    fun `matches go best first, ignore accents and need a search`() {
        val paths = listOf(FAR, NEAR, CAFE)

        assertEquals(listOf(NEAR), matchesOf("are", paths, matcher))

        assertEquals(listOf(CAFE), matchesOf("cafe", paths, matcher))

        assertEquals(emptyList(), matchesOf(" ", paths, matcher))
    }

    private companion object {
        val NEAR = RelativePath("Arepas.md")
        val FAR = RelativePath("Menu.md")
        val CAFE = RelativePath("Café.md")
    }
}
