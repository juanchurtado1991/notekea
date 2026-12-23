package app.notekea.chat.domain

import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionRunner
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.DonePlan
import app.notekea.chat.domain.actions.FoundNotes
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.Gate
import app.notekea.core.notes.domain.NoteEntry

/**
 * [ActionRunner] that keeps what it was asked: the finds [asked] and the notes [searched], the steps [ran] once
 * past the [gate], the plans [undone], the [themes] set.
 */
class FakeActionRunner : ActionRunner {
    val asked = mutableListOf<ActionStep>()
    val searched = mutableListOf<Collection<NoteEntry>>()
    val ran = mutableListOf<List<ActionStep>>()
    val undone = mutableListOf<DonePlan>()
    val themes = mutableListOf<String>()
    var found = FoundNotes()
    var done = DonePlan(1)

    // A find that fails with it, when set.
    var problem: ActionProblem? = null

    // A run that fails with it, when set.
    var refusal: ActionProblem? = null

    // What a run goes through, as the disk takes its time.
    val gate = Gate()

    override suspend fun find(
        vaultPath: String,
        step: ActionStep,
        notes: Collection<NoteEntry>
    ): Outcome<FoundNotes, ActionProblem> {
        asked += step
        searched += notes
        return problem?.let { Outcome.Failure(it) } ?: Outcome.Success(found)
    }

    override suspend fun run(
        vaultPath: String,
        steps: List<ActionStep>,
        notes: Collection<NoteEntry>
    ): Outcome<DonePlan, ActionProblem> {
        gate.pass()
        ran += steps
        return refusal?.let { Outcome.Failure(it) } ?: Outcome.Success(done)
    }

    override suspend fun setTheme(theme: String): Boolean {
        themes += theme
        return true
    }

    override suspend fun undo(vaultPath: String, done: DonePlan): Outcome<Unit, ActionProblem> {
        undone += done
        return Outcome.Success(Unit)
    }
}
