package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.presentation.model.stopped
import kotlinx.coroutines.Job

/**
 * The work of the chat's turns, answers and clips alike, for [ChatViewModel]: what Stop and Clear end. A clip of an
 * older turn runs beside a new question.
 */
internal class ChatTurnWork(
    private val host: ChatHost,
    private val keeping: ChatKeeping
) {
    private val turns = mutableListOf<Job>()

    fun track(turn: Job) {
        turns.removeAll { it.isCompleted }
        turns += turn
    }

    fun endAll() {
        turns.forEach { it.cancel() }
        turns.clear()
    }

    /** Stops the answers being written; their text so far stays, with the citations they already hold. */
    fun stop() {
        val answering = host.state.value.entries
            .filter { it.isAnswering }
        if (answering.isEmpty()) return
        endAll()

        answering.forEach { entry ->
            host.update(entry.id) { it.stopped() }
        }

        keeping.save()
    }
}
