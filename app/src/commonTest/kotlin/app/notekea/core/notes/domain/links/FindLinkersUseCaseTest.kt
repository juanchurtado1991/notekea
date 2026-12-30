package app.notekea.core.notes.domain.links

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.settings.FakeVaultSettingsReader
import app.notekea.core.notes.domain.text.NoteTextCache
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class FindLinkersUseCaseTest {
    private val store = FakeNoteContentStore()

    private val settings = FakeVaultSettingsReader()
    private val findLinkers = FindLinkersUseCase(
        NoteTextCache(store),
        JetBrainsMarkdownLinkFinder(),
        settings
    )

    @Test
    fun `the notes that embed or link a chart are found, not those naming another`() = runTest {
        store.texts[RelativePath("Shop.md")] = "The flow:\n\n![[Orders.canvas]]\n"
        store.texts[RelativePath("Plan.md")] = "See [[Plans/Orders.canvas]] first."
        store.texts[RelativePath("Other.md")] = "![[Stock.canvas]] and Orders in words."
        val notes = listOf("Shop.md", "Plan.md", "Other.md").map { entry(it) }

        val linkers = findLinkers(
            VAULT,
            notes,
            listOf(RelativePath("Plans/Orders.canvas"), RelativePath("Stock.canvas")),
            setOf(RelativePath("Plans/Orders.canvas"))
        )

        assertEquals(
            mapOf(
                RelativePath(value = "Plans/Orders.canvas") to
                    listOf(RelativePath("Plan.md"), RelativePath("Shop.md"))
            ),
            linkers
        )
    }

    @Test
    fun `of two charts of a name, a note uses the one in the vault's attachments folder`() = runTest {
        store.texts[RelativePath("Notes/Shop.md")] = "![[Orders.canvas]]"
        settings.attachmentFolder = "Files/Media"
        val charts = listOf("Orders.canvas", "Files/Media/Orders.canvas").map { RelativePath(it) }

        assertEquals(
            mapOf(charts.last() to listOf(RelativePath("Notes/Shop.md"))),
            findLinkers(VAULT, listOf(entry("Notes/Shop.md")), charts, charts.toSet())
        )
    }
}
