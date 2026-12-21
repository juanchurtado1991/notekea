package app.notekea.shell.data

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.core.appearance.domain.ColorTheme
import app.notekea.core.appearance.domain.ThemeMode
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The chat's changes as the code review of 2026-12-20 found them done: each one as the rest of the app does it. */
class VaultActionRunnerReviewTest {
    private val fixture = ChatRunnerFixture()
    private val notes = listOf(entry(path = NOTE.value))

    @Test
    fun `a folder is never moved into itself or one of its own folders`() = runTest {
        fixture.operations.existing += PROJECTS

        val into = listOf(PROJECTS, OLD).map { folder ->
            fixture.run(
                notes,
                ActionStep(kind = ActionKind.MOVE, folder = PROJECTS, target = folder)
            )
        }

        assertEquals(
            expected = listOf<Any?>(
                listOf(PROJECTS, OLD).map {
                    Outcome.Failure(ActionProblem.UnknownFolder(it.value))
                },
                emptyList<Pair<RelativePath, RelativePath>>()
            ),
            actual = listOf(into, fixture.operations.moves)
        )
    }

    @Test
    fun `a theme is set by its name and a mode by its own, and a name of neither is not done`() =
        runTest {
            val isForest = fixture.runner.setTheme(theme = "dark forest")
            val forest = fixture.appearance.observe().first()
            val isUnknown = fixture.runner.setTheme(theme = "darkest")

            val step = fixture.run(
                notes,
                ActionStep(kind = ActionKind.SET_THEME, theme = "midnight")
            )

            assertEquals(
                expected = listOf<Any?>(
                    true,
                    ColorTheme.FOREST,
                    ThemeMode.DARK,
                    false,
                    Outcome.Failure(ActionProblem.Missing(ActionKind.SET_THEME, ActionField.THEME))
                ),
                actual = listOf(isForest, forest.theme, forest.mode, isUnknown, step)
            )
        }

    @Test
    fun `a note changed while the chat wrote it is left alone and the plan is not said done`() =
        runTest {
            fixture.store.texts[NOTE] = "Theirs, written meanwhile\n"
            fixture.store.staleReads += "# Plan\n"

            val appended = fixture.run(
                notes,
                ActionStep(kind = ActionKind.APPEND_TEXT, notes = listOf(NOTE), text = "Mine")
            )

            assertEquals(
                expected = listOf<Any?>(
                    Outcome.Failure(error = ActionProblem.NoteChanged(name = "Plan")),
                    "Theirs, written meanwhile\n"
                ),
                actual = listOf(appended, fixture.store.texts[NOTE])
            )
        }

    // The audit of 2026-12-21: a write the disk refused was said to be a note changed meanwhile.
    @Test
    fun `a note the disk refuses is said not written, not changed meanwhile`() = runTest {
        fixture.store.texts[NOTE] = "# Plan\n"
        fixture.store.refused += NOTE

        val appended = fixture.run(
            notes,
            ActionStep(kind = ActionKind.APPEND_TEXT, notes = listOf(NOTE), text = "Mine")
        )

        assertEquals(
            expected = listOf<Any?>(
                Outcome.Failure(error = ActionProblem.NotWritten(name = "Plan")),
                "# Plan\n"
            ),
            actual = listOf(appended, fixture.store.texts[NOTE])
        )
    }

    // The code review of 2026-12-20 (X8): a rename to the name it had was kept as a move, which Undo then could
    // not make, and said undone it was not.
    @Test
    fun `a note renamed to its own name moves nothing and leaves Undo nothing to move back`() =
        runTest {
            fixture.operations.existing += NOTE

            val renamed = fixture.run(
                notes,
                ActionStep(kind = ActionKind.RENAME, notes = listOf(NOTE), title = "Plan")
            )

            val done = (renamed as Outcome.Success).value
            val undone = fixture.runner.undo(vaultPath = ChatRunnerFixture.VAULT, done = done)

            assertEquals(
                expected = listOf<Any?>(
                    emptyList<Pair<RelativePath, RelativePath>>(),
                    emptyList<Pair<RelativePath, RelativePath>>(),
                    Outcome.Success(Unit)
                ),
                actual = listOf(done.moved, fixture.operations.moves, undone)
            )
        }

    private companion object {
        val NOTE = RelativePath(value = "Projects/Plan.md")
        val PROJECTS = RelativePath(value = "Projects")
        val OLD = RelativePath(value = "Projects/Old")
    }
}
