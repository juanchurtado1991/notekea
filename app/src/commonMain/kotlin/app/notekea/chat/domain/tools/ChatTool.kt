package app.notekea.chat.domain.tools

/**
 * Something the chat's model can do by naming it; the prompt's tool list and the call grammar are generated from these.
 */
interface ChatTool {
    val name: String
    val description: String
    val arguments: List<ToolArgument>
    val effect: ToolEffect

    /** What [call] acts on, as the step's line says it ("Read Recipes/Arepas") and as a call made twice is told. */
    suspend fun targetOf(call: ToolCall, context: ToolContext): String

    suspend fun run(call: ToolCall, context: ToolContext): ToolResult
}
