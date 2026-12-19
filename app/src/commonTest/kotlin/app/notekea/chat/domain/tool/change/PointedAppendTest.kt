package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.frame.FrameTarget
import app.notekea.chat.domain.loop.frame.TaskFrame
import app.notekea.chat.domain.loop.route.Asked
import app.notekea.chat.domain.loop.route.AskedChange
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The held-out suite of 2026-12-09: "recuerda que soy alergico al mani" was appended to Home, a note nobody named.
 * Text is added to a note the person points at: named, open, the last answer's, the frame's, or one the turn made.
 */
class PointedAppendTest {
    // How many changes the proposal holds after text is added to [note] for [task], the frame meaning [framed].
    private suspend fun addedTo(
        note: String,
        task: String,
        framed: String? = null,
        made: String? = null,
        place: String = "",
        change: AskedChange = AskedChange.ADD_TEXT,
        others: List<String> = emptyList()
    ): Int {
        val target = framed?.let { RelativePath(value = "$it.md") }

        val context = ToolContext(
            vaultPath = VAULT,
            notes = (listOf("Home.md", "Journal/2026-10-25.md", "Projects/Garden.md") + others)
                .map { entry(path = it) },
            task = task,
            openNote = null,
            reading = Asked(web = "", changes = setOf(change), place = place),
            frame = target?.let {
                TaskFrame(
                    targets = listOf(FrameTarget(note = it)),
                    count = FrameCount.ONE,
                    candidates = listOf(it)
                )
            }
        )

        made?.let {
            ChangeTools.createNote.run(
                call = ToolCall(
                    name = ChangeTools.createNote.name,
                    arguments = mapOf("title" to it)
                ),
                context = context
            )
        }

        ChangeTools.append.run(
            call = ToolCall(
                name = ChangeTools.append.name,
                arguments = mapOf("note" to note, "text" to "a line")
            ),
            context = context
        )

        return context.work.changes.count { it.kind == ActionKind.APPEND_TEXT }
    }

    @Test
    fun `text goes only to a note the task points at, by name or by the frame`() = runTest {
        assertEquals(
            expected = listOf(0, 1, 1, 1, 1, 0, 0),
            actual = listOf(
                addedTo(note = "Home", task = "remember that I am allergic to peanuts"),
                addedTo(
                    note = "Projects/Garden",
                    task = "add to my garden plan that the beds need mulch"
                ),
                addedTo(
                    note = "Journal/2026-10-25",
                    task = "add to today's journal that I ran 5 km",
                    framed = "Journal/2026-10-25"
                ),
                addedTo(
                    note = "Shopping list",
                    task = "make a note for my shopping and write milk in it",
                    made = "Shopping list"
                ),
                // Practice web 14 (2026-12-15): the answer kept in the note named in another language.
                addedTo(
                    note = "Projects/Garden",
                    task = "ponlo en la nota del huerto${PastedText.KEPT}San Marzano is from Campania.",
                    place = "en la nota del huerto"
                ),
                // Held-out web 3 (2026-12-15): only the answer's own text names the note, or the frame guesses it.
                addedTo(
                    note = "Projects/Garden",
                    task = "si guárdalo${PastedText.KEPT}The garden train to Sintra costs 2,55 €.",
                    framed = "Projects/Garden"
                ),
                addedTo(
                    note = "Projects/Garden",
                    task = "guárdalo en la carpeta Projects${PastedText.KEPT}The garden beds need mulch.",
                    place = "en la carpeta Projects",
                    change = AskedChange.NEW_NOTE
                )
            )
        )
    }

    // The review of 2026-12-19 (T2): a word of a note's name counted when the task held it anywhere, so "To Do",
    // "My Ideas" and "Home" were named in almost any task.
    @Test
    fun `a name is said by whole words, never by a short word or one cut inside another`() =
        runTest {
            val lists = listOf("To Do.md", "My Ideas.md")

            assertEquals(
                expected = listOf(0, 0, 0, 1, 1),
                actual = listOf(
                    addedTo(
                        note = "To Do",
                        task = "add to my garden plan that it rained",
                        others = lists
                    ),
                    addedTo(
                        note = "My Ideas",
                        task = "add to my garden plan that it rained",
                        others = lists
                    ),
                    addedTo(note = "Home", task = "add that I finished my homework"),
                    addedTo(note = "To Do", task = "put milk on my to-do list", others = lists),
                    addedTo(note = "My Ideas", task = "add a podcast to the ideas", others = lists)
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
                vaultPath = VAULT,
                notes = listOf(entry(path = "Projects/Trip to Lisbon.md")),
                task = "$message${PastedText.KEPT}The train from Lisbon costs 2,55 €.",
                openNote = RelativePath(value = "Projects/Trip to Lisbon.md"),
                reading = Asked(web = "", changes = setOf(change), place = place)
            )

            repeat(times = tries) {
                ChangeTools.append.run(
                    call = ToolCall(
                        name = ChangeTools.append.name,
                        arguments = mapOf("note" to "Projects/Trip to Lisbon", "text" to "2,55 €")
                    ),
                    context = context
                )
            }

            return context.work.changes.size
        }

        val new = AskedChange.NEW_NOTE

        assertEquals(
            expected = listOf(1, 1, 1, 0, 0, 1),
            actual = listOf(
                kept(message = "add it to Lisbon", place = ""),
                kept(message = "agrégalo aquí", place = "aquí"),
                kept(message = "mets-le dans la note du voyage", place = "dans la note du voyage"),
                kept(message = "si guárdalo", place = "", change = new, tries = 2),
                kept(message = "save it in the app", place = "in the app", change = new),
                kept(
                    message = "save it in the trip",
                    place = "in the trip",
                    change = new,
                    tries = 2
                )
            )
        )
    }
}
