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
        entry("Retro.md"),
        entry("Trips/Lisbon.md", metadata = tags("Road-Trip"))
    )

    private fun pathsOf(vararg steps: PlannedStep): List<List<String>> = (
        check(
            steps = steps.toList(),
            notes = notes,
            openNote = null
        ) as Outcome.Success
    ).value
        .map { step ->
            step.notes.map { it.value }
        }

    private fun step(
        kind: ActionKind,
        vararg fields: Pair<ActionField, String>,
        notes: List<String> = emptyList()
    ) = PlannedStep(
        kind,
        fields.toMap(),
        notes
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

        assertEquals(listOf(listOf("Retro.md")), paths)
    }

    @Test
    fun `a later step finds a new note by its file's name, a written note, and a note after its move`() {
        val paths = pathsOf(
            step(ActionKind.CREATE_NOTE, TITLE to "Ideas?"),
            tagged("Ideas"),
            step(ActionKind.WRITE_FROM_NOTES, TITLE to "Summary", ActionField.TEXT to "a summary"),
            tagged("Summary"),
            step(ActionKind.MOVE, ActionField.TARGET to "Archive", notes = RETRO),
            tagged("Retro"),
            step(ActionKind.RENAME, TITLE to "Retro 2026", notes = RETRO),
            tagged("Retro 2026")
        )

        assertEquals(
            listOf(
                "Ideas.md",
                "Summary.md",
                "archive/Retro.md",
                "archive/Retro 2026.md"
            ),
            paths
                .filterIndexed { index, _ ->
                    index % 2 == 1
                }.map { it.single() }
        )
    }

    // The review of 2026-12-19 (T7): a rename to "Retro 2026.md" was registered as "Retro 2026.md.md", and one to a
    // name the writer refuses failed at Do it.
    @Test
    fun `a rename gives the name the writer gives, which a later step finds`() {
        val checked = check(
            steps = listOf(
                step(ActionKind.RENAME, TITLE to "Retro 2026.md", notes = RETRO),
                tagged("Retro 2026"),
                step(ActionKind.RENAME, TITLE to "Lisbon: 2026?", notes = listOf("Lisbon"))
            ),
            notes = notes,
            openNote = null
        ) as Outcome.Success

        assertEquals(
            listOf("Retro 2026", "Retro 2026.md", "Lisbon 2026"),
            checked.value.let {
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
        assertEquals(listOf("huerta/huerta.md"), index)
    }

    @Test
    fun `the cards of a folder are its notes', not a document's in it nor the open note's`() {
        val checked = check(
            steps = listOf(step(ActionKind.MAKE_CARDS, ActionField.FOLDER to "Trips")),
            notes = notes + entry("Trips/Map.pdf"),
            openNote = RelativePath("Retro.md")
        ) as Outcome.Success

        val carded = checked.value
            .single()
            .notes
            .map { it.value }
        assertEquals(listOf("Trips/Lisbon.md"), carded)
    }

    @Test
    fun `a folder of more notes than a change's cards take is asked of a part`() {
        val many = (1..11).map { entry("Big/Note $it.md") }

        val checked = check(
            listOf(step(ActionKind.MAKE_CARDS, ActionField.FOLDER to "Big")),
            many,
            null
        )

        val expected = Outcome.Failure(ActionProblem.TooManyNotes(11, 10))
        assertEquals(expected, checked)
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
            listOf("road-trip", "Trips/Lisbon.md"),
            listOf(
                checked.value.first().tag,
                checked.value
                    .last()
                    .notes
                    .single()
                    .value
            )
        )
    }

    @Test
    fun `tasks that read alike and differ are several, identical lines one, and Markdown is no word`() {
        val written = listOf("Call mom", "Call dentist", "Water plants", "Water plants", "Pay **rent**")

        val tasks = written.map {
            NoteTask(0, 0, it, false)
        }

        assertEquals(
            listOf<Any>(
                TaskMatch.Several(listOf("Call mom", "Call dentist")),
                TaskMatch.One(tasks[2]),
                TaskMatch.One(tasks[4]),
                TaskMatch.None
            ),
            listOf("call", "water plants", "Pay rent 📅 2027-01-05", "gym").map {
                TaskMatch.of(tasks, it)
            }
        )
    }

    @Test
    fun `words cut inside another word never name a task or a line`() {
        val tasks = listOf("Steak", "Recall invoice", "Brew tea").map {
            NoteTask(0, 0, it, false)
        }

        val lines = listOf("Current balance: 40", "- Pay rent")

        assertEquals(
            listOf<Any>(
                TaskMatch.One(tasks[2]),
                TaskMatch.None,
                LineMatch.One(1, "- Pay rent"),
                LineMatch.None
            ),
            listOf(
                TaskMatch.of(tasks, "tea"),
                TaskMatch.of(tasks, "call"),
                LineMatch.of(lines, "rent"),
                LineMatch.of(lines, "bal")
            )
        )
    }

    // The third review of 2026-12-20: a name written as a link with a label ("[[Arepas|mine]]") or with its
    // extension inside the brackets ("[[Arepas.md]]") was looked for as written, and no note was found.
    @Test
    fun `a name the model writes as a wiki link is the note it links to`() {
        val names = VaultNames(listOf(entry("Recipes/Arepas.md")), null)

        assertEquals(
            List(3) { "Recipes/Arepas.md" },
            listOf("[[Arepas]]", "[[Arepas|mine]]", "[[Arepas.md]]").map {
                runCatching { names.noteOf(it).value }.getOrNull()
            }
        )
    }

    // Dev, 2026-11-24: the Gemma E4B could only write "Payouts v2" as "Payout s v2", and no call found the note.
    @Test
    fun `a name split or joined by the model is the one note of the same letters, and two such notes are none`() {
        val names = VaultNames(
            listOf("Projects/Payouts v2.md", "Ideas/A B.md", "Ideas/AB.md").map {
                entry(it)
            },
            null
        )

        val found = listOf("Projects/Payout s v2", "Payout s v2", "a-b").map {
            runCatching { names.noteOf(it).value }.getOrNull()
        }

        assertEquals(
            listOf("Projects/Payouts v2.md", "Projects/Payouts v2.md", null),
            found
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
