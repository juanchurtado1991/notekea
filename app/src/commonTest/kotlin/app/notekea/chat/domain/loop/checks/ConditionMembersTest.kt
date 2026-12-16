package app.notekea.chat.domain.loop.checks

import app.notekea.chat.domain.agent.AgentStep
import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.frame.FrameSource
import app.notekea.chat.domain.loop.frame.TaskFrame
import app.notekea.chat.domain.loop.loopTurn
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.steps.Toolsets
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.tool.change.ChangeTools
import app.notekea.chat.domain.tool.change.ProposeTool
import app.notekea.chat.domain.tool.lookup.ReadTool
import app.notekea.chat.domain.tool.work.AnswerTool
import app.notekea.chat.domain.tool.work.AskUserTool
import app.notekea.core.llm.domain.FakeLlmEngine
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
    private val cache = NoteTextCache(contentStore = store)

    private val clients = listOf("Ana", "Ben", "Cy").map { RelativePath(value = "Clients/$it.md") }

    private val every = TaskFrame(
        targets = emptyList(),
        count = FrameCount.EVERY,
        candidates = emptyList(),
        words = "the clients who owe"
    )

    // The model tags [tagged] once, then proposes, and again when told; each note meets the request when it owes.
    private fun script(tagged: String) {
        val calls = ArrayDeque(elements = listOf(tagged, PROPOSE))

        engine.reply = { messages ->
            val asked = messages.first().text
            val shown = messages.last().text

            when {
                asked.startsWith(prefix = "You say how a request") -> ROUTE
                asked.startsWith(prefix = MEETS) && OWES in shown -> """{"meets":"yes"}"""
                asked.startsWith(prefix = MEETS) -> """{"meets":"no"}"""
                asked.startsWith(prefix = CALLS) && HELD in shown -> PROPOSE
                asked.startsWith(prefix = CALLS) -> calls.removeFirstOrNull() ?: PROPOSE
                else -> "Done."
            }
        }
    }

    private suspend fun endOf(): AgentStep = loopTurn(
        engine = engine,
        cache = cache,
        toolsets = Toolsets(
            byKind = mapOf(
                WorkKind.ORGANIZE to listOf(ChangeTools.addTag, AskUserTool(), ProposeTool())
            )
        ),
        frames = FrameSource { _, _, _, _, _, _, _ -> every }
    )(
        task = "tag the clients who owe me money with #owes",
        vaultPath = VAULT,
        notes = clients.map { entry(path = it.value) },
        context = ActionContext(
            today = "2026-12-04",
            notes = clients.map { it.bare() }
        ),
        openNote = null
    ).toList().last()

    private fun held(): String = engine
        .generated
        .map { it.last().text }
        .lastOrNull { text ->
            HELD in text
        }
        ?.let { shown ->
            HELD + shown.substringAfter(delimiter = HELD).substringBefore(delimiter = ")") + ")"
        }
        .orEmpty()

    // The E4B's blind pool, seed 12, 2026-12-04: of its wrong changes, the most were tags that left out notes meeting
    // the request or added others.
    @Test
    fun `a tag left off a note that meets the request, and put on one that does not, is held with those that do`() =
        runTest {
            store.texts.putAll(clients.zip(listOf(OWES, PAID, OWES)).toMap())

            script(tagged = """{"tool":"add_tag","notes":["Clients/Ana","Clients/Ben"],"tag":"owes"}""")

            assertEquals(
                expected = listOf(
                    true,
                    "(Not proposed: read one by one, the notes that meet the request are Clients/Ana; Clients/Cy. " +
                        "Not Clients/Ben: they do not. Make the change to those, each of them, then propose.)"
                ),
                actual = listOf(endOf() is AgentStep.Proposed, held())
            )
        }

    @Test
    fun `a tag on just the notes that meet the request is proposed at once`() = runTest {
        store.texts.putAll(clients.zip(listOf(OWES, PAID, OWES)).toMap())

        script(tagged = """{"tool":"add_tag","notes":["Clients/Ana","Clients/Cy"],"tag":"owes"}""")

        assertEquals(
            expected = listOf(true, ""),
            actual = listOf(endOf() is AgentStep.Proposed, held())
        )
    }

    private val meetings = listOf("Kickoff", "Design review", "Budget", "1-1 Ana").map { name ->
        RelativePath(value = "Meetings/$name.md")
    }

    // The model reads [reads], answers, and reads and answers again when told; a meeting of October meets the request.
    private suspend fun heldAnswering(
        vararg reads: String,
        answer: String = ANSWER,
        notes: List<NoteEntry> = meetings.map { entry(path = it.value) },
        held: String = ANSWER_HELD,
        isReadWhenTold: Boolean = true,
        until: String = ")",
        frame: TaskFrame = october
    ): String {
        val budget = if (notes.any { it.metadata.properties.isNotEmpty() }) KITCHEN else OCTOBER
        val texts = listOf(OCTOBER, OCTOBER, budget, "Ana wants focused time.")
        store.texts.putAll(meetings.zip(texts).toMap())

        val read = reads.map { readOf(name = it) }
        val told = if (isReadWhenTold) listOf(readOf(name = "Budget")) else emptyList()
        val calls = ArrayDeque(elements = read + answer + told + answer)

        engine.reply = { messages ->
            val asked = messages.first().text
            val shown = messages.last().text

            when {
                asked.startsWith(prefix = "You say how a request") -> ROUTE
                asked.startsWith(prefix = MEETS) && isOctober(shown = shown) -> """{"meets":"yes"}"""
                asked.startsWith(prefix = MEETS) -> """{"meets":"no"}"""
                asked.startsWith(prefix = CALLS) -> calls.removeFirstOrNull() ?: answer
                else -> "Done."
            }
        }

        loopTurn(
            engine = engine,
            cache = cache,
            toolsets = Toolsets(
                byKind = mapOf(
                    WorkKind.ORGANIZE to listOf(
                        ReadTool(noteTextCache = cache),
                        AnswerTool(),
                        ProposeTool()
                    )
                )
            ),
            frames = FrameSource { _, _, _, _, _, _, _ -> frame }
        )(
            task = "what was decided in the October meetings?",
            vaultPath = VAULT,
            notes = notes,
            context = ActionContext(
                today = "2026-12-12",
                notes = meetings.map { it.bare() }
            ),
            openNote = null
        ).toList()

        return engine
            .generated
            .map { it.last().text }
            .filter {
                held in it
            }
            .map { shown ->
                val said = shown
                    .substringAfter(delimiter = held)
                    .substringBefore(delimiter = until)

                "$held$said)"
            }
            .distinct()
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
    fun `an answer about every note leaving one unread that meets it is held, naming that one`() =
        runTest {
            assertEquals(
                expected = "(Not done: the task is about every note that meets the request, and Meetings/Budget " +
                    "meets it too, unread. Read it, then answer from all of them.)",
                actual = heldAnswering("Kickoff", "Design review")
            )
        }

    // Suite3 9, 2026-12-13: the Design review and the retro were read, and the answer named only the kickoff and the
    // budget meeting.
    @Test
    fun `an answer about every note leaving out one it read that meets it is held, naming that one`() =
        runTest {
            assertEquals(
                expected = "(Not done: the task is about every note that meets the request. Read and left out of " +
                    "the answer: Meetings/Design review. Unread, they meet it too: Meetings/Budget; read them. " +
                    "Answer from all of them, each named.)",
                actual = heldAnswering("Kickoff", "Design review", answer = KICKOFF_ONLY)
            )
        }

    // Suite3 9, batch 19c: held, the Retro October was read and marked, and left out of the next answer again.
    @Test
    fun `a note that meets the request left out again is named once more, alone`() = runTest {
        assertEquals(
            expected = "(Not done: Meetings/Budget; Meetings/Design review meet the request too, read above, and " +
                "are still not in the answer. Answer from them as well: what each writes of what the task asks.)",
            actual = heldAnswering(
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
    fun `a note that meets the request and is still unread is named once more, and given read`() =
        runTest {
            val held = heldAnswering(
                "Kickoff",
                "Design review",
                held = "(Not done: Meetings/Budget meets",
                isReadWhenTold = false,
                until = "\u0000"
            )

            val told =
                "(Not done: Meetings/Budget meets the request too, read above, and is still not in the " +
                    "answer. Answer from it as well: what each writes of what the task asks.)"

            val given = "\n\nMeetings/Budget:\n$OCTOBER"

            assertEquals(
                expected = listOf(true, true),
                actual = listOf(held.startsWith(prefix = told), given in held)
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
            expected = "(Not done: the task is about every note that meets the request, and Meetings/Budget " +
                "meets it too, unread. Read it, then answer from all of them.)",
            actual = held
        )
    }

    // Suite3 31, batch 18w: the Vendor call's date is in its frontmatter alone, and shown its text, it was no meeting
    // of October.
    @Test
    fun `a note whose properties alone meet the request is marked by them`() = runTest {
        val dated = NoteMetadata.NONE.copy(
            properties = listOf(
                NoteProperty(
                    key = "date",
                    value = PropertyValue.Text(text = "2026-10-24")
                )
            )
        )

        val notes = meetings.map { path ->
            val isBudget = path.bare() == "Meetings/Budget"

            entry(
                path = path.value,
                metadata = if (isBudget) dated else NoteMetadata.NONE
            )
        }

        assertEquals(
            expected = "(Not done: the task is about every note that meets the request, and Meetings/Budget " +
                "meets it too, unread. Read it, then answer from all of them.)",
            actual = heldAnswering("Kickoff", "Design review", notes = notes)
        )
    }

    @Test
    fun `an answer about every note is not held when one note alone of its folder was read`() =
        runTest {
            val held = heldAnswering("Kickoff", answer = KICKOFF_ONLY)
            assertEquals(expected = "", actual = held)
        }

    private companion object {
        const val ANSWER =
            """{"tool":"answer","text":"Kickoff: the launch is in November. Design review: none."}"""

        const val KICKOFF_ONLY =
            """{"tool":"answer","text":"Kickoff: the launch is in November."}"""
        const val CONDITION = "Request: the October meetings"
        const val ANSWER_HELD = "(Not done: the task is about every note"
        const val OCTOBER = "date: 2026-10-21. A meeting of October."
        const val DATED = "date: 2026-10-24"
        const val KITCHEN = "The kitchen waits until spring."
        const val CALLS = "You work on a task in the person's notes"
        const val HELD = "(Not proposed"
        const val MEETS = "A request made to a notes app changes every note"
        const val ROUTE = """{"work":"organize","skill":"none"}"""
        const val PROPOSE = """{"tool":"propose","summary":"Done."}"""
        const val OWES = "Invoice 14 of November: owes 300."
        const val PAID = "Invoice 9 of October: paid in full."
    }
}
