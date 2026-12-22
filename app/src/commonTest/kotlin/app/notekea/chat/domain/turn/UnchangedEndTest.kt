package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.finish.TurnEnd
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A turn that added no change never says it made one. */
class UnchangedEndTest {
    private val engine = FakeLlmEngine()

    private val cache = NoteTextCache(
        FakeNoteContentStore()
    )

    private val runTurn = loopTurn(
        engine,
        cache,
        Toolsets(
            mapOf(
                WorkKind.ORGANIZE to listOf(
                    ChangeTools.setProperty,
                    ProposeTool()
                )
            )
        )
    )

    @Test
    fun `an empty proposal ends on an answer written knowing nothing was changed, not on its summary`() = runTest {
        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("organize")
                asked.startsWith(LOOP_PROMPT) -> PROPOSE
                else -> SAID
            }
        }

        val last = runTurn(
            TurnTask("lower the rating of Sapiens to 3"),
            VAULT,
            listOf(entry("Books/Sapiens.md")),
            ActionContext("2026-11-17", notes = listOf("Books/Sapiens")),
            null
        ).toList()
            .last()

        val written = engine.generated.last().joinToString("\n") { it.text }

        assertEquals(
            listOf(AgentStep.Finished(SAID), true),
            listOf(last, TurnEnd.NOTHING_CHANGED in written)
        )
    }

    private companion object {
        const val SAID = "I could not change the rating."
        const val PROPOSE = """{"tool":"propose","summary":"Lowered the rating of Sapiens to 3."}"""
    }
}
