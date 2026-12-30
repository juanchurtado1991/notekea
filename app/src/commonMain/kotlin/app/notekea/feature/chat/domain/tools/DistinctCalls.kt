package app.notekea.feature.chat.domain.tools

interface DistinctCalls {
    suspend fun sameAs(call: ToolCall, context: ToolContext): String
}
