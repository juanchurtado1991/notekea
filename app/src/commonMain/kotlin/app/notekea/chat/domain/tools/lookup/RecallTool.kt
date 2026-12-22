package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult

/**
 * Gives back the parts of the turn's earlier results no longer shown, about what the model asks, so it need not keep
 * them in mind.
 */
class RecallTool : ChatTool {
    override val name = NAME

    override val description =
        "what you need from earlier results that are no longer shown (\"memorizing tips\", \"the price of the " +
            "sensor\"); you get back their parts about it, without reading or searching again."

    override val arguments = listOf(ToolArgument(ABOUT))

    override val effect = ToolEffect.READS

    override suspend fun targetOf(
        call: ToolCall,
        context: ToolContext
    ): String = call.text(ABOUT)

    // The loop answers it from the turn's step memory; without one, nothing was kept aside.
    override suspend fun run(
        call: ToolCall,
        context: ToolContext
    ): ToolResult = ToolResult(NOTHING)

    companion object {
        const val NAME = "recall"
        const val ABOUT = "about"
        const val NOTHING = "recall: nothing is kept aside; every result of this turn is still shown above."
    }
}
