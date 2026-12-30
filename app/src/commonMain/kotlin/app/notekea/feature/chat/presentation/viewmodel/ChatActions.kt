package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionRunner
import app.notekea.feature.chat.domain.actions.NewNotePlace
import app.notekea.feature.chat.presentation.model.ActionStatus
import app.notekea.feature.chat.presentation.model.ChatAction
import app.notekea.feature.chat.presentation.model.ChatEffect
import app.notekea.feature.chat.presentation.model.ChatEntry
import app.notekea.feature.chat.presentation.model.ChatIntent

internal class ChatActions(
    vaultPath: String,
    actionRunner: ActionRunner,
    private val host: ChatHost
) {
    private val runner = CaughtRunner(vaultPath, actionRunner, host.logger)
    private val undoing = mutableSetOf<Long>()

    suspend fun confirm(entry: ChatEntry) {
        entry.proposed?.let { carryOut(entry, it) }
    }

    suspend fun confirmOnDay(entry: ChatEntry, note: RelativePath?) {
        val asking = entry.proposed ?: return
        val day = asking.unclearDay?.day ?: return
        carryOut(entry, asking.copy(steps = asking.steps.map { it.onDay(day, note) }))
    }

    private suspend fun carryOut(entry: ChatEntry, proposed: ChatAction) {
        if (proposed.chosen.isEmpty()) return

        val action = proposed.copy(steps = proposed.chosen, left = emptySet(), problem = null)

        host.update(entry.id) { it.copy(action = action.copy(ActionStatus.RUNNING)) }

        when (
            val done = runner.run(action.steps, host.notes)
        ) {
            is Outcome.Success -> {
                host.update(entry.id) {
                    it.copy(action = action.copy(ActionStatus.DONE, done = done.value))
                }

                done.value.opened?.let { host.emit(ChatEffect.Open(it)) }

                action
                    .steps
                    .filter {
                        !it.kind.isConfirmed && it.kind != ActionKind.SET_THEME
                    }.forEach { host.emit(ChatEffect.Show(it)) }
            }

            is Outcome.Failure -> {
                val isAsked = done.error is ActionProblem.DayUnclear
                val status = if (isAsked) ActionStatus.PROPOSED else ActionStatus.FAILED

                host.update(entry.id) {
                    it.copy(action = action.copy(status, problem = done.error))
                }
            }
        }
    }

    fun place(intent: ChatIntent.OnActionPlace) {
        val entry = host.state.value.entryOf(intent.id)

        val action = entry?.proposed ?: return

        val placed = NewNotePlace.placed(action.steps, intent.step, intent.folder)

        host.update(entry.id) { it.copy(action = action.copy(steps = placed)) }
    }

    fun toggle(intent: ChatIntent.OnActionStepToggle) {
        val entry = host.state.value.entryOf(intent.id)
        val action = entry?.proposed ?: return

        host.update(entry.id) { it.copy(action = action.toggled(intent.step)) }
    }

    fun cancel(entry: ChatEntry) {
        val action = entry.proposed ?: return
        host.update(entry.id) { it.copy(action = action.copy(ActionStatus.CANCELLED)) }
    }

    // The card is read as it is now; a second Undo while one runs would undo the plan twice.
    suspend fun undo(entry: ChatEntry) {
        val action = host.state.value
            .entryOf(entry.id)
            ?.action ?: return

        val done = action.done?.takeIf { action.status == ActionStatus.DONE } ?: return

        if (!undoing.add(entry.id)) return

        val undone = try {
            runner.undo(done)
        } finally {
            undoing -= entry.id
        }

        val after = when (undone) {
            is Outcome.Success -> action.copy(ActionStatus.UNDONE)
            is Outcome.Failure -> action.copy(ActionStatus.FAILED, problem = undone.error)
        }

        host.update(entry.id) { it.copy(action = after) }
    }
}
