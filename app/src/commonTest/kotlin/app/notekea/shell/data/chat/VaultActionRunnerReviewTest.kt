package app.notekea.shell.data.chat

import app.notekea.core.appearance.domain.ColorTheme
import app.notekea.core.appearance.domain.ThemeMode
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.shell.data.ChatRunnerFixture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class VaultActionRunnerReviewTest {
    private val fixture = ChatRunnerFixture()
    private val notes = listOf(entry(NOTE.value))

    @Test
    fun `a folder is never moved into itself or one of its own folders`() = runTest {
        fixture.operations.existing += PROJECTS

        val into = listOf(PROJECTS, OLD).map { folder ->
            fixture.run(notes, ActionStep(ActionKind.MOVE, folder = PROJECTS, target = folder))
        }

        assertEquals(
            listOf<Any?>(
                listOf(PROJECTS, OLD).map {
                    Outcome.Failure(ActionProblem.UnknownFolder(it.value))
                },
                emptyList<Pair<RelativePath, RelativePath>>()
            ),
            listOf(into, fixture.operations.moves)
        )
    }

    @Test
    fun `a theme is set by its name and a mode by its own, and a name of neither is not done`() = runTest {
        val isForest = fixture.runner.setTheme("dark forest")
        val forest = fixture.appearance.observe().first()
        val isUnknown = fixture.runner.setTheme("darkest")

        val step = fixture.run(notes, ActionStep(ActionKind.SET_THEME, theme = "midnight"))

        assertEquals(
            listOf<Any?>(
                true,
                ColorTheme.FOREST,
                ThemeMode.DARK,
                false,
                Outcome.Failure(ActionProblem.Missing(ActionKind.SET_THEME, ActionField.THEME))
            ),
            listOf(isForest, forest.theme, forest.mode, isUnknown, step)
        )
    }

    @Test
    fun `a note changed while the chat wrote it is left alone and the plan is not said done`() = runTest {
        fixture.store.texts[NOTE] = "Theirs, written meanwhile\n"
        fixture.store.staleReads += "# Plan\n"

        val appended = fixture.run(notes, ActionStep(ActionKind.APPEND_TEXT, listOf(NOTE), text = "Mine"))

        assertEquals(
            listOf<Any?>(Outcome.Failure(ActionProblem.NoteChanged("Plan")), "Theirs, written meanwhile\n"),
            listOf(appended, fixture.store.texts[NOTE])
        )
    }

    @Test
    fun `a note the disk refuses is said not written, not changed meanwhile`() = runTest {
        fixture.store.texts[NOTE] = "# Plan\n"
        fixture.store.refused += NOTE

        val appended = fixture.run(notes, ActionStep(ActionKind.APPEND_TEXT, listOf(NOTE), text = "Mine"))

        assertEquals(
            listOf<Any?>(Outcome.Failure(ActionProblem.NotWritten("Plan")), "# Plan\n"),
            listOf(appended, fixture.store.texts[NOTE])
        )
    }

    @Test
    fun `a note renamed to its own name moves nothing and leaves Undo nothing to move back`() = runTest {
        fixture.operations.existing += NOTE

        val renamed = fixture.run(notes, ActionStep(ActionKind.RENAME, listOf(NOTE), title = "Plan"))

        val done = (renamed as Outcome.Success).value
        val undone = fixture.runner.undo(ChatRunnerFixture.VAULT, done)

        assertEquals(
            listOf<Any?>(
                emptyList<Pair<RelativePath, RelativePath>>(),
                emptyList<Pair<RelativePath, RelativePath>>(),
                Outcome.Success(Unit)
            ),
            listOf(done.moved, fixture.operations.moves, undone)
        )
    }

    private companion object {
        val NOTE = RelativePath("Projects/Plan.md")
        val PROJECTS = RelativePath("Projects")
        val OLD = RelativePath("Projects/Old")
    }
}
