package app.notekea.feature.chat.domain.tools

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.FakeActionRunner
import app.notekea.feature.chat.domain.actions.FoundNotes
import app.notekea.feature.chat.domain.actions.FoundRow
import app.notekea.feature.chat.domain.tools.lookup.ReadTool
import app.notekea.feature.chat.domain.tools.reading.LinksTool
import app.notekea.feature.chat.domain.tools.reading.ListTool
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class LoopSkillsTest {
    private val runner = FakeActionRunner()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)

    private val arepas = RelativePath("Recipes/Arepas.md")
    private val lease = RelativePath("Home/Lease.md")

    private val table = FoundNotes(listOf("Note"), listOf(FoundRow(arepas)))

    private fun contextOf(scope: Set<RelativePath>? = null) = ToolContext(
        VAULT,
        listOf(entry(arepas.value), entry(lease.value)),
        TurnTask("which notes have no tag?"),
        null,
        scope = scope
    )

    private fun callOf(vararg arguments: Pair<String, String>) = ToolCall("", arguments.toMap())

    @Test
    fun `list with the tag none and links with no note ask the app's own lists, and their tables are kept`() = runTest {
        runner.found = table
        val context = contextOf()

        ListTool(actionRunner = runner).run(callOf(ListTool.TAG to ListTool.NO_TAG), context)

        LinksTool(
            noteTextCache = cache,
            linkFinder = JetBrainsMarkdownLinkFinder(),
            actionRunner = runner
        ).run(callOf(), context)

        assertEquals(
            listOf<Any>(listOf(ActionKind.LIST_UNTAGGED, ActionKind.LIST_BROKEN_LINKS), listOf(table, table)),
            listOf(runner.asked.map { it.kind }, context.tables)
        )
    }

    @Test
    fun `a question of one note looks only in it, and reads no other note`() = runTest {
        store.texts[lease] = "End it with two months' notice."
        val context = contextOf(setOf(arepas))

        val read = ReadTool(noteTextCache = cache).run(callOf(ReadTool.NOTE to "Lease"), context)

        assertEquals(
            listOf<Any>(
                listOf(arepas),
                "read \"Lease\": not in the note or the folder this question is asked of; answer from those only."
            ),
            listOf(context.looked.map { it.file.path }, read.forModel)
        )
    }
}
