package app.notekea.feature.chat.domain.tools.work

import app.notekea.feature.chat.domain.tools.ChatTool
import app.notekea.feature.chat.domain.tools.ToolArgument
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.ToolEffect
import app.notekea.feature.chat.domain.tools.ToolResult

class AnswerTool : ChatTool {
    override val name = NAME

    override val description =
        "end the task: your answer to the person, only from what the tools gave you, in the task's language."

    override val arguments = listOf(ToolArgument(TEXT))
    override val effect = ToolEffect.ENDS

    override suspend fun targetOf(call: ToolCall, context: ToolContext): String = ""

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult = ToolResult(call.text(TEXT))

    companion object {
        const val NAME = "answer"
        const val TEXT = "text"
    }
}
