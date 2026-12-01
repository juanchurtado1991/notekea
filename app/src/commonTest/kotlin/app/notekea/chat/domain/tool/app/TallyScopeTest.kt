package app.notekea.chat.domain.tool.app

import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A tally with no note read yet checks its figures against the notes the question is asked of, not the whole vault
 * (the code review of 2026-12-01).
 */
class TallyScopeTest {
    private val home = RelativePath(value = "Home.md")
    private val trip = RelativePath(value = "Trip.md")

    private val store = FakeNoteContentStore().apply {
        texts[home] = "Plumber: 120"
        texts[trip] = "Lunch: 45"
    }

    private val tally = TallyTool(noteTextCache = NoteTextCache(contentStore = store))

    private suspend fun said(items: String): String = tally
        .run(
            call = ToolCall(
                name = TallyTool.NAME,
                arguments = mapOf("how" to "sum", "items" to items)
            ),
            context = ToolContext(
                vaultPath = VAULT,
                notes = listOf(home, trip).map { entry(path = it.value) },
                task = "how much did the house cost?",
                openNote = home,
                scope = setOf(home)
            )
        )
        .forModel
        .substringBefore(delimiter = ".")

    @Test
    fun `a figure written only outside the notes the question is asked of is refused`() = runTest {
        assertEquals(
            expected = listOf("tally sum of 1: 120\nCounted:\n- 120: Plumber: 120", "tally: not worked out"),
            actual = listOf(said(items = "120 | Plumber"), said(items = "45 | Lunch"))
        )
    }
}
