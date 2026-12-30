package app.notekea.feature.chat.domain.tools

class FakeTool(
    override val name: String,
    override val description: String,
    override val arguments: List<ToolArgument> = emptyList(),
    override val effect: ToolEffect = ToolEffect.READS
) : ChatTool {
    override suspend fun targetOf(call: ToolCall, context: ToolContext): String {
        val note = call.text(NOTE)
        return context.pathOf(note) ?: note
    }

    override suspend fun run(
        call: ToolCall,
        context: ToolContext
    ): ToolResult = ToolResult("$name ${call.text(NOTE)}".trim())

    private companion object {
        const val NOTE = "note"
    }
}
