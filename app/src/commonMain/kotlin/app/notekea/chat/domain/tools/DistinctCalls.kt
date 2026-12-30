package app.notekea.chat.domain.tools

interface DistinctCalls {
    suspend fun sameAs(call: ToolCall, context: ToolContext): String
}
