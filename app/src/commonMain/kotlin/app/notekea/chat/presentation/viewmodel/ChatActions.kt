package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionRunner
import app.notekea.chat.domain.actions.NewNotePlace
import app.notekea.chat.presentation.model.ActionStatus
import app.notekea.chat.presentation.model.ChatEffect
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.toggled
import app.notekea.core.notes.domain.NoteEntry

/** The action card for [ChatViewModel]: its steps left out or placed, Do it, Cancel and Undo. */
internal class ChatActions(
    private val vaultPath: String,
    private val actionRunner: ActionRunner,
    private val host: ChatHost
) {
    private val undoing = mutableSetOf<Long>()

    /** Do it: the card's steps are carried out; the first note made opens. */
    suspend fun confirm(entry: ChatEntry, notes: Collection<NoteEntry>) {
        val proposed = entry.proposed ?: return
        if (proposed.chosen.isEmpty()) return

        // What was left out is gone from the card once Do it is pressed: it shows what was made, and Undo undoes it.
        val action = proposed.copy(steps = proposed.chosen, left = emptySet())

        host.update(entry.id) { it.copy(action = action.copy(ActionStatus.RUNNING)) }

        when (
            val done = actionRunner.run(vaultPath, action.steps, notes)
        ) {
            is Outcome.Success -> {
                host.update(entry.id) {
                    it.copy(
                        action = action.copy(ActionStatus.DONE, done = done.value)
                    )
                }

                done.value.opened?.let { host.emit(ChatEffect.Open(it)) }

                action
                    .steps
                    .filter {
                        !it.kind.isConfirmed && it.kind != ActionKind.SET_THEME
                    }.forEach { host.emit(ChatEffect.Show(it)) }
            }

            is Outcome.Failure -> {
                host.update(entry.id) {
                    it.copy(
                        action = action.copy(ActionStatus.FAILED, problem = done.error)
                    )
                }
            }
        }
    }

    /** The card's step [step] creates its note in [folder], while the card still waits for Do it. */
    fun place(intent: ChatIntent.OnActionPlace) {
        val entry = host.state.value.entryOf(intent.id)

        val action = entry?.proposed ?: return

        val placed = action.steps.mapIndexed { index, planned ->
            val isPlaced = index == intent.step && NewNotePlace.isChosenFor(planned)

            if (isPlaced) {
                NewNotePlace.placed(planned, intent.folder)
            } else {
                planned
            }
        }

        host.update(entry.id) { it.copy(action = action.copy(steps = placed)) }
    }

    fun toggle(intent: ChatIntent.OnActionStepToggle) {
        val entry = host.state.value.entryOf(intent.id)
        val action = entry?.proposed ?: return

        host.update(entry.id) { it.copy(action = action.copy(left = action.left.toggled(intent.step))) }
    }

    fun cancel(entry: ChatEntry) {
        val action = entry.proposed ?: return
        host.update(entry.id) { it.copy(action = action.copy(ActionStatus.CANCELLED)) }
    }

    // The card is read as it is now, and one undo of it runs: a second Undo while the first runs would undo the plan
    // twice, and say the card it had undone failed.
    suspend fun undo(entry: ChatEntry) {
        val action = host.state.value
            .entryOf(entry.id)
            ?.action ?: return

        val done = action.done?.takeIf { action.status == ActionStatus.DONE } ?: return

        if (!undoing.add(entry.id)) return

        val undone = try {
            actionRunner.undo(vaultPath, done)
        } finally {
            undoing -= entry.id
        }

        // Only what was taken back is said to be: an undo that could not run says so, on the card.
        val after = when (undone) {
            is Outcome.Success -> action.copy(ActionStatus.UNDONE)
            is Outcome.Failure -> action.copy(ActionStatus.FAILED, problem = undone.error)
        }

        host.update(entry.id) { it.copy(action = after) }
    }
}
