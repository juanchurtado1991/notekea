package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.frame.FrameCount
import app.notekea.feature.chat.domain.frame.FrameSource
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.tools.change.ChangeTools
import app.notekea.feature.chat.domain.tools.change.ProposeTool
import app.notekea.feature.chat.domain.tools.work.AskUserTool
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.turn.RouteReply
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.turn.loopTurn
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class ConditionMembersTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)

    private val clients = listOf("Ana", "Ben", "Cy").map { RelativePath("Clients/$it.md") }

    private val every = TaskFrame(
        emptyList(),
        FrameCount.EVERY,
        emptyList(),
        "the clients who owe"
    )

    private fun script(tagged: String) {
        val calls = ArrayDeque(listOf(tagged, PROPOSE))

        engine.reply = { messages ->
            val asked = messages.first().text
            val shown = messages.last().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> ROUTE
                asked == OneOrMore.INSTRUCTIONS -> """{"shown":"clients","number":"more"}"""
                asked.startsWith(MEETS) && OWES in shown -> """{"meets":"yes"}"""
                asked.startsWith(MEETS) -> """{"meets":"no"}"""
                asked.startsWith(LOOP_PROMPT) && HELD in shown -> PROPOSE
                asked.startsWith(LOOP_PROMPT) -> calls.removeFirstOrNull() ?: PROPOSE
                else -> "Done."
            }
        }
    }

    private suspend fun endOf(notes: List<NoteEntry> = clients.map { entry(it.value) }): AgentStep = loopTurn(
        engine = engine,
        cache = cache,
        toolsets = Toolsets(mapOf(WorkKind.ORGANIZE to listOf(ChangeTools.addTag, AskUserTool(), ProposeTool()))),
        frames = FrameSource { _, _, _, _, _, _, _, _ -> every }
    )(
        TurnTask("tag the clients who owe me money with #owes"),
        VAULT,
        notes,
        ActionContext("2026-12-04", notes = clients.map { it.bare() }),
        null
    ).toList().last()

    private fun held(): String = engine
        .generated
        .map { it.last().text }
        .lastOrNull { text ->
            HELD in text
        }?.let { shown ->
            HELD + shown.substringAfter(delimiter = HELD).substringBefore(")") + ")"
        }.orEmpty()

    @Test
    fun `a tag left off a note that meets the request, and put on one that does not, is held with those that do`() =
        runTest {
            store.texts.putAll(clients.zip(listOf(OWES, PAID, OWES)).toMap())

            script("""{"tool":"add_tag","notes":["Clients/Ana","Clients/Ben"],"tag":"owes"}""")

            assertEquals(
                listOf(
                    true,
                    "(Not proposed: read one by one, the notes that meet the request are Clients/Ana; Clients/Cy. " +
                        "Not Clients/Ben: they do not. Make the change to those, each of them, then propose.)"
                ),
                listOf(endOf() is AgentStep.Proposed, held())
            )
        }

    @Test
    fun `a tag on just the notes that meet the request is proposed at once`() = runTest {
        store.texts.putAll(clients.zip(listOf(OWES, PAID, OWES)).toMap())

        script("""{"tool":"add_tag","notes":["Clients/Ana","Clients/Cy"],"tag":"owes"}""")

        assertEquals(listOf(true, ""), listOf(endOf() is AgentStep.Proposed, held()))
    }

    @Test
    fun `a note whose properties alone meet the request is marked by them`() = runTest {
        store.texts.putAll(clients.zip(listOf(OWES, PAID, PAID)).toMap())
        val owing = NoteMetadata.NONE.copy(properties = listOf(NoteProperty("invoice", PropertyValue.Text(OWES))))
        script("""{"tool":"add_tag","notes":["Clients/Ana"],"tag":"owes"}""")

        endOf(clients.map { entry(it.value, metadata = if (it == clients.last()) owing else NoteMetadata.NONE) })

        assertEquals(
            "(Not proposed: read one by one, the notes that meet the request are Clients/Ana; Clients/Cy. " +
                "Make the change to those, each of them, then propose.)",
            held()
        )
    }

    @Test
    fun `a request of one note is asked about, and no note of its folder is read for it`() = runTest {
        script("""{"tool":"add_tag","notes":["Clients/Ana","Clients/Ben"],"tag":"owes"}""")
        val scripted = engine.reply

        engine.reply = { messages ->
            val isNumber = messages.first().text == OneOrMore.INSTRUCTIONS
            if (isNumber) """{"shown":"klienta","number":"one"}""" else scripted(messages)
        }

        val asked = (endOf() as? AgentStep.Asked)?.options
        val reads = engine.generated.count { it.first().text.startsWith(MEETS) }
        assertEquals(listOf("Clients/Ana", "Clients/Ben") to 0, asked to reads)
    }

    @Test
    fun `a card of more notes than can be read one by one says so`() = runTest {
        val many = List(30) { RelativePath("Clients/Client $it.md") }
        val leftOut = listOf(many, many.take(4)).map { notes ->
            script("""{"tool":"add_tag","notes":["Clients/Client 1","Clients/Client 2"],"tag":"owes"}""")
            (endOf(notes.map { entry(it.value) }) as AgentStep.Proposed).leftOut
        }

        val reads = engine.generated.count { it.first().text.startsWith(MEETS) }
        assertEquals(listOf(true, false), leftOut.map { ActionProblem.NotesUnreviewed in it })
        assertEquals(4, reads)
    }

    private companion object {
        const val HELD = "(Not proposed"
        const val MEETS = "A request made to a notes app changes every note"
        val ROUTE = RouteReply.of("organize")
        const val PROPOSE = """{"tool":"propose","summary":"Done."}"""
        const val OWES = "Invoice 14 of November: owes 300."
        const val PAID = "Invoice 9 of October: paid in full."
    }
}
