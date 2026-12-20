package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.actions.LineMatch
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.actions.TaskMatch
import app.notekea.chat.domain.actions.VaultNames
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteFixtures.tags
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.tasks.NoteTask
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Where a plan's later steps find what its earlier ones made or moved, and how it writes a tag and picks a task (the
 * bug hunt of 2026-11-17, T4, A6, A7, A12): a new note was registered under its raw title, a written note not at all,
 * a moved note at its old path, and a tag with a space broke a tag list.
 */
class PlanPathsTest {
    private val check = CheckPlanUseCase()

    private val notes = listOf(
        entry(path = "Retro.md"),
        entry(path = "Trips/Lisbon.md", metadata = tags("Road-Trip"))
    )

    private fun pathsOf(vararg steps: PlannedStep): List<List<String>> = (
        check(
            steps = steps.toList(),
            notes = notes,
            openNote = null
        ) as Outcome.Success
        )
        .value
        .map { step ->
            step.notes.map { it.value }
        }

    private fun step(
        kind: ActionKind,
        vararg fields: Pair<ActionField, String>,
        notes: List<String> = emptyList()
    ) = PlannedStep(
        kind = kind,
        fields = fields.toMap(),
        notes = notes
    )

    @Test
    fun `a note written into a folder is written from the notes it names, none of the folder's`() {
        val paths = pathsOf(
            step(
                ActionKind.WRITE_FROM_NOTES,
                TITLE to "Lisbon retro",
                ActionField.TEXT to "the retro's points",
                ActionField.FOLDER to "Trips",
                notes = RETRO
            )
        )

        assertEquals(expected = listOf(listOf("Retro.md")), actual = paths)
    }

    @Test
    fun `a later step finds a new note by its file's name, a written note, and a note after its move`() {
        val paths = pathsOf(
            step(ActionKind.CREATE_NOTE, TITLE to "Ideas?"),
            tagged(name = "Ideas"),
            step(ActionKind.WRITE_FROM_NOTES, TITLE to "Summary", ActionField.TEXT to "a summary"),
            tagged(name = "Summary"),
            step(ActionKind.MOVE, ActionField.TARGET to "Archive", notes = RETRO),
            tagged(name = "Retro"),
            step(ActionKind.RENAME, TITLE to "Retro 2026", notes = RETRO),
            tagged(name = "Retro 2026")
        )

        assertEquals(
            expected = listOf(
                "Ideas.md",
                "Summary.md",
                "archive/Retro.md",
                "archive/Retro 2026.md"
            ),
            actual = paths
                .filterIndexed { index, _ ->
                    index % 2 == 1
                }
                .map { it.single() }
        )
    }

    // The review of 2026-12-19 (T7): a rename to "Retro 2026.md" was registered as "Retro 2026.md.md", and one to a
    // name the writer refuses failed at Do it.
    @Test
    fun `a rename gives the name the writer gives, which a later step finds`() {
        val checked = check(
            steps = listOf(
                step(ActionKind.RENAME, TITLE to "Retro 2026.md", notes = RETRO),
                tagged(name = "Retro 2026"),
                step(ActionKind.RENAME, TITLE to "Lisbon: 2026?", notes = listOf("Lisbon"))
            ),
            notes = notes,
            openNote = null
        ) as Outcome.Success

        assertEquals(
            expected = listOf("Retro 2026", "Retro 2026.md", "Lisbon 2026"),
            actual = checked.value.let {
                listOf(
                    it[0].title,
                    it[1].notes.single().value,
                    it[2].title
                )
            }
        )
    }

    // The drop's probe of 2026-12-05: cards of the notes a text was made into named their index, and were refused.
    @Test
    fun `a later step finds the index of notes made from a text by the folder's name`() {
        val paths = pathsOf(
            step(ActionKind.NOTES_FROM_TEXT, ActionField.FOLDER to "Huerta"),
            step(ActionKind.MAKE_CARDS, notes = listOf("Huerta"))
        )

        val index = paths.last()
        assertEquals(expected = listOf("huerta/huerta.md"), actual = index)
    }

    @Test
    fun `the cards of a folder are its notes', not a document's in it nor the open note's`() {
        val checked = check(
            steps = listOf(step(ActionKind.MAKE_CARDS, ActionField.FOLDER to "Trips")),
            notes = notes + entry(path = "Trips/Map.pdf"),
            openNote = RelativePath(value = "Retro.md")
        ) as Outcome.Success

        val carded = checked.value.single().notes.map { it.value }
        assertEquals(expected = listOf("Trips/Lisbon.md"), actual = carded)
    }

    @Test
    fun `a folder of more notes than a change's cards take is asked of a part`() {
        val many = (1..11).map { entry(path = "Big/Note $it.md") }

        val checked = check(
            steps = listOf(step(ActionKind.MAKE_CARDS, ActionField.FOLDER to "Big")),
            notes = many,
            openNote = null
        )

        val expected = Outcome.Failure(error = ActionProblem.TooManyNotes(count = 11, most = 10))
        assertEquals(expected = expected, actual = checked)
    }

    private fun tagged(name: String) = step(
        ActionKind.ADD_TAG,
        TAG to "x",
        notes = listOf(name)
    )

    @Test
    fun `a tag is written without its marks and spaces, and found on the notes in any case`() {
        val checked = check(
            steps = listOf(
                step(ActionKind.ADD_TAG, TAG to "## road trip", notes = RETRO),
                step(ActionKind.SET_PROPERTY, PROPERTY to "s", VALUE to "x", TAG to UPPER)
            ),
            notes = notes,
            openNote = null
        ) as Outcome.Success

        assertEquals(
            expected = listOf("road-trip", "Trips/Lisbon.md"),
            actual = listOf(
                checked.value.first().tag,
                checked.value.last().notes.single().value
            )
        )
    }

    @Test
    fun `tasks that read alike and differ are several, identical lines one, and Markdown is no word`() {
        val written =
            listOf("Call mom", "Call dentist", "Water plants", "Water plants", "Pay **rent**")

        val tasks = written.map {
            NoteTask(stateIndex = 0, endIndex = 0, text = it, isDone = false)
        }

        assertEquals(
            expected = listOf<Any>(
                TaskMatch.Several(texts = listOf("Call mom", "Call dentist")),
                TaskMatch.One(task = tasks[2]),
                TaskMatch.One(task = tasks[4]),
                TaskMatch.None
            ),
            actual = listOf("call", "water plants", "Pay rent 📅 2027-01-05", "gym").map {
                TaskMatch.of(tasks = tasks, wanted = it)
            }
        )
    }

    @Test
    fun `words cut inside another word never name a task or a line`() {
        val tasks = listOf("Steak", "Recall invoice", "Brew tea").map {
            NoteTask(stateIndex = 0, endIndex = 0, text = it, isDone = false)
        }

        val lines = listOf("Current balance: 40", "- Pay rent")

        assertEquals(
            expected = listOf<Any>(
                TaskMatch.One(task = tasks[2]),
                TaskMatch.None,
                LineMatch.One(at = 1, line = "- Pay rent"),
                LineMatch.None
            ),
            actual = listOf(
                TaskMatch.of(tasks = tasks, wanted = "tea"),
                TaskMatch.of(tasks = tasks, wanted = "call"),
                LineMatch.of(lines = lines, wanted = "rent"),
                LineMatch.of(lines = lines, wanted = "bal")
            )
        )
    }

    // The third review of 2026-12-20: a name written as a link with a label ("[[Arepas|mine]]") or with its
    // extension inside the brackets ("[[Arepas.md]]") was looked for as written, and no note was found.
    @Test
    fun `a name the model writes as a wiki link is the note it links to`() {
        val names = VaultNames(notes = listOf(entry(path = "Recipes/Arepas.md")), openNote = null)

        assertEquals(
            expected = List(size = 3) { "Recipes/Arepas.md" },
            actual = listOf("[[Arepas]]", "[[Arepas|mine]]", "[[Arepas.md]]").map {
                runCatching { names.noteOf(name = it).value }.getOrNull()
            }
        )
    }

    // Dev, 2026-11-24: the Gemma E4B could only write "Payouts v2" as "Payout s v2", and no call found the note.
    @Test
    fun `a name split or joined by the model is the one note of the same letters, and two such notes are none`() {
        val names = VaultNames(
            notes = listOf("Projects/Payouts v2.md", "Ideas/A B.md", "Ideas/AB.md").map {
                entry(path = it)
            },
            openNote = null
        )

        val found = listOf("Projects/Payout s v2", "Payout s v2", "a-b").map {
            runCatching { names.noteOf(name = it).value }.getOrNull()
        }

        assertEquals(
            expected = listOf("Projects/Payouts v2.md", "Projects/Payouts v2.md", null),
            actual = found
        )
    }

    private companion object {
        const val UPPER = "#ROAD-TRIP"
        val RETRO = listOf("Retro")
        val TITLE = ActionField.TITLE
        val TAG = ActionField.TAG
        val PROPERTY = ActionField.PROPERTY
        val VALUE = ActionField.VALUE
    }
}
