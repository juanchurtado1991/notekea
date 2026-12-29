package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.RouteReply
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.turn.loopTurn
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The last look before a change to every note a condition picks out: each note chosen, and each beside them in their
 * folders, is read alone and marked; a choice the marks do not agree with is held once, with the notes that meet it.
 */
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

    // The model tags [tagged] once, then proposes, and again when told; each note meets the request when it owes.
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
        toolsets = Toolsets(
            mapOf(
                WorkKind.ORGANIZE to listOf(ChangeTools.addTag, AskUserTool(), ProposeTool())
            )
        ),
        frames = FrameSource { _, _, _, _, _, _, _, _ -> every }
    )(
        TurnTask("tag the clients who owe me money with #owes"),
        VAULT,
        notes,
        ActionContext(
            "2026-12-04",
            notes = clients.map { it.bare() }
        ),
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

    // The E4B's blind pool, seed 12, 2026-12-04: of its wrong changes, the most were tags that left out notes meeting
    // the request or added others.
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

        assertEquals(
            listOf(true, ""),
            listOf(endOf() is AgentStep.Proposed, held())
        )
    }

    // Suite3 31, batch 18w: the Vendor call's date is in its frontmatter alone, and shown its text, it was no meeting
    // of October.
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

    private companion object {
        const val HELD = "(Not proposed"
        const val MEETS = "A request made to a notes app changes every note"
        val ROUTE = RouteReply.of("organize")
        const val PROPOSE = """{"tool":"propose","summary":"Done."}"""
        const val OWES = "Invoice 14 of November: owes 300."
        const val PAID = "Invoice 9 of October: paid in full."
    }
}
