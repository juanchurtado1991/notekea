package app.notekea.chat.domain.loop

import app.notekea.chat.domain.loop.frame.FrameSource
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.steps.Toolsets
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.tool.work.AnswerTool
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
    private val open = RelativePath(value = "Home/Budget.md")
    private val written = RelativePath(value = "Recipes/Arepas de queso.md")
    private val cited = RelativePath(value = "Work/Plan.md")
    private val notes =
        listOf(entry(path = open.value), entry(path = written.value), entry(path = cited.value))

    @Test
    fun `the open note comes first, then the last answer's, found by path or by a new note's title`() {
        val context = ActionContext(
            today = "2026-12-08",
            lastNotes = listOf("Arepas de queso", "Work/Plan", "Home/Budget", "Gone")
        )

        assertEquals(
            expected = listOf(open, written, cited),
            actual = TurnSetup.nearOf(openNote = open, context = context, notes = notes)
        )
    }

    @Test
    fun `a turn's frame is shown the notes near it`() = runTest {
        val engine = FakeLlmEngine()
        val cache = NoteTextCache(contentStore = FakeNoteContentStore())
        val shown = mutableListOf<List<RelativePath>>()

        engine.reply = { messages ->
            val asked = messages.first().text

            if (asked.startsWith(prefix = "You say how a request")) {
                """{"work":"ask","skill":"none"}"""
            } else {
                "Done."
            }
        }

        val turn = loopTurn(
            engine = engine,
            cache = cache,
            toolsets = Toolsets(byKind = mapOf(WorkKind.ASK to listOf(AnswerTool()))),
            frames = FrameSource { _, _, _, _, _, near, _ ->
                shown += near
                null
            }
        )

        turn(
            task = "ahora formatea esa nota",
            vaultPath = VAULT,
            notes = notes,
            context = ActionContext(today = "2026-12-08", lastNotes = listOf("Arepas de queso")),
            openNote = null
        ).toList()

        assertEquals(expected = listOf(listOf(written)), actual = shown)
    }
}
