package app.notekea.feature.chat.domain

import app.notekea.core.common.Outcome
import app.notekea.core.notes.domain.Gate
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionRunner
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.DonePlan
import app.notekea.feature.chat.domain.actions.FoundNotes

class FakeActionRunner : ActionRunner {
    val asked = mutableListOf<ActionStep>()
    val searched = mutableListOf<Collection<NoteEntry>>()
    val ran = mutableListOf<List<ActionStep>>()
    val undone = mutableListOf<DonePlan>()
    val themes = mutableListOf<String>()
    var found = FoundNotes()
    var done = DonePlan(1)

    var problem: ActionProblem? = null

    var refusal: ActionProblem? = null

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
