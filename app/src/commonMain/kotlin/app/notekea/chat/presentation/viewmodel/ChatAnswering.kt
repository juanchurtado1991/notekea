package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.understand.TurnRouter
import app.notekea.chat.presentation.model.ActionStatus
import app.notekea.chat.presentation.model.ChatEntry

/**
 * Answers a question for [ChatViewModel] through the agent's loop, of the whole vault or the note or folder asked of;
 * talk, help and the overview it hands back are written by the chat's own replies.
 */
internal class ChatAnswering(
    private val keeping: ChatKeeping,
    private val agent: ChatAgent,
    private val router: TurnRouter,
    private val replies: ChatReplies,
    private val host: ChatHost
) {
    /** [entry] answered, the loop working on [task]: their own message, or the request a button they chose words. */
    suspend fun answer(entry: ChatEntry, task: TurnTask) {
        val id = entry.id
        val (asked, follows) = entry.follows?.let { task to it } ?: followedOf(entry, task)

        // The card of the request gone on with, if it still waits, is replaced by the one this turn makes: else "créala"
        // with it waiting is told it was proposed already, and nothing is made.
        val replaced = follows?.takeIf { markOf(it, ActionStatus.PROPOSED, ActionStatus.REPLACED) }
        val history = keeping.historyBefore(id)
        val openNote = entry.place ?: host.activeNote

        // Stopped or failed as much as ended, a turn that made no card of its own leaves the card it replaced
        // waiting, as it was: left Replaced, it would have no Do it and be kept as cancelled.
        try {
            val request = AgentRequest(
                entry,
                asked,
                history,
                keeping.lastNotesBefore(id),
                keeping.lastPropertiesBefore(id),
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
                    host.notes,
                    host.state.value
                        .entryOf(id)
                        ?.spoken
                )

                steps.collect { step -> host.follow(id, step) }
            }
        } finally {
            if (replaced != null) restoreUncarded(id, replaced)
        }
    }

    // The card [replaced] waiting again when the turn of entry [id] made none to take its place; the history kept so.
    private fun restoreUncarded(id: Long, replaced: Long) {
        val made = host.state.value
            .entryOf(id)
            ?.action
        if (made?.status == ActionStatus.PROPOSED) return
        val isRestored = markOf(replaced, ActionStatus.REPLACED, ActionStatus.PROPOSED)
        if (isRestored) keeping.keep()
    }

    // A message that only goes on with the request before it ("créala") is worked on with that
    // request, kept on the entry so the next one goes on with both; never an answer, a button's words or a file. One
    // that asks to keep the answer before it ("ok save that") does what Save as note does. With it, the turn gone on
    // with, null for none. What is typed where options were asked answers them, or is a request of its own.
    private suspend fun followedOf(entry: ChatEntry, task: TurnTask): Pair<TurnTask, Long?> {
        val typed = task.typedReply

        if (typed != null) {
            val answered = router.answeredOf(task.copy(after = task.after.dropLast(1)), typed)
            host.update(entry.id) { it.copy(task = answered) }
            return answered to null
        }

        if (task.choice != null || task.text != entry.question) return task to null
        val earlier = keeping.lastKeptBefore(entry.id)

        // A request that only showed a note is not gone on with: "conecta las notas relacionadas" after "abre la nota
        // de Python" would open it again.
        val going = earlier?.takeUnless { it.action?.isOver == true }

        val asked = searchedOf(entry.question, earlier)
            ?: savedOf(entry.question, earlier)
            ?: router.requestOf(task, going?.task)

        val follows = earlier?.id.takeIf { asked != task }
        host.update(entry.id) { it.copy(task = asked, follows = follows) }
        return asked to follows
    }

    // The steps of the card of turn [id], when it stands as [status].
    private fun stepsOf(status: ActionStatus, id: Long?): List<ActionStep> = id
        ?.let { host.state.value.entryOf(it) }
        ?.action
        ?.takeIf { it.status == status }
        ?.steps
        .orEmpty()

    // The request the web's offer under [earlier] makes, when [message] takes it; else null. "dale" is no word
    // that asks for the web, yet taken as the offer's answer: else the notes are searched again.
    private suspend fun searchedOf(message: String, earlier: ChatEntry?): TurnTask? {
        val offering = earlier?.takeIf { it.canSearchWeb } ?: return null
        val isTaken = router.isSearchTaken(message, offering.task)
        return offering.task.searched().takeIf { isTaken }
    }

    // The request Save as note words for [earlier]'s answer, when [message] asks to keep it; else null.
    private suspend fun savedOf(message: String, earlier: ChatEntry?): TurnTask? {
        val kept = earlier?.takeIf { SavedAnswer.isKeepable(it) } ?: return null
        val isAsked = router.isSaveAsked(message, kept.answer)
        return SavedAnswer.requestOf(message, kept, host.notes.map { it.file.path }).takeIf { isAsked }
    }

    // Entry [id]'s card marked [to], only if it is [from] as it stands now (a Do it may have run meanwhile).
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
