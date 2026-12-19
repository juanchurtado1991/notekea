package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.loop.web.WebAsked
import app.notekea.chat.presentation.model.ActionStatus
import app.notekea.chat.presentation.model.ChatEntry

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

        // Stopped or failed as much as ended, a turn that made no card of its own leaves the card it replaced
        // waiting, as it was: left Replaced, it had no Do it and was kept as cancelled (the review of 2026-12-19, P2).
        try {
            val reply = agent.takeOver(
                id = id,
                task = asked,
                message = entry.question,
                notes = host.notes,
                history = history,
                lastNotes = keeping.lastNotesBefore(id = id),
                lastProperties = keeping.lastPropertiesBefore(id = id),
                openNote = openNote,
                scope = notesOf(entry.scope, host.notes, openNote),
                done = stepsBefore(id = id, status = ActionStatus.DONE).takeIf {
                    asked != task
                }.orEmpty(),
                waiting = replaced?.let {
                    stepsBefore(id = id, status = ActionStatus.REPLACED)
                }.orEmpty()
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
        } finally {
            if (replaced != null) restoreUncarded(id = id, replaced = replaced)
        }
    }

    // The card [replaced] waiting again when the turn of entry [id] made none to take its place; the history kept so.
    private fun restoreUncarded(id: Long, replaced: Long) {
        val made = host.state.value.entries.firstOrNull { it.id == id }?.action
        if (made?.status == ActionStatus.PROPOSED) return
        val isRestored = markOf(replaced, from = ActionStatus.REPLACED, to = ActionStatus.PROPOSED)
        if (isRestored) keeping.keep()
    }

    // A message that only goes on with the request before it ("créala", dogfood 2026-12-08) is worked on with that
    // request, kept on the entry so the next one goes on with both; never an answer, a button's words or a file. One
    // that asks to keep the answer before it ("ok save that") does what Save as note does (the developer, 2026-12-10).
    private suspend fun followedOf(entry: ChatEntry, task: String): String {
        if (task != entry.question) return task
        val earlier = keeping.lastKeptBefore(id = entry.id)

        // "conecta las notas relacionadas" after "abre la nota de Python" opened it again (the developer, 2026-12-14).
        val going = earlier?.takeUnless { it.action?.isOver == true }

        val asked = searchedOf(task = task, earlier = earlier)
            ?: savedOf(task = task, earlier = earlier)
            ?: agent.requestOf(message = task, earlier = going?.task)

        if (asked != task) host.update(entry.id) { it.copy(task = asked) }
        return asked
    }

    // The steps of the card of the request before [id], when it stands as [status].
    private fun stepsBefore(id: Long, status: ActionStatus): List<ActionStep> = keeping
        .lastKeptBefore(id = id)
        ?.action
        ?.takeIf { it.status == status }
        ?.steps
        .orEmpty()

    // The request the web's offer under [earlier] words, when [task] takes it; else null. "dale" is no word that asks
    // for the web, so the notes were searched again (practice web 3, 4 and 12, 2026-12-15).
    private suspend fun searchedOf(task: String, earlier: ChatEntry?): String? {
        val offering = earlier?.takeIf { it.canSearchWeb } ?: return null
        val isTaken = agent.isSearchTaken(message = task, question = offering.task)
        return WebAsked.offerOf(question = offering.task).takeIf { isTaken }
    }

    // The request Save as note words for [earlier]'s answer, when [task] asks to keep it; else null.
    private suspend fun savedOf(task: String, earlier: ChatEntry?): String? {
        val kept = earlier?.takeIf { SavedAnswer.isKeepable(entry = it) } ?: return null
        val isAsked = agent.isSaveAsked(message = task, answer = kept.answer)
        return SavedAnswer.requestOf(request = task, entry = kept).takeIf { isAsked }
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
