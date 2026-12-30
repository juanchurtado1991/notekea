package app.notekea.feature.graph.domain

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest

class BuildNoteGraphUseCaseTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = FakeNoteContentStore()

    @Test
    fun `each pair of linked notes is one edge, and each note counts its links`() = runTest(dispatcher) {
        store.texts[AREPAS] = "[[Soup]] and [[Soup]] again, [[Arepas]] itself, and [[Nowhere]]."
        store.texts[SOUP] = "Back to [[Arepas]]."
        store.texts[LONE] = "No links."

        val build = BuildNoteGraphUseCase(
            NoteTextCache(store),
            JetBrainsMarkdownLinkFinder(),
            FakeAppDispatchers(dispatcher)
        )

        val graph = build(VAULT, listOf(AREPAS, SOUP, LONE).map { entry(it.value) })

        assertEquals(listOf(GraphEdge.between(AREPAS, SOUP)), graph.edges)

        assertEquals(listOf(1, 1, 0), graph.nodes.map { it.links })
    }

    private companion object {
        val AREPAS = RelativePath("Recipes/Arepas.md")
        val SOUP = RelativePath("Soup.md")
        val LONE = RelativePath("Lone.md")
    }
}
