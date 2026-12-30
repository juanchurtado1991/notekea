package app.notekea.feature.ai.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

/** Calls wait for room: llama.cpp does not make them wait, and fails them all when the context overflows. */
class TokenRoom(private val total: Int, private val slots: Int) {
    private val used = MutableStateFlow(Used())

    fun fits(tokens: Int): Boolean = tokens <= total

    suspend fun <T> withRoom(tokens: Int, block: suspend () -> T): T {
        take(tokens)

        try {
            return block()
        } finally {
            used.update { it.without(tokens) }
        }
    }

    private suspend fun take(tokens: Int) {
        while (true) {
            val now = used.first { hasRoom(it, tokens) }
            if (used.compareAndSet(now, now.with(tokens))) return
        }
    }

    private fun hasRoom(
        used: Used,
        tokens: Int
    ): Boolean = used.calls < slots && (used.calls == 0 || used.tokens + tokens <= total)

    private data class Used(val tokens: Int = 0, val calls: Int = 0) {
        fun with(tokens: Int) = Used(this.tokens + tokens, calls + 1)

        fun without(tokens: Int) = Used(this.tokens - tokens, calls - 1)
    }
}
