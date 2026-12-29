package app.notekea.chat.domain.actions

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteFixtures.tags
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.tasks.NoteTask
import kotlin.test.Test
import kotlin.test.assertEquals

/** A plan checked against the vault: names found as a person writes them, folders and tags expanded, gaps refused. */
class CheckPlanUseCaseTest {
    private val check = CheckPlanUseCase()

    private val notes = listOf(
        entry("Recipes/Arepas.md", metadata = tags("food")),
        entry("Recipes/Pancakes.md"),
        entry("Books/Dune.md", metadata = tags("book")),
        entry("Home.md")
    )

    private fun checked(vararg steps: PlannedStep, open: String? = null) = check(
        steps.toList(),
        notes,
        open?.let { RelativePath(it) }
    )

    @Test
    fun `notes are found by their names, a folder or a tag stands for its notes, this note is the open one`() {
        val result = checked(
            PlannedStep(
                ActionKind.ADD_TAG,
                mapOf(ActionField.FOLDER to "recipes", ActionField.TAG to "#food")
            ),
            PlannedStep(
                ActionKind.SET_PROPERTY,
                mapOf(
                    ActionField.NOTE to "dune",
                    ActionField.PROPERTY to "rating",
                    ActionField.VALUE to "5"
                )
            ),
            PlannedStep(
                ActionKind.BOOKMARK,
                mapOf(ActionField.NOTE to "this note")
            ),
            open = "Home.md"
        ) as Outcome.Success

        assertEquals(
            listOf(
                listOf("Recipes/Arepas.md", "Recipes/Pancakes.md") to "food",
                listOf("Books/Dune.md") to null,
                listOf("Home.md") to null
            ),
            result.value.map { step ->
                step.notes.map { it.value } to step.tag
            }
        )
    }

    // "Esta nota" was one of five names of the open note: a note called so could not be changed.
    @Test
    fun `the open note has one name, and a note called by it or by its words in another language is itself`() {
        val home = RelativePath("Home.md")
        val titles = listOf("This note", "Esta nota", "Diese Notiz").map { RelativePath("$it.md") }

        fun bookmarked(name: String, notes: List<RelativePath>): List<RelativePath>? {
            val step = PlannedStep(ActionKind.BOOKMARK, mapOf(ActionField.NOTE to name))
            val result = check(listOf(step), notes.map { entry(it.value) }, home)
            return (result as? Outcome.Success)?.value?.single()?.notes
        }

        assertEquals(
            titles.map { listOf(it) } + listOf(listOf(home), null),
            titles.map { bookmarked(it.nameWithoutExtension, titles + home) } +
                listOf(bookmarked("This note", listOf(home)), bookmarked("diese Notiz", listOf(home)))
        )
    }

    @Test
    fun `a note, a chart and a folder are found whichever way their accents are written`() {
        val cafe = RelativePath("Trips/Me\u0301xico/Cafe\u0301.md")
        val chart = RelativePath("Trips/Me\u0301xico/Rutas a\u0301reas.canvas")

        val result = check(
            listOf(
                PlannedStep(ActionKind.BOOKMARK, mapOf(ActionField.NOTE to "caf\u00E9")),
                PlannedStep(
                    ActionKind.LINK_NOTES,
                    mapOf(ActionField.NOTE to "Trips/M\u00E9xico/Caf\u00E9", ActionField.TARGET to "rutas \u00E1reas")
                ),
                PlannedStep(ActionKind.ADD_TAG, mapOf(ActionField.FOLDER to "m\u00E9xico", ActionField.TAG to "trip"))
            ),
            listOf(entry(cafe.value)),
            null,
            charts = listOf(chart)
        )

        assertEquals(
            listOf(cafe to null, cafe to chart, cafe to null),
            result.valueOrNull()?.map { it.notes.single() to it.target }
        )
    }

    // The review of 2026-12-19 (T3): a name two notes or folders share went to the first of them, unasked.
    @Test
    fun `a name notes or folders share is refused with their paths, never the first of them taken`() {
        val shared = listOf(
            "Home/Budget 2026.md",
            "Work/Budget 2026.md",
            "2025/Archive/Old.md",
            "2026/Archive/New.md",
            "Retro.md"
        ).map { entry(it) }

        fun checkedOf(kind: ActionKind, vararg fields: Pair<ActionField, String>) = check(
            listOf(
                PlannedStep(
                    kind,
                    fields.toMap()
                )
            ),
            shared,
            null
        )

        assertEquals(
            listOf(
                Outcome.Failure(
                    ActionProblem.SharedName(
                        "Budget 2026",
                        listOf("Home/Budget 2026", "Work/Budget 2026")
                    )
                ),
                Outcome.Failure(
                    ActionProblem.SharedName(
                        "Archive",
                        listOf("2025/Archive", "2026/Archive")
                    )
                ),
                true
            ),
            listOf(
                checkedOf(
                    ActionKind.LINK_NOTES,
                    ActionField.NOTE to "Retro",
                    ActionField.TARGET to "Budget 2026"
                ),
                checkedOf(
                    ActionKind.MOVE,
                    ActionField.NOTE to "Retro",
                    ActionField.TARGET to "Archive"
                ),
                checkedOf(
                    ActionKind.APPEND_TEXT,
                    ActionField.NOTE to "Work/Budget 2026",
                    ActionField.TEXT to "- rent"
                ) is Outcome.Success
            )
        )
    }

    @Test
    fun `a note made by an earlier step can be named by a later one`() {
        val result = checked(
            PlannedStep(
                ActionKind.CREATE_NOTE,
                mapOf(ActionField.TITLE to "Budget", ActionField.FOLDER to "Recipes")
            ),
            PlannedStep(
                ActionKind.SET_PROPERTY,
                mapOf(
                    ActionField.NOTE to "Budget",
                    ActionField.PROPERTY to "status",
                    ActionField.VALUE to "todo"
                )
            )
        ) as Outcome.Success

        assertEquals(
            listOf("Recipes/Budget.md"),
            result.value[1].notes.map { it.value }
        )
    }

    // The developer's smoke of 2026-12-14: every folder Notekea makes is named in lowercase; the vault's keep theirs.
    @Test
    fun `a folder the chat makes is named in lowercase, in a folder of the vault as it is named`() {
        val made = checked(
            PlannedStep(
                ActionKind.CREATE_NOTE,
                mapOf(ActionField.TITLE to "Budget", ActionField.FOLDER to "recipes/Sweet Things")
            )
        ) as Outcome.Success

        assertEquals(
            RelativePath("Recipes/sweet things"),
            made.value.single().folder
        )
    }

    @Test
    fun `a folder made by an earlier step can be moved into, and an unknown note stops the plan`() {
        val moved = checked(
            PlannedStep(
                ActionKind.CREATE_FOLDER,
                mapOf(ActionField.FOLDER to "Archive")
            ),
            PlannedStep(
                ActionKind.MOVE,
                mapOf(ActionField.NOTE to "Pancakes", ActionField.TARGET to "archive")
            )
        ) as Outcome.Success

        assertEquals(
            listOf<Any?>(
                RelativePath("archive"),
                Outcome.Failure(ActionProblem.UnknownNote("Lasagna")),
                Outcome.Failure(
                    ActionProblem.Missing(
                        ActionKind.ADD_TAG,
                        ActionField.TAG
                    )
                )
            ),
            listOf(
                moved.value[1].target,
                checked(
                    PlannedStep(
                        ActionKind.OPEN_NOTE,
                        mapOf(ActionField.NOTE to "Lasagna")
                    )
                ),
                checked(
                    PlannedStep(
                        ActionKind.ADD_TAG,
                        mapOf(ActionField.NOTE to "Dune")
                    )
                )
            )
        )
    }

    // Agent eval of 2026-11-11: "add a task to buy beans to the recipe…" named the note in the step's list, and the
    // task was planned for today's note instead.
    @Test
    fun `a task or a text for one note may name it in the step's list`() {
        val result = checked(
            PlannedStep(
                ActionKind.ADD_TASK,
                mapOf(ActionField.TEXT to "Buy beans"),
                listOf("Arepas")
            ),
            PlannedStep(
                ActionKind.APPEND_TEXT,
                mapOf(ActionField.TEXT to "More salt."),
                listOf("Dune")
            )
        ) as Outcome.Success

        assertEquals(
            listOf(listOf("Recipes/Arepas.md"), listOf("Books/Dune.md")),
            result.value.map { step ->
                step.notes.map { it.value }
            }
        )
    }

    // The code review of 2026-12-01: the card showed the model's words, so Do it could only find the task by them.
    // Until 2026-12-29 "pay rent and utilities bill" meant this task too; so did "pay rent and utilities" mean "Pay
    // rent", and nothing in the words tells the two apart: words the task does not hold are of another.
    @Test
    fun `a task to tick is the note's own open task its words mean, or one the plan adds before`() {
        val home = entry(
            "Home.md",
            metadata = NoteMetadata.NONE.copy(
                tasks = listOf("Pay rent and utilities", "Call mom").map {
                    NoteTask(0, 0, it, false)
                }
            )
        )

        val result = check(
            steps = listOf(
                PlannedStep(
                    ActionKind.COMPLETE_TASK,
                    mapOf(
                        ActionField.NOTE to "Home",
                        ActionField.TEXT to "rent and utilities"
                    )
                ),
                PlannedStep(
                    ActionKind.ADD_TASK,
                    mapOf(ActionField.TEXT to "Call mom tonight"),
                    listOf("Home")
                ),
                PlannedStep(
                    ActionKind.COMPLETE_TASK,
                    mapOf(ActionField.NOTE to "Home", ActionField.TEXT to "Call mom tonight")
                )
            ),
            notes = listOf(home),
            openNote = null
        ) as Outcome.Success

        assertEquals(
            listOf("Pay rent and utilities", "Call mom tonight", "Call mom tonight"),
            result.value.map { it.text }
        )
    }

    // The review of 2026-12-28: "mueve la nota a Proyectos" made a second folder beside Projects, and no one was told.
    @Test
    fun `a move goes to a folder the vault has or the plan makes, never to one no one asked to make`() {
        val move = PlannedStep(
            ActionKind.MOVE,
            mapOf(ActionField.NOTE to "Retro", ActionField.TARGET to "Proyectos")
        )

        val folder = PlannedStep(ActionKind.CREATE_FOLDER, mapOf(ActionField.FOLDER to "Proyectos"))
        val notes = listOf("Projects/Site.md", "Retro.md").map { entry(it) }
        val made = check(listOf(folder, move), notes, null) as Outcome.Success

        assertEquals(
            listOf(Outcome.Failure(ActionProblem.UnknownFolder("Proyectos")), RelativePath("proyectos")),
            listOf(check(listOf(move), notes, null), made.value.last().target)
        )
    }

    @Test
    fun `a folder that differs from another in an accent is made when asked for, and is the one named from then on`() {
        val steps = listOf(
            PlannedStep(ActionKind.CREATE_FOLDER, mapOf(ActionField.FOLDER to "Papa")),
            PlannedStep(ActionKind.CREATE_NOTE, mapOf(ActionField.TITLE to "Purée", ActionField.FOLDER to "Papa"))
        )

        val notes = listOf(entry("Pap\u00E1/Birthday.md"))
        val made = check(steps, notes, null).valueOrNull().orEmpty()
        val alone = check(steps.drop(1), notes, null).valueOrNull().orEmpty()

        assertEquals(
            listOf("papa", "papa", "Pap\u00E1").map { RelativePath(it) },
            (made + alone).map { it.folder }
        )
    }

    // Counting took "Projects/Web" for Work/Projects/Web, while a move made a second Projects/Web (2026-12-21).
    @Test
    fun `a folder is named by the last names of its path, and one the vault has is never made again`() {
        val vault = listOf("Work/Projects/Web/Site.md", "Retro.md").map { entry(it) }

        fun placeOf(kind: ActionKind, vararg fields: Pair<ActionField, String>): RelativePath? {
            val step = check(
                listOf(
                    PlannedStep(kind, fields.toMap())
                ),
                vault,
                null
            ).valueOrNull()?.single()

            return step?.target ?: step?.folder
        }

        val moved = placeOf(
            ActionKind.MOVE,
            ActionField.NOTE to "Retro",
            ActionField.TARGET to "projects/web"
        )

        val part = placeOf(
            ActionKind.MOVE,
            ActionField.NOTE to "Retro",
            ActionField.TARGET to "jects"
        )

        val made = placeOf(ActionKind.CREATE_FOLDER, ActionField.FOLDER to "Projects/Web")
        val shown = placeOf(ActionKind.SHOW_TASKS, ActionField.FOLDER to "Projects/Web")

        val web = RelativePath("Work/Projects/Web")

        assertEquals(
            listOf(web, null, web, web),
            listOf(moved, part, made, shown)
        )
    }

    @Test
    fun `a document renamed keeps its extension, written in the new name or not`() {
        val titles = listOf("Contract", "Contract.pdf", "v2.0 Contract").map { title ->
            val checked = check(
                listOf(
                    PlannedStep(
                        ActionKind.RENAME,
                        mapOf(ActionField.NOTE to "Papers/scan.pdf", ActionField.TITLE to title)
                    )
                ),
                listOf(entry("Papers/scan.pdf")),
                null
            )

            (checked as Outcome.Success).value.single().title
        }

        assertEquals(
            listOf("Contract.pdf", "Contract.pdf", "v2.0 Contract.pdf"),
            titles
        )
    }
}
