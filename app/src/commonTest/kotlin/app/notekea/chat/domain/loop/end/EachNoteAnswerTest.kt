package app.notekea.chat.domain.loop.end

import app.notekea.chat.domain.agent.AgentStep
import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.frame.FrameSource
import app.notekea.chat.domain.loop.frame.TaskFrame
import app.notekea.chat.domain.loop.loopTurn
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.steps.Toolsets
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.tool.lookup.ReadTool
import app.notekea.chat.domain.tool.work.AnswerTool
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

/** An answer about each of several notes is written note by note, each part from its own note alone. */
class EachNoteAnswerTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(contentStore = store)
    private val shownNotes = mutableListOf<String>()

    private val notes = listOf(
        "Meetings/Kickoff",
        "Meetings/Budget",
        "Meetings/Retro",
        "Projects/Launch",
        "Journal/2026-10-21",
        "Journal/2026-10-24"
    ).map { RelativePath(value = "$it.md") }

    // The model reads three meetings, the project one links to and two days' notes, named by their dates alone,
    // and drafts an answer naming the meetings and the project; asked [each], it says whether the answer is told note
    // by note. Written in one go, the answer mixes the notes up.
    private suspend fun answerOf(task: String, each: String): String {
        val texts =
            listOf(KICKOFF, BUDGET, RETRO, "The first public release.", "A long day.", "A short day.")

        store.texts.putAll(notes.zip(texts).toMap())

        val calls = ArrayDeque(
            elements = listOf(
                """{"tool":"read","note":"Meetings/Kickoff"}""",
                """{"tool":"read","note":"Meetings/Budget"}""",
                """{"tool":"read","note":"Meetings/Retro"}""",
                """{"tool":"read","note":"Projects/Launch"}""",
                """{"tool":"read","note":"Journal/2026-10-21"}""",
                """{"tool":"read","note":"Journal/2026-10-24"}""",
                """{"tool":"answer","text":"Kickoff: the Launch. Budget: the kitchen."}"""
            )
        )

        engine.reply = { messages ->
            val asked = messages.first().text
            val shown = messages.last().text

            val isNote = asked.startsWith(prefix = "Write, for the person")
            if (isNote) shownNotes += shown

            when {
                asked.startsWith(prefix = "You say how a request") -> ROUTE
                asked.startsWith(prefix = EACH) -> each
                isNote && KICKOFF in shown -> "The launch is in November."
                isNote && RETRO in shown -> "Start the day with the hardest task."
                isNote -> "The kitchen waits until spring."
                asked.startsWith(prefix = "Write the answer to the task") -> MIXED
                asked.startsWith(prefix = "Say whether what was found") -> ANSWERS
                asked.startsWith(prefix = CALLS) -> calls.removeFirstOrNull() ?: MIXED
                else -> "Done."
            }
        }

        val end = loopTurn(
            engine = engine,
            cache = cache,
            toolsets = Toolsets(
                byKind = mapOf(
                    WorkKind.ASK to listOf(ReadTool(noteTextCache = cache), AnswerTool())
                )
            ),
            frames = FrameSource { _, _, _, _, _, _, _ -> every }
        )(
            task = task,
            vaultPath = VAULT,
            notes = notes.map { entryOf(path = it) },
            context = ActionContext(
                today = "2026-12-13",
                notes = notes.map { it.bare() }
            ),
            openNote = null
        ).toList().last()

        return (end as? AgentStep.Finished)?.summary.orEmpty()
    }

    // The fresh batch's 20 (18r): "summarize my october meetings" was written in one go, the budget's table credited
    // to the kickoff and the design review's decisions left out. The retro, read and left out of the draft, gets its
    // part (suite3 9, 18t); the project and the days' notes get none.
    @Test
    fun `a summary of each note is written note by note, each from its own text`() = runTest {
        assertEquals(
            expected = "- **Budget**: The kitchen waits until spring.\n" +
                "- **Kickoff**: The launch is in November.\n" +
                "- **Retro**: Start the day with the hardest task.",
            actual = answerOf(task = "summarize my meetings", each = """{"each":"yes"}""")
        )
    }

    @Test
    fun `a count of the notes is written in one go`() = runTest {
        assertEquals(
            expected = MIXED,
            actual = answerOf(task = "how many meetings did I have", each = """{"each":"no"}""")
        )
    }

    // The fresh batch's 20 (18v): given apart, a line each, the properties were told in place of the decisions the
    // text writes ("Its properties are the date…"). They are given on the note's line, its tags left out.
    @Test
    fun `a note's properties are given on its name's line, its tags left out`() = runTest {
        answerOf(task = "summarize my meetings", each = """{"each":"yes"}""")

        assertEquals(
            expected = "Request: summarize my meetings\n\nNote: Meetings/Kickoff (attendees: Ana, Luis)\n$KICKOFF",
            actual = shownNotes.first { shown ->
                KICKOFF in shown
            }
        )
    }

    private fun entryOf(path: RelativePath): NoteEntry {
        val attendees = PropertyValue.Text(text = "Ana, Luis")
        val tags = PropertyValue.Text(text = "meeting")

        val properties = listOf(
            NoteProperty(key = "attendees", value = attendees),
            NoteProperty(key = "tags", value = tags)
        )

        val metadata = NoteMetadata.NONE.copy(properties = properties)
        return entry(path = path.value, metadata = metadata)
    }

    private val every = TaskFrame(
        targets = emptyList(),
        count = FrameCount.EVERY,
        candidates = emptyList(),
        words = "my meetings"
    )

    private companion object {
        const val KICKOFF = "The launch is planned for November."
        const val RETRO = "Start with the hardest task."
        const val BUDGET = "The kitchen waits until spring."
        const val ANSWERS = """{"answers":true}"""
        const val CALLS = "You work on a task"
        const val ROUTE = """{"work":"ask","skill":"none"}"""
        const val EACH = "You read a request made to a notes app about several"
        const val MIXED = "Kickoff: the kitchen waits. Budget: the launch."
    }
}
