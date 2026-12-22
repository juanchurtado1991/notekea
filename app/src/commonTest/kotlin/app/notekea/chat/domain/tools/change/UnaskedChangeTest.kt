package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.understand.Asked
import app.notekea.chat.domain.understand.AskedChange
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
        VAULT,
        listOf("Home.md", "Projects/Trip to Lisbon.md").map { entry(it) },
        task,
        null,
        frame = frame,
        reading = Asked("", asked),
        words = SaidWords(WordsQuestions.TAG to listOf(tag))
    )

    private suspend fun said(
        tool: ChangeTool,
        context: ToolContext,
        arguments: Map<String, String>
    ): String = tool
        .run(
            call = ToolCall(tool.name, arguments),
            context = context
        ).forModel
        .substringBefore(".")

    @Test
    fun `a task is not added where the task asks to tag, each time it is tried, and is where it asks for one`() =
        runTest {
            val tagging = contextOf(
                "tag the notes about my home renovation with house",
                asked = setOf(AskedChange.TAG)
            )

            val asking = contextOf(
                "add a task to Home to call the plumber",
                asked = setOf(AskedChange.ADD_TASK)
            )

            val task = mapOf(
                "note" to "Home",
                "text" to "Tag home renovation notes with house"
            )

            assertEquals(
                listOf("add_task: not added", "add_task: not added", "add_task: added"),
                listOf(
                    said(ChangeTools.addTask, tagging, task),
                    said(ChangeTools.addTask, tagging, task),
                    said(ChangeTools.addTask, asking, task)
                )
            )
        }

    // A rewrite keeps every box as the note has it, so a task asked done beside it was left as it was, unsaid.
    @Test
    fun `a rewrite says the task asked done beside it is still to be done, and only then`() = runTest {
        val sorted = mapOf("note" to "Home", "text" to "sort the list")

        val rewrite = setOf(AskedChange.EDIT_TEXT)
        val both = rewrite + AskedChange.FINISH_TASK

        val told = listOf(rewrite, both).map { asked ->
            val context = contextOf("sort Home, and the milk is done", asked = asked)
            val call = ToolCall(ChangeTools.rewriteNote.name, sorted)
            val result = ChangeTools.rewriteNote.run(call, context)
            "call complete_task now" in result.forModel
        }

        assertEquals(
            listOf(false, true),
            told
        )
    }

    @Test
    fun `a tag the task writes is used in place of the model's, and a value loses a broken call's braces`() = runTest {
        val context = contextOf(
            "¿Puedes etiquetar con viaje todas las notas que escriben la palabra Lisbon?",
            tag = "viaje"
        )

        val priority = contextOf("set priority 2 on my Lisbon trip")
        val open = contextOf("give my Lisbon trip a tag that fits")

        said(
            ChangeTools.setProperty,
            priority,
            mapOf(
                "notes" to "Projects/Trip to Lisbon",
                "property" to "priority",
                "value" to "{2}"
            )
        )

        assertEquals(
            listOf("add_tag: added", "viaje", "add_tag: not added yet", "2"),
            listOf(
                said(ChangeTools.addTag, context, TRAVEL),
                lastOf(context),
                said(ChangeTools.addTag, open, TRAVEL),
                lastOf(priority)
            )
        )
    }

    // The loop's eighth run: "tag it as urgent" tagged two notes with no question.
    @Test
    fun `tag it with two notes is held, as it points at one`() = runTest {
        assertEquals(
            "add_tag: not added yet",
            said(
                ChangeTools.addTag,
                // "it" is one note, as the frame's model says: the open one.
                contextOf(
                    "tag it as urgent",
                    TaskFrame(
                        listOf(FrameTarget(RelativePath("Home.md"))),
                        FrameCount.ONE,
                        listOf("Home.md", "Projects/Trip to Lisbon.md").map {
                            RelativePath(it)
                        }
                    )
                ),
                mapOf(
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
