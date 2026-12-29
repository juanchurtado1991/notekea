package app.notekea.chat.domain.turn

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.frame.FrameInputs
import app.notekea.chat.domain.frame.FramePrompts
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.TaskFramer
import app.notekea.chat.domain.guards.MarkQuestion
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVaultSettingsReader
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** An item added to a note of several lists: which one is asked, and the one clicked is where the card puts it. */
class PlaceTurnTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val party = entry("Doma/Oslava.md")

    // The end of a turn on [task] that adds an item to [note], the vault's only one, with neither list marked.
    private suspend fun endOf(
        task: TurnTask,
        note: NoteEntry = party,
        settings: VaultSettingsReader? = null
    ): AgentStep {
        store.texts[note.file.path] = BODY

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked == FramePrompts.COUNT -> """{"count":"one","words":"oslava","which":"","thing":"note"}"""
                asked == MarkQuestion.Things.PLACES.instructions -> """{"1":"no","2":"no"}"""
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("organize")
                asked.startsWith(LOOP_PROMPT) && "append: added" in messages.last().text -> PROPOSE
                else -> """{"tool":"append","note":"${note.file.path.bare()}","text":"- limonáda"}"""
            }
        }

        val framer = TaskFramer(engine, GhostModelJson())

        val frames = FrameSource { said, _, notes, memory, isChange, near, _, today ->
            val inputs = FrameInputs(said, emptyList(), near, memory, isChange, today, near)
            FrameInputs.frameOf(framer, inputs, notes) { mapOf(note.file.path to BODY) }
        }

        val tools = Toolsets(mapOf(WorkKind.ORGANIZE to listOf(ChangeTools.append, ProposeTool())))
        val turn = loopTurn(engine, NoteTextCache(store), tools, frames, vaultSettings = settings)
        return turn(task, VAULT, listOf(note), ActionContext("2026-11-17"), null).toList().last()
    }

    @Test
    fun `an item for one of two lists asks which, and goes under the one clicked`() = runTest {
        val task = TurnTask("přidej do poznámky Oslava limonádu")
        val asked = endOf(task) as AgentStep.Asked
        val (option, chosen) = asked.choices.entries.last()
        val card = endOf(task.answered(asked.question, option, asked.options, chosen)) as AgentStep.Proposed
        val step = card.steps.single()

        assertEquals(
            listOf(listOf("Jídlo", "Pití"), "## Pití\n- limonáda", mapOf(party.file.path to listOf("Oslava › Pití"))),
            listOf(asked.options, step.text, step.places)
        )
    }

    @Test
    fun `an item for today's note, as the vault's settings name it, is not asked about`() = runTest {
        val today = entry("Deník/17.11.2026.md")
        val settings = FakeVaultSettingsReader(dailyNotes = DailyNoteSettings("Deník", "DD.MM.YYYY", null))
        val task = TurnTask("zapiš do 17.11.2026 limonádu")

        assertEquals(
            listOf(true, false),
            listOf(settings, null).map { endOf(task, today, it) is AgentStep.Proposed }
        )
    }

    private companion object {
        const val BODY = "# Oslava\n\n## Jídlo\n- chléb\n- sýr\n\n## Pití\n- voda"
        const val PROPOSE = """{"tool":"propose","summary":"Limonáda přidána."}"""
    }
}
