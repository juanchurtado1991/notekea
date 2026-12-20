package app.notekea.shell.data

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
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

    private companion object {
        val NOTE = RelativePath(value = "Projects/Plan.md")
        val PROJECTS = RelativePath(value = "Projects")
        val OLD = RelativePath(value = "Projects/Old")
    }
}
