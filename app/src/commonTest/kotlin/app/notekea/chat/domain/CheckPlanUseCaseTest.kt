package app.notekea.chat.domain

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.ActionProblem
import app.notekea.chat.domain.plan.CheckPlanUseCase
import app.notekea.chat.domain.plan.PlannedStep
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
        entry(path = "Recipes/Arepas.md", metadata = tags("food")),
        entry(path = "Recipes/Pancakes.md"),
        entry(path = "Books/Dune.md", metadata = tags("book")),
        entry(path = "Home.md")
    )

    private fun checked(vararg steps: PlannedStep, open: String? = null) = check(
        steps = steps.toList(),
        notes = notes,
        openNote = open?.let { RelativePath(value = it) }
    )

    @Test
    fun `notes are found by their names, a folder or a tag stands for its notes, this note is the open one`() {
        val result = checked(
            PlannedStep(
                kind = ActionKind.ADD_TAG,
                fields = mapOf(ActionField.FOLDER to "recipes", ActionField.TAG to "#food")
            ),
            PlannedStep(
                kind = ActionKind.SET_PROPERTY,
                fields = mapOf(
                    ActionField.NOTE to "dune",
                    ActionField.PROPERTY to "rating",
                    ActionField.VALUE to "5"
                )
            ),
            PlannedStep(
                kind = ActionKind.BOOKMARK,
                fields = mapOf(ActionField.NOTE to "this note")
            ),
            open = "Home.md"
        ) as Outcome.Success

        assertEquals(
            expected = listOf(
                listOf("Recipes/Arepas.md", "Recipes/Pancakes.md") to "food",
                listOf("Books/Dune.md") to null,
                listOf("Home.md") to null
            ),
            actual = result.value.map { step ->
                step.notes.map { it.value } to step.tag
            }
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
        ).map { entry(path = it) }

        fun checkedOf(kind: ActionKind, vararg fields: Pair<ActionField, String>) = check(
            steps = listOf(
                PlannedStep(
                    kind = kind,
                    fields = fields.toMap()
                )
            ),
            notes = shared,
            openNote = null
        )

        assertEquals(
            expected = listOf(
                Outcome.Failure(
                    error = ActionProblem.SharedName(
                        name = "Budget 2026",
                        paths = listOf("Home/Budget 2026", "Work/Budget 2026")
                    )
                ),
                Outcome.Failure(
                    error = ActionProblem.SharedName(
                        name = "Archive",
                        paths = listOf("2025/Archive", "2026/Archive")
                    )
                ),
                true
            ),
            actual = listOf(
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
                kind = ActionKind.CREATE_NOTE,
                fields = mapOf(ActionField.TITLE to "Budget", ActionField.FOLDER to "Recipes")
            ),
            PlannedStep(
                kind = ActionKind.SET_PROPERTY,
                fields = mapOf(
                    ActionField.NOTE to "Budget",
                    ActionField.PROPERTY to "status",
                    ActionField.VALUE to "todo"
                )
            )
        ) as Outcome.Success

        assertEquals(
            expected = listOf("Recipes/Budget.md"),
            actual = result.value[1].notes.map { it.value }
        )
    }

    // The developer's smoke of 2026-12-14: every folder Notekea makes is named in lowercase; the vault's keep theirs.
    @Test
    fun `a folder the chat makes is named in lowercase, in a folder of the vault as it is named`() {
        val made = checked(
            PlannedStep(
                kind = ActionKind.CREATE_NOTE,
                fields = mapOf(ActionField.TITLE to "Budget", ActionField.FOLDER to "recipes/Sweet Things")
            )
        ) as Outcome.Success

        assertEquals(
            expected = RelativePath(value = "Recipes/sweet things"),
            actual = made.value.single().folder
        )
    }

    @Test
    fun `a folder made by an earlier step can be moved into, and an unknown note stops the plan`() {
        val moved = checked(
            PlannedStep(
                kind = ActionKind.CREATE_FOLDER,
                fields = mapOf(ActionField.FOLDER to "Archive")
            ),
            PlannedStep(
                kind = ActionKind.MOVE,
                fields = mapOf(ActionField.NOTE to "Pancakes", ActionField.TARGET to "archive")
            )
        ) as Outcome.Success

        assertEquals(
            expected = listOf<Any?>(
                RelativePath(value = "archive"),
                Outcome.Failure(error = ActionProblem.UnknownNote(name = "Lasagna")),
                Outcome.Failure(
                    error = ActionProblem.Missing(
                        kind = ActionKind.ADD_TAG,
                        field = ActionField.TAG
                    )
                )
            ),
            actual = listOf(
                moved.value[1].target,
                checked(
                    PlannedStep(
                        kind = ActionKind.OPEN_NOTE,
                        fields = mapOf(ActionField.NOTE to "Lasagna")
                    )
                ),
                checked(
                    PlannedStep(
                        kind = ActionKind.ADD_TAG,
                        fields = mapOf(ActionField.NOTE to "Dune")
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
                kind = ActionKind.ADD_TASK,
                fields = mapOf(ActionField.TEXT to "Buy beans"),
                notes = listOf("Arepas")
            ),
            PlannedStep(
                kind = ActionKind.APPEND_TEXT,
                fields = mapOf(ActionField.TEXT to "More salt."),
                notes = listOf("Dune")
            )
        ) as Outcome.Success

        assertEquals(
            expected = listOf(listOf("Recipes/Arepas.md"), listOf("Books/Dune.md")),
            actual = result.value.map { step ->
                step.notes.map { it.value }
            }
        )
    }

    // The code review of 2026-12-01: the card showed the model's words, so Do it could only find the task by them.
    @Test
    fun `a task to tick is the note's own open task its words mean, or one the plan adds before`() {
        val home = entry(
            path = "Home.md",
            metadata = NoteMetadata.NONE.copy(
                tasks = listOf("Pay rent and utilities", "Call mom").map {
                    NoteTask(stateIndex = 0, endIndex = 0, text = it, isDone = false)
                }
            )
        )

        val result = check(
            steps = listOf(
                PlannedStep(
                    kind = ActionKind.COMPLETE_TASK,
                    fields = mapOf(
                        ActionField.NOTE to "Home",
                        ActionField.TEXT to "pay rent and utilities bill"
                    )
                ),
                PlannedStep(
                    kind = ActionKind.ADD_TASK,
                    fields = mapOf(ActionField.TEXT to "Call mom tonight"),
                    notes = listOf("Home")
                ),
                PlannedStep(
                    kind = ActionKind.COMPLETE_TASK,
                    fields = mapOf(ActionField.NOTE to "Home", ActionField.TEXT to "Call mom tonight")
                )
            ),
            notes = listOf(home),
            openNote = null
        ) as Outcome.Success

        assertEquals(
            expected = listOf("Pay rent and utilities", "Call mom tonight", "Call mom tonight"),
            actual = result.value.map { it.text }
        )
    }
}
