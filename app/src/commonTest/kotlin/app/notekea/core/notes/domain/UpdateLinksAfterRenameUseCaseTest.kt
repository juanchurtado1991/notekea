package app.notekea.core.notes.domain

import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.LinkUpdateResult
import app.notekea.core.notes.domain.links.PlanLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.UpdateLinksAfterRenameUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UpdateLinksAfterRenameUseCaseTest {
    private val store = FakeNoteContentStore()
    private val updateLinksAfterRename = UpdateLinksAfterRenameUseCase(
        PlanLinkUpdatesUseCase(
            store,
            JetBrainsMarkdownLinkFinder()
        ),
        ApplyLinkUpdatesUseCase(store)
    )

    @Test
    fun `the notes that link to the renamed entry are rewritten and counted`() = runTest {
        store.texts[RelativePath(WELCOME)] = "Cook [[Arepas]]."
        store.texts[RelativePath(JOURNAL)] = "Ate [[Arepas]] again."

        val result = rename()

        assertEquals(
            LinkUpdateResult(
                listOf(RelativePath(WELCOME), RelativePath(JOURNAL)),
                emptyList()
            ),
            result
        )

        assertEquals(
            listOf("Cook [[Arepas reina]].", "Ate [[Arepas reina]] again."),
            listOf(WELCOME, JOURNAL).map { store.texts.getValue(RelativePath(it)) }
        )
    }

    @Test
    fun `nothing is reported when no note links to the renamed entry`() = runTest {
        store.texts[RelativePath(WELCOME)] = "No links here."
        store.texts[RelativePath(JOURNAL)] = "Nor here."

        assertNull(rename())

        assertEquals(
            "No links here.",
            store.texts.getValue(RelativePath(WELCOME))
        )
    }

    @Test
    fun `a note that could not be read is counted as left, one that is gone is not`() = runTest {
        store.texts[RelativePath(WELCOME)] = "Cook [[Arepas]]."
        store.unreadable += RelativePath(JOURNAL)
        val withUnread = rename()
        store.unreadable.clear()

        assertEquals(
            listOf(LinkUpdateResult(listOf(RelativePath(WELCOME)), listOf(RelativePath(JOURNAL))), null),
            listOf(withUnread, rename())
        )
    }

    @Test
    fun `a link typed with its accent whole follows a note whose name on disk has it apart`() = runTest {
        val note = RelativePath("Cafe\u0301.md")
        val journal = RelativePath(JOURNAL)
        store.texts[note] = ""
        store.texts[journal] = "Had [[Caf\u00E9]] and [more](../Caf%C3%A9.md)."

        updateLinksAfterRename(
            VAULT,
            setOf(note, journal),
            emptySet(),
            note,
            RelativePath("Tea.md")
        )

        assertEquals("Had [[Tea]] and [more](../Tea.md).", store.texts[journal])
    }

    private suspend fun rename(): LinkUpdateResult? = updateLinksAfterRename(
        VAULT,
        setOf(AREPAS, WELCOME, JOURNAL).map { RelativePath(it) }.toSet(),
        emptySet(),
        RelativePath(AREPAS),
        RelativePath(RENAMED)
    )

    companion object {
        private const val AREPAS = "Recipes/Arepas.md"
        private const val JOURNAL = "Journal/2026-10-20.md"
        private const val RENAMED = "Recipes/Arepas reina.md"
        private const val WELCOME = "Welcome.md"
    }
}
