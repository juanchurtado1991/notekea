package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.core.common.Outcome
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionRunner
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.DonePlan
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException

/** A change that breaks ends as one that failed, or its card would say for good that it is being done. */
internal class CaughtRunner(
    private val vaultPath: String,
    private val runner: ActionRunner,
    private val logger: Logger
) {
    suspend fun run(steps: List<ActionStep>, notes: Collection<NoteEntry>): Outcome<DonePlan, ActionProblem> =
        caught(ActionProblem.Broken) { runner.run(vaultPath, steps, notes) }

    suspend fun undo(done: DonePlan): Outcome<Unit, ActionProblem> =
        caught(ActionProblem.CannotUndo) { runner.undo(vaultPath, done) }

    private suspend fun <T> caught(
        problem: ActionProblem,
        change: suspend () -> Outcome<T, ActionProblem>
    ): Outcome<T, ActionProblem> = try {
        change()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (broken: Throwable) {
        logger.e(broken) { BROKEN_MESSAGE }
        Outcome.Failure(problem)
    }

    private companion object {
        const val BROKEN_MESSAGE = "A change of the chat broke"
    }
}
