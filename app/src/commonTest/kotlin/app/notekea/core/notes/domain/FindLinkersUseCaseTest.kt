package app.notekea.core.notes.domain

import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.links.FindLinkersUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FindLinkersUseCaseTest {
    private val store = FakeNoteContentStore()

    private val findLinkers = FindLinkersUseCase(
        noteTextCache = NoteTextCache(contentStore = store),
        linkFinder = JetBrainsMarkdownLinkFinder()
    )

    @Test
    fun `the notes that embed or link a chart are found, not those naming another`() = runTest {
        store.texts[RelativePath(value = "Shop.md")] = "The flow:\n\n![[Orders.canvas]]\n"
        store.texts[RelativePath(value = "Plan.md")] = "See [[Plans/Orders.canvas]] first."
        store.texts[RelativePath(value = "Other.md")] = "![[Stock.canvas]] and Orders in words."
        val notes = listOf("Shop.md", "Plan.md", "Other.md").map { entry(path = it) }

        val linkers = findLinkers(
            vaultPath = VAULT,
            notes = notes,
            attachments = listOf(
                RelativePath(value = "Plans/Orders.canvas"),
                RelativePath(value = "Stock.canvas")
            ),
            targets = setOf(RelativePath(value = "Plans/Orders.canvas"))
        )

        assertEquals(
            expected = mapOf(
                RelativePath(value = "Plans/Orders.canvas") to
                    listOf(RelativePath(value = "Plan.md"), RelativePath(value = "Shop.md"))
            ),
            actual = linkers
        )
    }
}
