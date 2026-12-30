package app.notekea.feature.chat.domain.turn

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.frame.FrameSource
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class NearNotesTest {
    private val open = RelativePath("Home/Budget.md")
    private val written = RelativePath("Recipes/Arepas de queso.md")
    private val cited = RelativePath("Work/Plan.md")
    private val notes = listOf(entry(open.value), entry(written.value), entry(cited.value))

    @Test
    fun `the open note comes first, then the last answer's, found by path alone`() {
        val context = ActionContext(
            "2026-12-08",
            lastNotes = listOf("Recipes/Arepas de queso", "Work/Plan", "Home/Budget", "Plan", "Gone")
        )

        assertEquals(listOf(open, written, cited), TurnSetup.nearOf(openNote = open, context = context, notes = notes))
    }

    @Test
    fun `a turn's frame is shown the notes near it`() = runTest {
        val engine = FakeLlmEngine()
        val cache = NoteTextCache(FakeNoteContentStore())
        val shown = mutableListOf<List<RelativePath>>()

        engine.reply = { messages ->
            val asked = messages.first().text

            if (asked.startsWith(ROUTER_PROMPT)) {
                RouteReply.of("ask")
            } else {
                "Done."
            }
        }

        val turn = loopTurn(
            engine,
            cache,
            Toolsets(mapOf(WorkKind.ASK to listOf(AnswerTool()))),
            FrameSource { _, _, _, _, _, near, _, _ ->
                shown += near
                null
            }
        )

        turn(
            TurnTask("ahora formatea esa nota"),
            VAULT,
            notes,
            ActionContext("2026-12-08", lastNotes = listOf("Recipes/Arepas de queso")),
            null
        ).toList()

        assertEquals(listOf(listOf(written)), shown)
    }
}
