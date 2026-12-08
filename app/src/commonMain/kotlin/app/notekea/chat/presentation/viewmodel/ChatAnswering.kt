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
        val history = keeping.historyBefore(id = id)
        val openNote = entry.place ?: host.activeNote

        val reply = agent.takeOver(
            id = id,
            task = task,
            message = entry.question,
            notes = host.notes,
            history = history,
            lastRequest = keeping.lastRequestBefore(id = id),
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
}
