package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.ChatExchange
import app.notekea.chat.presentation.model.ActionStatus
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * A question answered for [ChatViewModel]: worked on by the agent's loop, of the whole vault or of the note or folder
 * it was asked of; talk, help and the overview the loop hands back are written by the chat's own replies.
 */
internal class ChatAnswering(
    private val keeping: ChatKeeping,
    private val agent: ChatAgent,
    private val replies: ChatReplies,
    private val host: ChatHost
) {
    /** [entry] answered, the loop working on [task]: their own message, or the request a button they chose words. */
    suspend fun answer(entry: ChatEntry, task: String) {
        val id = entry.id
        val asked = followedOf(entry = entry, task = task)
        val replaced = if (asked != task) replacedBefore(id = id) else null
        val history = keeping.historyBefore(id = id)
        val openNote = entry.place ?: host.activeNote

        // Review 2026-12-11: put back in a finally, so a Stop or a failed turn does not leave the card replaced by
        // one never made.
        try {
            workOn(entry = entry, task = asked, history = history, openNote = openNote)
        } finally {
            if (replaced != null) putBackUnlessCarded(id = id, replaced = replaced)
        }
    }

    private suspend fun workOn(
        entry: ChatEntry,
        task: String,
        history: List<ChatExchange>,
        openNote: RelativePath?
    ) {
        val id = entry.id

        val reply = agent.takeOver(
            id = id,
            task = task,
            message = entry.question,
            notes = host.notes,
            history = history,
            lastNotes = keeping.lastNotesBefore(id = id),
            lastProperties = keeping.lastPropertiesBefore(id = id),
            openNote = openNote,
            scope = notesOf(entry.scope, host.notes, openNote)
        )

        if (reply != null) {
            val steps = replies.stepsFor(
                reply = reply,
                message = entry.question,
                history = history,
                notes = host.notes
            )

            steps.collect { step -> host.follow(id, step) }
        }
    }

    // A turn that made no card of its own leaves the card it replaced waiting, as it was.
    private fun putBackUnlessCarded(id: Long, replaced: Long) {
        val made = host.state.value.entries.firstOrNull { it.id == id }?.action
        val isCarded = made?.status == ActionStatus.PROPOSED
        if (!isCarded) markOf(replaced, from = ActionStatus.REPLACED, to = ActionStatus.PROPOSED)
    }

    // A message that only goes on with the request before it ("créala", dogfood 2026-12-08) is worked on with that
    // request, kept on the entry so the next one goes on with both; never an answer, a button's words or a file.
    private suspend fun followedOf(entry: ChatEntry, task: String): String {
        if (task != entry.question) return task
        val earlier = keeping.lastKeptBefore(id = entry.id)
        val asked = agent.requestOf(message = task, earlier = earlier?.task)
        if (asked != task) host.update(entry.id) { it.copy(task = asked) }
        return asked
    }

    // The card of the request entry [id] goes on with, if it still waits, is replaced by the one this turn makes:
    // "créala" with it waiting was told it was proposed already, and nothing was made (the Mac probe, 2026-12-08).
    // Its id, or null when it waits no more (done meanwhile, or none).
    private fun replacedBefore(id: Long): Long? {
        val earlier = keeping.lastKeptBefore(id = id) ?: return null

        val isReplaced = markOf(
            id = earlier.id,
            from = ActionStatus.PROPOSED,
            to = ActionStatus.REPLACED
        )

        return earlier.id.takeIf { isReplaced }
    }

    // Entry [id]'s card marked [to], only if it is [from] as it stands now (a Do it may have run meanwhile).
    private fun markOf(id: Long, from: ActionStatus, to: ActionStatus): Boolean {
        var isMarked = false

        host.update(id) { now ->
            val action = now.action?.takeIf { it.status == from }
            isMarked = action != null
            if (action == null) now else now.copy(action = action.copy(status = to))
        }

        return isMarked
    }
}
