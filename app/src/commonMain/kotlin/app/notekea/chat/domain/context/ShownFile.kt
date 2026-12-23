package app.notekea.chat.domain.context

import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LongText

/**
 * The room the file a task was sent with has beside what a turn finds or writes from: neither leaves the other out. The
 * task keeps the whole file, for what the code writes from it, and any other prompt cuts it to its room ([LongText]).
 */
internal object ShownFile {
    private const val FOUND_TOKENS = 1_100

    // The share of a prompt the file gets at least.
    private const val LEAST_SHARE = 8

    /**
     * [file] as the loop's prompt of [tokens] holds it, beside its [fixed] part and with [replyTokens] kept for the
     * reply: whole when what the turn finds has room, else its start, said to be cut.
     */
    suspend fun of(file: String, fixed: String, replyTokens: Int, tokens: Int, llmEngine: LlmEngine): String {
        val free = tokens - llmEngine.countTokens(fixed) - replyTokens - FOUND_TOKENS
        val room = free.coerceAtLeast(tokens / LEAST_SHARE)
        val start = LongText.startOf(file, room, llmEngine)
        return if (start.length < file.length) start + LongText.CUT else file
    }

    /** The tokens kept for [file] in a call that takes [beside] tokens with no file; none when both fit whole. */
    suspend fun keptFor(beside: Int, llmEngine: LlmEngine, file: String?): Int {
        if (file == null) return 0
        val most = ModelProfile.of(llmEngine).contextTokens
        val size = llmEngine.countTokens(file)
        return if (size + beside <= most) 0 else size.coerceAtMost(most / LEAST_SHARE)
    }
}
