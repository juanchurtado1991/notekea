package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.replyOf
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteFixtures.tags
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The notes on the topic of one read: which they are, and what the read gives of them. */
class TopicNotesTest {
    private val store = FakeNoteContentStore()

    // Whether a note tagged as the design review is, holding [text], gives the review's lines too.
    private suspend fun isRelated(text: String): Boolean {
        store.texts[RelativePath(READ)] = text
        store.texts[RelativePath(REVIEW)] = "Marta: the sidebar keeps bookmarks above the folders."

        val context = ToolContext(
            VAULT,
            listOf(READ, REVIEW).map { entry(it, metadata = tags("meeting")) },
            TurnTask("new meeting note for a call with Marta about the sidebar"),
            null
        )

        ReadTool(noteTextCache = NoteTextCache(store)).run(
            ToolCall(
                "read",
                mapOf(ReadTool.NOTE to READ)
            ),
            context
        )

        return context.reads.related.isNotEmpty()
    }

    @Test
    fun `a note of headings and empty bullets alone points to no other note, one with a line of text does`() = runTest {
        val found = listOf(
            "# {{title}}\n\n## Agenda\n\n- \n\n## Decisions\n\n- [ ]",
            "# Call\n\n## Agenda\n\n- The sidebar",
            "# Calls\n\n## [[Design review]]"
        ).map { isRelated(it) }

        assertEquals(
            listOf(false, true, true),
            found
        )
    }

    // "Read Work/Budget too, it is about the same topic", of a task about the home budget.
    @Test
    fun `a namesake of the note meant is never said to be of its topic`() = runTest {
        val home = RelativePath("Home/Budget.md")
        val work = RelativePath("Work/Budget.md")
        store.texts[home] = "The budget of the house is 9,600."
        store.texts[work] = "The budget of the office is 68,000."

        val related = listOf(false, true).map { isGuessed ->
            val context = ToolContext(
                VAULT,
                listOf(home, work).map { entry(it.value, metadata = tags("money")) },
                TurnTask("what is in my home budget?"),
                null,
                frame = TaskFrame(
                    listOf(FrameTarget(home, isGuessed = isGuessed)),
                    FrameCount.ONE,
                    listOf(home, work)
                )
            )

            ReadTool(NoteTextCache(store)).run(ToolCall(ReadTool.NAME, mapOf(ReadTool.NOTE to home.bare())), context)
            context.reads.related
        }

        assertEquals(
            listOf(emptySet(), setOf(work)),
            related
        )
    }

    // "Papá is not allergic to anything", said from his own note, while the care plan with the same tag says he is.
    @Test
    fun `a note of the topic is given by its lines that write the task's words, with their heading, once`() = runTest {
        val notes = listOf("People/Dad.md", "Care/Plan.md", "People/Doctor.md")

        store.texts[RelativePath(notes[0])] = "Dad was born in 1950."
        store.texts[RelativePath(notes[1])] =
            "# Plan\n\nHe walks every morning.\n\n## Allergies\n\n- Penicillin\n\n## Visits\n\n- [ ] Call on Monday"
        store.texts[RelativePath(notes[2])] = "Her office opens at nine."

        val context = ToolContext(
            VAULT,
            notes.map { entry(it, metadata = tags("health")) },
            TurnTask("dad's allergies?"),
            null
        )

        val (first, second) = listOf("Dad", "Doctor").map {
            replyOf(ReadTool(NoteTextCache(store)), context, ReadTool.NOTE to it)
        }

        assertEquals(
            listOf(true, false, false),
            listOf(
                first.endsWith("\n- Of Care/Plan, not read:\n  Under \"Allergies\":\n  \"- Penicillin\""),
                "walks" in first || "Monday" in first,
                "Penicillin" in second
            )
        )
    }

    // "The vendor is Quartz counters", said from the one line of the call that was given: its vendor is a property.
    @Test
    fun `a note of the topic is given by its properties too, but for its tags`() = runTest {
        val notes = listOf("Projects/Kitchen.md", "Meetings/Call.md", "Meetings/Budget.md")

        notes.zip(listOf("New counters.", "Six weeks.", "Nothing else.")).forEach { (path, text) ->
            store.texts[RelativePath(path)] = text
        }

        val tagged = NoteProperty("tags", PropertyValue.Items(listOf("home")))
        val vendor = NoteProperty("vendor", PropertyValue.Text("Stone & Co"))
        val properties = listOf(listOf(tagged), listOf(tagged, vendor), listOf(tagged))

        val context = ToolContext(
            VAULT,
            notes.zip(properties) { path, own -> entry(path, metadata = tags("home").copy(properties = own)) },
            TurnTask("who is the vendor for my home?"),
            null
        )

        val shown = replyOf(ReadTool(NoteTextCache(store)), context, ReadTool.NOTE to "Kitchen")

        assertEquals(
            listOf(true, false),
            listOf(shown.endsWith("\n- Of Meetings/Call, not read:\n  \"vendor: Stone & Co\""), "Budget" in shown)
        )
    }

    private companion object {
        const val READ = "Meetings/Call.md"
        const val REVIEW = "Meetings/Design review.md"
    }
}
