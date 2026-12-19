package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult

/**
 * The turn's end when it changes the vault: the changes added so far go on the card for the person's Do it, with a
 * line of what they are for. With no change added, the line is the turn's answer (`docs/agent-loop.md`, step 5). A
 * task that asks a question beside its changes ([isAsked]) has it answered here, as the card showed the changes alone.
 */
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
        ToolArgument(name = it)
    }

    override val effect = ToolEffect.ENDS

    override suspend fun targetOf(call: ToolCall, context: ToolContext): String = ""

    override suspend fun run(
        call: ToolCall,
        context: ToolContext
    ): ToolResult = ToolResult(forModel = call.text(name = SUMMARY))

    companion object {
        const val NAME = "propose"
        const val SUMMARY = "summary"
        const val ANSWER = "answer"
    }
}
