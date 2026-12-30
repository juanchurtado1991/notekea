package app.notekea.feature.chat.domain.tools.change

import app.notekea.feature.chat.domain.tools.ChatTool
import app.notekea.feature.chat.domain.tools.ToolArgument
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.ToolEffect
import app.notekea.feature.chat.domain.tools.ToolResult

class ProposeTool(private val isAsked: Boolean = false) : ChatTool {
    override val name = NAME

    override val description =
        "end the task: the changes you added are shown to the person to confirm, with one sentence saying " +
            "what they do. Call it once every change the task asks for is added." +
            if (isAsked) {
                " answer: the answer to the question the task asks too, from what you read, in the language of " +
                    "the question."
            } else {
                ""
            }

    override val arguments = (if (isAsked) listOf(ANSWER, SUMMARY) else listOf(SUMMARY)).map {
        ToolArgument(it)
    }

    override val effect = ToolEffect.ENDS

    override suspend fun targetOf(call: ToolCall, context: ToolContext): String = ""

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult = ToolResult(call.text(SUMMARY))

    companion object {
        const val NAME = "propose"
        const val SUMMARY = "summary"
        const val ANSWER = "answer"
    }
}
