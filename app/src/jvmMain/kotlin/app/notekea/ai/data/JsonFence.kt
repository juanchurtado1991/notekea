package app.notekea.ai.data

import app.notekea.core.domain.markdown.MarkdownBlocks

/**
 * Gemma 4 wraps schema JSON in a ```json fence after an empty-able `<|channel>thought<channel|>`; Qwen3.5 writes it
 * bare.
 */
internal class JsonFence {
    private val held = StringBuilder()
    private var isOpen = false

    fun taken(piece: String): String {
        held.append(piece)
        val isSettled = isOpen || opened()
        if (!isSettled) return ""

        // Trailing backticks and blanks wait until known not to be the closing fence.
        val kept = held.takeLastWhile(MarkdownBlocks::isFenceEnd).length
        val sent = held.substring(0, held.length - kept)
        held.delete(0, held.length - kept)
        return sent
    }

    fun ended(): String {
        val left = held.toString()

        held.clear()

        return if (isOpen) {
            MarkdownBlocks.withoutClosingFence(left)
        } else {
            left.trim()
        }
    }

    private fun opened(): Boolean {
        val written = held.trimStart()
        val isThought = written.startsWith(THOUGHT) || THOUGHT.startsWith(written)
        val thoughtEnd = written.indexOf(THOUGHT_END)

        if (isThought && thoughtEnd < 0) return false

        val start = if (isThought) {
            written.substring(thoughtEnd + THOUGHT_END.length).trimStart()
        } else {
            written
        }

        val isFenced = MarkdownBlocks.opensFence(start)
        val line = start.indexOf('\n')
        val isFirstLineCut = isFenced && line < 0
        val isUnsettled = MarkdownBlocks.mayBecomeFence(start) || isFirstLineCut

        if (isUnsettled) return false

        held.clear()
        held.append(if (isFenced) start.substring(line + 1) else start)
        isOpen = true

        return true
    }

    private companion object {
        const val THOUGHT = "<|channel>"
        const val THOUGHT_END = "<channel|>"
    }
}
