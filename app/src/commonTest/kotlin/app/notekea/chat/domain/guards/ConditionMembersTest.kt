package app.notekea.chat.domain.guards

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.work.AnswerTool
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
import app.notekea.core.notes.domain.FakeWordForms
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
                asked.startsWith(MEETS) && OWES in shown -> """{"meets":"yes"}"""
                asked.startsWith(MEETS) -> """{"meets":"no"}"""
                asked.startsWith(LOOP_PROMPT) && HELD in shown -> PROPOSE
                asked.startsWith(LOOP_PROMPT) -> calls.removeFirstOrNull() ?: PROPOSE
                else -> "Done."
            }
        }
    }

    private suspend fun endOf(): AgentStep = loopTurn(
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
        clients.map { entry(it.value) },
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

    private val meetings = listOf("Kickoff", "Design review", "Budget", "1-1 Ana").map { name ->
        RelativePath("Meetings/$name.md")
    }

    // The model reads [reads], answers, and reads and answers again when told; a meeting of October meets the request.
    private suspend fun heldAnswering(
        vararg reads: String,
        answer: String = ANSWER,
        notes: List<NoteEntry> = meetings.map { entry(it.value) },
        held: String = ANSWER_HELD,
        isReadWhenTold: Boolean = true,
        until: String = ")",
        frame: TaskFrame = october
    ): String {
        val budget = if (notes.any { it.metadata.properties.isNotEmpty() }) KITCHEN else OCTOBER
        val texts = listOf(OCTOBER, OCTOBER, budget, "Ana wants focused time.")
        store.texts.putAll(meetings.zip(texts).toMap())

        val read = reads.map { readOf(it) }
        val told = if (isReadWhenTold) listOf(readOf("Budget")) else emptyList()
        val calls = ArrayDeque(read + answer + told + answer)

        engine.reply = { messages ->
            val asked = messages.first().text
            val shown = messages.last().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> ROUTE
                asked.startsWith(MEETS) && isOctober(shown) -> """{"meets":"yes"}"""
                asked.startsWith(MEETS) -> """{"meets":"no"}"""
                asked.startsWith(LOOP_PROMPT) -> calls.removeFirstOrNull() ?: answer
                else -> "Done."
            }
        }

        loopTurn(
            engine = engine,
            cache = cache,
            toolsets = Toolsets(
                mapOf(
                    WorkKind.ORGANIZE to listOf(
                        ReadTool(cache, FakeWordForms()),
                        AnswerTool(),
                        ProposeTool()
                    )
                )
            ),
            frames = FrameSource { _, _, _, _, _, _, _, _ -> frame }
        )(
            TurnTask("what was decided in the October meetings?"),
            VAULT,
            notes,
            ActionContext(
                "2026-12-12",
                notes = meetings.map { it.bare() }
            ),
            null
        ).toList()

        return engine
            .generated
            .map { it.last().text }
            .filter {
                held in it
            }.map { shown ->
                val said = shown
                    .substringAfter(delimiter = held)
                    .substringBefore(until)

                "$held$said)"
            }.distinct()
            .joinToString()
    }

    // Asked by the frame's words, the meetings of October are marked; asked the question, none is.
    private val october = every.copy(words = "the October meetings")

    // A note shown dated in October, in its text or in its properties.
    private fun isOctober(shown: String): Boolean =
        "$OCTOBER\n\n$CONDITION" in shown || "$DATED\n$KITCHEN\n\n$CONDITION" in shown

    private fun readOf(name: String): String = """{"tool":"read","note":"Meetings/$name"}"""

    // Batch 13, 2026-12-12: "the decisions of the October meetings" answered from the meetings that write "decisions",
    // the Budget meeting never read.
    @Test
    fun `an answer about every note leaving one unread that meets it is held, naming that one`() = runTest {
        assertEquals(
            "(Not done: the task is about every note that meets the request, and Meetings/Budget " +
                "meets it too, unread. Read it, then answer from all of them.)",
            heldAnswering("Kickoff", "Design review")
        )
    }

    // Suite3 9, 2026-12-13: the Design review and the retro were read, and the answer named only the kickoff and the
    // budget meeting.
    @Test
    fun `an answer about every note leaving out one it read that meets it is held, naming that one`() = runTest {
        assertEquals(
            "(Not done: the task is about every note that meets the request. Read and left out of " +
                "the answer: Meetings/Design review. Unread, they meet it too: Meetings/Budget; read them. " +
                "Answer from all of them, each named.)",
            heldAnswering("Kickoff", "Design review", answer = KICKOFF_ONLY)
        )
    }

    // Suite3 9, batch 19c: held, the Retro October was read and marked, and left out of the next answer again.
    @Test
    fun `a note that meets the request left out again is named once more, alone`() = runTest {
        assertEquals(
            "(Not done: Meetings/Budget; Meetings/Design review meet the request too, read above, and " +
                "are still not in the answer. Answer from them as well: what each writes of what the task asks.)",
            heldAnswering(
                "Kickoff",
                "Design review",
                answer = KICKOFF_ONLY,
                held = "(Not done: Meetings/"
            )
        )
    }

    // Held-out 11, batches 20k and 20m: told the Vendor call met the request, unread, the 12B answered again
    // without reading it, twice. The code reads it and gives it.
    @Test
    fun `a note that meets the request and is still unread is named once more, and given read`() = runTest {
        val held = heldAnswering(
            "Kickoff",
            "Design review",
            held = "(Not done: Meetings/Budget meets",
            isReadWhenTold = false,
            until = "\u0000"
        )

        val told = "(Not done: Meetings/Budget meets the request too, read below, and is still not in the " +
            "answer. Answer from it as well: what each writes of what the task asks.)"

        val given = "\n\nMeetings/Budget:\n$OCTOBER"

        assertEquals(
            listOf(true, true),
            listOf(held.startsWith(told), given in held)
        )
    }

    // The second fresh batch, 2026-12-16: the frame kept the condition apart from the noun, every note was asked by the
    // noun alone, and one that does not meet the condition was put in the answer.
    @Test
    fun `a condition the frame keeps apart from its words is asked with them`() = runTest {
        val held = heldAnswering(
            "Kickoff",
            "Design review",
            frame = every.copy(words = "the October", which = "meetings")
        )

        assertEquals(
            "(Not done: the task is about every note that meets the request, and Meetings/Budget " +
                "meets it too, unread. Read it, then answer from all of them.)",
            held
        )
    }

    // Suite3 31, batch 18w: the Vendor call's date is in its frontmatter alone, and shown its text, it was no meeting
    // of October.
    @Test
    fun `a note whose properties alone meet the request is marked by them`() = runTest {
        val dated = NoteMetadata.NONE.copy(
            properties = listOf(
                NoteProperty(
                    "date",
                    PropertyValue.Text("2026-10-24")
                )
            )
        )

        val notes = meetings.map { path ->
            val isBudget = path.bare() == "Meetings/Budget"

            entry(
                path.value,
                metadata = if (isBudget) dated else NoteMetadata.NONE
            )
        }

        assertEquals(
            "(Not done: the task is about every note that meets the request, and Meetings/Budget " +
                "meets it too, unread. Read it, then answer from all of them.)",
            heldAnswering("Kickoff", "Design review", notes = notes)
        )
    }

    @Test
    fun `an answer about every note is not held when one note alone of its folder was read`() = runTest {
        val held = heldAnswering("Kickoff", answer = KICKOFF_ONLY)
        assertEquals("", held)
    }

    @Test
    fun `a note the code reads for the answer is among what the final answer is written from`() = runTest {
        heldAnswering("Kickoff", "Design review", isReadWhenTold = false)

        val answered = engine
            .generated
            .last { messages ->
                listOf(LOOP_PROMPT, ROUTER_PROMPT, MEETS).none { messages.first().text.startsWith(it) }
            }.joinToString { it.text }

        assertEquals(true, "Meetings/Budget:\n$OCTOBER" in answered)
    }

    // A value written in a note the code had read for the model was refused as one nothing read writes.
    @Test
    fun `a note the code reads for the answer is held with its text`() = runTest {
        store.texts.putAll(clients.zip(listOf(PAID, PAID, OWES)).toMap())
        engine.reply = { """{"meets":"yes"}""" }

        val members = ConditionMembers(engine, GhostModelJson(), VaultGuide(cache))
        val notes = clients.map { entry(it.value) }
        val state = RulesOfApp.stateOf("which clients owe?", listOf(AnswerTool()), notes, every)
        val answer = ToolCall(AnswerTool.NAME, mapOf(AnswerTool.TEXT to "Ana and Ben."))

        clients.take(2).forEach { state.turn.reads.add(it) }
        repeat(2) { members.heldOf(answer, state) }

        assertEquals(listOf("", "", OWES), state.turn.reads.texts)
    }

    private companion object {
        const val ANSWER = """{"tool":"answer","text":"Kickoff: the launch is in November. Design review: none."}"""

        const val KICKOFF_ONLY = """{"tool":"answer","text":"Kickoff: the launch is in November."}"""
        const val CONDITION = "Request: the October meetings"
        const val ANSWER_HELD = "(Not done: the task is about every note"
        const val OCTOBER = "date: 2026-10-21. A meeting of October."
        const val DATED = "date: 2026-10-24"
        const val KITCHEN = "The kitchen waits until spring."
        const val HELD = "(Not proposed"
        const val MEETS = "A request made to a notes app changes every note"
        val ROUTE = RouteReply.of("organize")
        const val PROPOSE = """{"tool":"propose","summary":"Done."}"""
        const val OWES = "Invoice 14 of November: owes 300."
        const val PAID = "Invoice 9 of October: paid in full."
    }
}
