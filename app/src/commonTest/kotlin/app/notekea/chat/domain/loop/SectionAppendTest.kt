package app.notekea.chat.domain.loop

import app.notekea.chat.domain.agent.AgentStep
import app.notekea.chat.domain.loop.route.AskedChange
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.steps.Toolsets
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.tool.change.AppendTool
import app.notekea.chat.domain.tool.change.ProposeTool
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
 * Held-out 20 (2026-12-17): a meeting note made from the template, then "agenda: go over the inspector panel", appended
 * with no heading, landed at the note's end under Decisions.
 */
class SectionAppendTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(contentStore = store)
    private val meeting = RelativePath(value = "Meetings/Inspector sync.md")

    private val runTurn = loopTurn(
        engine = engine,
        cache = cache,
        toolsets = Toolsets(
            byKind = mapOf(
                WorkKind.ORGANIZE to listOf(
                    AppendTool(noteTextCache = cache),
                    AnswerTool(),
                    ProposeTool()
                )
            )
        )
    )

    @Test
    fun `text the words say is for a section of the note is put under its heading`() = runTest {
        store.texts[meeting] = "# Inspector sync\n\n## Agenda\n- \n\n## Decisions\n- \n"
        val calls = ArrayDeque(elements = listOf(APPEND, PROPOSE))

        engine.reply = { messages ->
            val prompt = messages.first().text

            when {
                ReadingReply.ASKED in prompt -> ReadingReply.of(AskedChange.ADD_TEXT)
                prompt.startsWith(prefix = ROUTER) -> """{"work":"organize","skill":"none"}"""
                prompt.startsWith(prefix = CALLS) -> calls.removeFirstOrNull() ?: PROPOSE
                else -> "Done."
            }
        }

        val last = runTurn(
            task = "agenda: go over the inspector panel",
            vaultPath = VAULT,
            notes = listOf(entry(path = meeting.value)),
            context = ActionContext(
                today = "2026-12-17",
                notes = listOf("Meetings/Inspector sync")
            ),
            openNote = meeting
        )
            .toList()
            .last()

        assertEquals(
            expected = listOf<String?>("## Agenda\ngo over the inspector panel"),
            actual = (last as AgentStep.Proposed).steps.map { it.text }
        )
    }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
        const val ROUTER = "You say how a request"
        const val APPEND = """{"tool":"append","note":"Meetings/Inspector sync",""" +
            """"text":"go over the inspector panel"}"""
        const val PROPOSE = """{"tool":"propose","summary":"The changes."}"""
    }
}
