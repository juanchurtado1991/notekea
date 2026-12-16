package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.frame.FrameTarget
import app.notekea.chat.domain.loop.frame.TaskFrame
import app.notekea.chat.domain.loop.route.Asked
import app.notekea.chat.domain.loop.route.AskedChange
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.chat.domain.tool.words.SaidWords
import app.notekea.chat.domain.tool.words.WordsQuestions
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A change is what the task asks, in the task's words (the loop's seventh run, 2026-11-17): the 4B added "Task to tag
 * home renovation notes with house" to a note it was asked to tag, tagged with "travel" for "con viaje" after being
 * told once, and set a priority of "{2}".
 */
class UnaskedChangeTest {
    private fun contextOf(
        task: String,
        frame: TaskFrame? = null,
        asked: Set<AskedChange> = emptySet(),
        tag: String = ""
    ) = ToolContext(
        vaultPath = VAULT,
        notes = listOf("Home.md", "Projects/Trip to Lisbon.md").map { entry(path = it) },
        task = task,
        openNote = null,
        frame = frame,
        reading = Asked(web = "", changes = asked),
        words = SaidWords(WordsQuestions.TAG to listOf(tag))
    )

    private suspend fun said(
        tool: ChangeTool,
        context: ToolContext,
        arguments: Map<String, String>
    ): String = tool
        .run(
            call = ToolCall(name = tool.name, arguments = arguments),
            context = context
        )
        .forModel
        .substringBefore(delimiter = ".")

    @Test
    fun `a task is not added where the task asks to tag, each time it is tried, and is where it asks for one`() =
        runTest {
            val tagging = contextOf(
                task = "tag the notes about my home renovation with house",
                asked = setOf(AskedChange.TAG)
            )

            val asking = contextOf(
                task = "add a task to Home to call the plumber",
                asked = setOf(AskedChange.ADD_TASK)
            )

            val task = mapOf(
                "note" to "Home",
                "text" to "Tag home renovation notes with house"
            )

            assertEquals(
                expected = listOf("add_task: not added", "add_task: not added", "add_task: added"),
                actual = listOf(
                    said(ChangeTools.addTask, tagging, task),
                    said(ChangeTools.addTask, tagging, task),
                    said(ChangeTools.addTask, asking, task)
                )
            )
        }

    // A rewrite keeps every box as the note has it, so a task asked done beside it was left as it was, unsaid.
    @Test
    fun `a rewrite says the task asked done beside it is still to be done, and only then`() =
        runTest {
            val sorted = mapOf("note" to "Home", "text" to "sort the list")

            val rewrite = setOf(AskedChange.EDIT_TEXT)
            val both = rewrite + AskedChange.FINISH_TASK

            val told = listOf(rewrite, both).map { asked ->
                val context = contextOf(task = "sort Home, and the milk is done", asked = asked)
                val call = ToolCall(name = ChangeTools.rewriteNote.name, arguments = sorted)
                val result = ChangeTools.rewriteNote.run(call = call, context = context)
                "call complete_task now" in result.forModel
            }

            assertEquals(
                expected = listOf(false, true),
                actual = told
            )
        }

    @Test
    fun `a tag the task writes is used in place of the model's, and a value loses a broken call's braces`() =
        runTest {
            val context = contextOf(
                task = "¿Puedes etiquetar con viaje todas las notas que escriben la palabra Lisbon?",
                tag = "viaje"
            )

            val priority = contextOf(task = "set priority 2 on my Lisbon trip")
            val open = contextOf(task = "give my Lisbon trip a tag that fits")

            said(
                tool = ChangeTools.setProperty,
                context = priority,
                arguments = mapOf(
                    "notes" to "Projects/Trip to Lisbon",
                    "property" to "priority",
                    "value" to "{2}"
                )
            )

            assertEquals(
                expected = listOf("add_tag: added", "viaje", "add_tag: not added yet", "2"),
                actual = listOf(
                    said(ChangeTools.addTag, context, TRAVEL),
                    lastOf(context = context),
                    said(ChangeTools.addTag, open, TRAVEL),
                    lastOf(context = priority)
                )
            )
        }

    // The loop's eighth run: "tag it as urgent" tagged two notes with no question.
    @Test
    fun `tag it with two notes is held, as it points at one`() = runTest {
        assertEquals(
            expected = "add_tag: not added yet",
            actual = said(
                tool = ChangeTools.addTag,
                // "it" is one note, as the frame's model says: the open one.
                context = contextOf(
                    task = "tag it as urgent",
                    frame = TaskFrame(
                        targets = listOf(FrameTarget(note = RelativePath(value = "Home.md"))),
                        count = FrameCount.ONE,
                        candidates = listOf("Home.md", "Projects/Trip to Lisbon.md").map {
                            RelativePath(value = it)
                        }
                    )
                ),
                arguments = mapOf(
                    "notes" to "Home\nProjects/Trip to Lisbon",
                    "tag" to "urgent"
                )
            )
        )
    }

    private fun lastOf(context: ToolContext): String = context
        .work
        .changes
        .single()
        .fields
        .values
        .last()

    private companion object {
        val TRAVEL = mapOf(
            "notes" to "Projects/Trip to Lisbon",
            "tag" to "travel"
        )
    }
}
