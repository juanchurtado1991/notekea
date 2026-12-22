package app.notekea.chat.domain.finish

import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteSections
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.OutlineFinder
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.ChunkNoteUseCase
import app.notekea.core.notes.domain.index.FindRelatedNotesUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Only links between notes the index can compare are judged by their meaning. */
class RelatedLinkCheckTest {
    private val store = FakeNoteContentStore()

    private val check = RelatedLinkCheck(
        FindRelatedNotesUseCase(
            ChunkNoteUseCase(NoteSections(OutlineFinder())),
            FakeTextEmbedder(),
            FakeVectorIndex(),
            store,
            JetBrainsMarkdownLinkFinder()
        ),
        NoteTextCache(store)
    )

    @Test
    fun `a link to a chart or to a note made in the same plan stays, one to an unrelated note does not`() = runTest {
        val home = RelativePath("Home.md")
        store.texts[home] = "# Home\n\nTomatoes and basil."

        val vault = ProposalVault(VAULT, listOf(entry("Home.md"), entry("RAM.md")), null)

        assertEquals(
            listOf(true, true, false),
            listOf("Charts/Recipe.canvas", "Summary.md", "RAM.md").map {
                check.isRelated(vault, home, RelativePath(it))
            }
        )
    }
}
