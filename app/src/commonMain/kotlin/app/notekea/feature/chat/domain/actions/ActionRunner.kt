package app.notekea.feature.chat.domain.actions

import app.notekea.core.common.Outcome
import app.notekea.core.notes.domain.files.NoteEntry

interface ActionRunner {
    suspend fun find(
        vaultPath: String,
        step: ActionStep,
        notes: Collection<NoteEntry>
    ): Outcome<FoundNotes, ActionProblem>

    suspend fun run(
        vaultPath: String,
        steps: List<ActionStep>,
        notes: Collection<NoteEntry>
    ): Outcome<DonePlan, ActionProblem>

    suspend fun setTheme(theme: String): Boolean

    suspend fun undo(vaultPath: String, done: DonePlan): Outcome<Unit, ActionProblem>
}
