package app.notekea.chat.domain.tools.work

import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.understand.WorkKind

/**
 * A request that is not work for tools, handed to the chat's own reply of its [kind] (`docs/agent-loop.md`, step 6):
 * how to use the app, from its guide; what the vault holds, from its map. It ends the turn.
 */
class HandTool(
    val kind: WorkKind,
    override val description: String
) : ChatTool {
    override val name = kind.written

    override val arguments = emptyList<ToolArgument>()

    override val effect = ToolEffect.ENDS

    override suspend fun targetOf(call: ToolCall, context: ToolContext): String = ""

    override suspend fun run(
        call: ToolCall,
        context: ToolContext
    ): ToolResult = ToolResult(forModel = "$name: handed to the chat.")

    companion object {
        val help = HandTool(
            kind = WorkKind.HELP,
            description = "when the request asks how to do something in Notekea, or what the chat can do: the " +
                "app's guide answers it. Never do it for them."
        )
    }
}
