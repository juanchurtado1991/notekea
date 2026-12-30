package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.understand.TurnRouter
import app.notekea.feature.chat.presentation.model.ActionStatus
import app.notekea.feature.chat.presentation.model.ChatEntry

internal class ChatAnswering(
    private val keeping: ChatKeeping,
    private val agent: ChatAgent,
    private val router: TurnRouter,
    private val replies: ChatReplies,
    private val host: ChatHost
) {
    suspend fun answer(entry: ChatEntry, task: TurnTask) {
        val id = entry.id
        val (asked, follows) = entry.follows?.let { task to it } ?: followedOf(entry, task)

        // A waiting card is replaced, or "créala" is told it was already proposed and nothing is made.
        val replaced = follows?.takeIf { markOf(it, ActionStatus.PROPOSED, ActionStatus.REPLACED) }
        val history = keeping.historyBefore(id)
        val openNote = entry.place ?: host.activeNote

        // Stopped or failed without a card of its own, the turn leaves the replaced card waiting, else it has no Do it.
        try {
            val request = AgentRequest(
                entry,
                asked,
                history,
                keeping.lastNotesBefore(id),
                keeping.lastPropertiesBefore(id),
                keeping.searchedBefore(id),
                stepsOf(ActionStatus.DONE, follows),
                stepsOf(ActionStatus.REPLACED, replaced),
                openNote,
                notesOf(entry.scope, host.notes, openNote)
            )

            val reply = agent.takeOver(request)

            if (reply != null) {
                val steps = replies.stepsFor(
                    reply,
                    entry.question,
                    history,
                    host.notes
                )

                steps.collect { step -> host.follow(id, step) }
            }
        } finally {
            if (replaced != null) restoreUncarded(id, replaced)
        }
    }

    private fun restoreUncarded(id: Long, replaced: Long) {
        val made = host.state.value
            .entryOf(id)
            ?.action
        if (made?.status == ActionStatus.PROPOSED) return
        val isRestored = markOf(replaced, ActionStatus.REPLACED, ActionStatus.PROPOSED)
        if (isRestored) keeping.keep()
    }

    private suspend fun followedOf(entry: ChatEntry, task: TurnTask): Pair<TurnTask, Long?> {
        val typed = task.typedReply

        if (typed != null) {
            val answered = router.answeredOf(task.copy(after = task.after.dropLast(1)), typed)
            host.update(entry.id) { it.copy(task = answered) }
            return answered to null
        }

        if (task.choice != null || task.text != entry.question) return task to null
        val earlier = keeping.lastKeptBefore(entry.id)

        val going = earlier?.takeUnless { it.action?.isOver == true }

        val asked = searchedOf(entry.question, earlier)
            ?: savedOf(entry.question, earlier)
            ?: router.requestOf(task, going?.taskLeft)

        val follows = earlier?.id.takeIf { asked != task }
        host.update(entry.id) { it.copy(task = asked, follows = follows) }
        return asked to follows
    }

    private fun stepsOf(status: ActionStatus, id: Long?): List<ActionStep> = id
        ?.let { host.state.value.entryOf(it) }
        ?.action
        ?.takeIf { it.status == status }
        ?.chosen
        .orEmpty()

    private suspend fun searchedOf(message: String, earlier: ChatEntry?): TurnTask? {
        val offering = earlier?.takeIf { it.canSearchWeb } ?: return null
        val isTaken = router.isSearchTaken(message, offering.task)
        return offering.task.searched().takeIf { isTaken }
    }

    private suspend fun savedOf(message: String, earlier: ChatEntry?): TurnTask? {
        val kept = earlier?.takeIf { SavedAnswer.isKeepable(it) } ?: return null
        val isAsked = router.isSaveAsked(message, kept.answer)
        return SavedAnswer.requestOf(message, kept, host.notes.map { it.file.path }).takeIf { isAsked }
    }

    private fun markOf(id: Long, from: ActionStatus, to: ActionStatus): Boolean {
        var isMarked = false

        host.update(id) { now ->
            val action = now.action?.takeIf { it.status == from }
            isMarked = action != null
            if (action == null) now else now.copy(action = action.copy(to))
        }

        return isMarked
    }
}
