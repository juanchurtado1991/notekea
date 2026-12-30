package app.notekea.feature.chat.domain.tools

interface ChatTool {
    val name: String
    val description: String
    val arguments: List<ToolArgument>
    val effect: ToolEffect

    suspend fun targetOf(call: ToolCall, context: ToolContext): String

    suspend fun run(call: ToolCall, context: ToolContext): ToolResult
}
