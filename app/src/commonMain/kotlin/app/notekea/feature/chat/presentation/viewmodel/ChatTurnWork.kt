package app.notekea.feature.chat.presentation.viewmodel

import kotlinx.coroutines.Job

internal class ChatTurnWork(private val host: ChatHost, private val keeping: ChatKeeping) {
    private val turns = mutableListOf<Job>()

    fun track(turn: Job) {
        turns.removeAll { it.isCompleted }
        turns += turn
    }

    fun endAll() {
        turns.forEach { it.cancel() }
        turns.clear()
    }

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
