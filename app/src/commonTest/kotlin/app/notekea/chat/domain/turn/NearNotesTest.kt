package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * "Ahora formatea esa nota" right after a recipe was written (dogfood 2026-12-07): the notes the last answer worked on
 * are shown to the frame beside the open one, so "that note" can be the one just written.
 */
class NearNotesTest {
    private val open = RelativePath("Home/Budget.md")
    private val written = RelativePath("Recipes/Arepas de queso.md")
    private val cited = RelativePath("Work/Plan.md")
    private val notes = listOf(entry(open.value), entry(written.value), entry(cited.value))

    @Test
    fun `the open note comes first, then the last answer's, found by path or by a new note's title`() {
        val context = ActionContext(
            "2026-12-08",
            lastNotes = listOf("Arepas de queso", "Work/Plan", "Home/Budget", "Gone")
        )

        assertEquals(
            listOf(open, written, cited),
            TurnSetup.nearOf(openNote = open, context = context, notes = notes)
        )
    }

    @Test
    fun `a turn's frame is shown the notes near it`() = runTest {
        val engine = FakeLlmEngine()
        val cache = NoteTextCache(FakeNoteContentStore())
        val shown = mutableListOf<List<RelativePath>>()

        engine.reply = { messages ->
            val asked = messages.first().text

            if (asked.startsWith("You say how a request")) {
                """{"work":"ask","skill":"none"}"""
            } else {
                "Done."
            }
        }

        val turn = loopTurn(
            engine,
            cache,
            Toolsets(mapOf(WorkKind.ASK to listOf(AnswerTool()))),
            FrameSource { _, _, _, _, _, near, _ ->
                shown += near
                null
            }
        )

        turn(
            "ahora formatea esa nota",
            VAULT,
            notes,
            ActionContext("2026-12-08", lastNotes = listOf("Arepas de queso")),
            null
        ).toList()

        assertEquals(listOf(listOf(written)), shown)
    }
}
