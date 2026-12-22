package app.notekea.chat.domain.tools

/** A tool whose answer depends on arguments its target leaves out; [sameAs] tells whether two calls are the same. */
interface DistinctCalls {
    suspend fun sameAs(call: ToolCall, context: ToolContext): String
}
