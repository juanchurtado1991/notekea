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
                emptyList(),
                mapOf(
                    RelativePath(value = WELCOME) to "Cook [[Arepas]].",
                    RelativePath(value = JOURNAL) to "Ate [[Arepas]] again."
                )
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
