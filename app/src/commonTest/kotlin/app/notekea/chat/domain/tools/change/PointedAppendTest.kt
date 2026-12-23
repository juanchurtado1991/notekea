package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.understand.Asked
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Text is added to a note the person points at: named, open, the last answer's, the frame's, or one the turn made. */
class PointedAppendTest {
    // How many changes the proposal holds after text is added to [note] for [task], the frame meaning [framed].
    private suspend fun addedTo(
        note: String,
        task: String,
        framed: String? = null,
        made: String? = null,
        place: String = "",
        change: AskedChange = AskedChange.ADD_TEXT,
        others: List<String> = emptyList(),
        kept: String? = null
    ): Int {
        val target = framed?.let { RelativePath("$it.md") }

        val context = ToolContext(
            VAULT,
            (listOf("Home.md", "Journal/2026-10-25.md", "Projects/Garden.md") + others)
                .map { entry(it) },
            TurnTask(task, kept = kept),
            null,
            reading = Asked("", setOf(change), place = place),
            frame = target?.let {
                TaskFrame(
                    listOf(FrameTarget(it)),
                    FrameCount.ONE,
                    listOf(it)
                )
            }
        )

        made?.let {
            ChangeTools.createNote.run(
                ToolCall(
                    ChangeTools.createNote.name,
                    mapOf("title" to it)
                ),
                context
            )
        }

        ChangeTools.append.run(
            ToolCall(
                ChangeTools.append.name,
                mapOf("note" to note, "text" to "a line")
            ),
            context
        )

        return context.work.changes.count { it.kind == ActionKind.APPEND_TEXT }
    }

    @Test
    fun `text goes only to a note the task points at, by name or by the frame`() = runTest {
        assertEquals(
            listOf(0, 1, 1, 1, 1, 0, 0),
            listOf(
                addedTo("Home", "remember that I am allergic to peanuts"),
                addedTo(
                    "Projects/Garden",
                    "add to my garden plan that the beds need mulch"
                ),
                addedTo(
                    "Journal/2026-10-25",
                    "add to today's journal that I ran 5 km",
                    "Journal/2026-10-25"
                ),
                addedTo(
                    "Shopping list",
                    "make a note for my shopping and write milk in it",
                    made = "Shopping list"
                ),
                // Practice web 14 (2026-12-15): the answer kept in the note named in another language.
                addedTo(
                    "Projects/Garden",
                    "ponlo en la nota del huerto",
                    place = "en la nota del huerto",
                    kept = "San Marzano is from Campania."
                ),
                // Held-out web 3 (2026-12-15): only the answer's own text names the note, or the frame guesses it.
                addedTo(
                    "Projects/Garden",
                    "si guárdalo",
                    "Projects/Garden",
                    kept = "The garden train to Sintra costs 2,55 €."
                ),
                addedTo(
                    "Projects/Garden",
                    "guárdalo en la carpeta Projects",
                    place = "en la carpeta Projects",
                    change = AskedChange.NEW_NOTE,
                    kept = "The garden beds need mulch."
                )
            )
        )
    }

    @Test
    fun `text goes to a note the turn makes, though the task does not say its name`() = runTest {
        assertEquals(1, addedTo("Errands", "make a note for my shopping and write milk in it", made = "Errands"))
    }

    // The review of 2026-12-19 (T2): a word of a note's name counted when the task held it anywhere, so "To Do",
    // "My Ideas" and "Home" were named in almost any task.
    @Test
    fun `a name is said by whole words, never by a short word or one cut inside another`() = runTest {
        val lists = listOf("To Do.md", "My Ideas.md")

        assertEquals(
            listOf(0, 0, 0, 1, 1),
            listOf(
                addedTo(
                    "To Do",
                    "add to my garden plan that it rained",
                    others = lists
                ),
                addedTo(
                    "My Ideas",
                    "add to my garden plan that it rained",
                    others = lists
                ),
                addedTo("Home", "add that I finished my homework"),
                addedTo("To Do", "put milk on my to-do list", others = lists),
                addedTo("My Ideas", "add a podcast to the ideas", others = lists)
            )
        )
    }

    // The review of 2026-12-15: the person's words say where a kept answer goes, by a word of the note's name or a
    // place text is added to, in any language; a place something new goes to is asked about once.
    @Test
    fun `a kept answer goes where the person's words point, and nowhere else`() = runTest {
        suspend fun kept(
            message: String,
            place: String,
            change: AskedChange = AskedChange.ADD_TEXT,
            tries: Int = 1
        ): Int {
            val context = ToolContext(
                VAULT,
                listOf(entry("Projects/Trip to Lisbon.md")),
                TurnTask(message, kept = "The train from Lisbon costs 2,55 €."),
                RelativePath("Projects/Trip to Lisbon.md"),
                reading = Asked("", setOf(change), place = place)
            )

            repeat(tries) {
                ChangeTools.append.run(
                    ToolCall(
                        ChangeTools.append.name,
                        mapOf("note" to "Projects/Trip to Lisbon", "text" to "2,55 €")
                    ),
                    context
                )
            }

            return context.work.changes.size
        }

        val new = AskedChange.NEW_NOTE

        assertEquals(
            listOf(1, 1, 1, 0, 0, 1),
            listOf(
                kept("add it to Lisbon", ""),
                kept("agrégalo aquí", "aquí"),
                kept("mets-le dans la note du voyage", "dans la note du voyage"),
                kept("si guárdalo", "", new, 2),
                kept("save it in the app", "in the app", new),
                kept(
                    "save it in the trip",
                    "in the trip",
                    new,
                    2
                )
            )
        )
    }
}
