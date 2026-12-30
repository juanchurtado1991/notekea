package app.notekea.feature.chat.domain.tools.reading

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.actions.FakeActionRunner
import app.notekea.feature.chat.domain.actions.FoundNotes
import app.notekea.feature.chat.domain.actions.FoundRow
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class LinksToolScopeTest {
    private val soup = RelativePath("Recipes/Soup.md")
    private val lease = RelativePath("Home/Lease.md")

    @Test
    fun `the whole vault says what is broken, and the scope whose links are told`() = runTest {
        val notes = listOf(soup, lease).map { entry(it.value) }

        val runner = FakeActionRunner().apply {
            found = FoundNotes(rows = listOf(FoundRow(soup, listOf("Tacos")), FoundRow(lease, listOf("Deposit"))))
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
        assertEquals("list_broken_links:\n- \"Recipes/Soup\" Tacos", said)
    }
}
