package app.notekea.chat.domain.tools

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.actions.FoundNotes
import app.notekea.chat.domain.actions.FoundRow
import app.notekea.chat.domain.tools.reading.LinksTool
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The broken links of a chat asked about some notes alone. */
class LinksToolScopeTest {
    private val soup = RelativePath("Recipes/Soup.md")
    private val lease = RelativePath("Home/Lease.md")

    // A chat on one folder said every link out of it was broken: only that folder's notes were looked in.
    @Test
    fun `the whole vault says what is broken, and the scope whose links are told`() = runTest {
        val notes = listOf(soup, lease).map { entry(it.value) }

        val runner = FakeActionRunner().apply {
            found = FoundNotes(
                rows = listOf(
                    FoundRow(soup, listOf("Tacos")),
                    FoundRow(lease, listOf("Deposit"))
                )
            )
        }

        val links = LinksTool(
            NoteTextCache(FakeNoteContentStore()),
            JetBrainsMarkdownLinkFinder(),
            runner
        )

        val context = ToolContext(
            VAULT,
            notes,
            TurnTask("which links are broken?"),
            null,
            scope = setOf(soup)
        )

        val said = links.run(ToolCall(links.name, emptyMap()), context).forModel

        assertEquals(listOf(notes), runner.searched.toList())
        assertEquals("list_broken_links :\n- \"Recipes/Soup\" Tacos", said)
    }
}
