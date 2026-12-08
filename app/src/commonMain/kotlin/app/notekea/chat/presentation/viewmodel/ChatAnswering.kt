package app.notekea.chat.presentation.viewmodel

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
        val history = keeping.historyBefore(id = id)
        val openNote = entry.place ?: host.activeNote

        val reply = agent.takeOver(
            id = id,
            task = asked,
            message = entry.question,
            notes = host.notes,
            history = history,
            lastNotes = keeping.lastNotesBefore(id = id),
            openNote = openNote,
            scope = notesOf(entry.scope, host.notes, openNote)
        ) ?: return

        val steps = replies.stepsFor(
            reply = reply,
            message = entry.question,
            history = history,
            notes = host.notes
        )

        steps.collect { step -> host.follow(id, step) }
    }

    // A message that only goes on with the request before it ("créala", dogfood 2026-12-08) is worked on with that
    // request, kept on the entry so the next one goes on with both; never an answer, a button's words or a file.
    private suspend fun followedOf(entry: ChatEntry, task: String): String {
        if (task != entry.question) return task
        val earlier = keeping.lastRequestBefore(id = entry.id)
        val asked = agent.requestOf(message = task, earlier = earlier)
        if (asked != task) host.update(entry.id) { it.copy(task = asked) }
        return asked
    }
}
