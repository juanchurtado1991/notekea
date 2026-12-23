package app.notekea.chat.domain.context

import app.notekea.core.llm.domain.LlmEngine

/**
 * The file a task was sent with as the loop's prompt holds it: whole when what the turn finds has room beside it
 * ([FOUND_TOKENS]), else its start, said to be cut. The task keeps the whole file, for what the code writes from it.
 */
internal object ShownFile {
    private const val FOUND_TOKENS = 1_100

    // The share of the prompt the file gets when the instructions leave less than that.
    private const val LEAST_SHARE = 8

    /** [file] beside the [fixed] part of a prompt of [tokens], [replyTokens] of them kept for the reply. */
    suspend fun of(file: String, fixed: String, replyTokens: Int, tokens: Int, llmEngine: LlmEngine): String {
        val free = tokens - llmEngine.countTokens(fixed) - replyTokens - FOUND_TOKENS
        val room = free.coerceAtLeast(tokens / LEAST_SHARE)
        val start = startOf(file, room, llmEngine)
        return if (start.length < file.length) start + ContextBudget.CUT else file
    }

    private tailrec suspend fun startOf(text: String, room: Int, llmEngine: LlmEngine): String {
        val size = llmEngine.countTokens(text)
        if (size <= room) return text
        val length = (text.length.toLong() * room / size).toInt()
        return startOf(text.take(length), room, llmEngine)
    }
}
