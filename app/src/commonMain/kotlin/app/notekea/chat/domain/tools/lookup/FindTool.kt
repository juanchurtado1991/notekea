package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionRunner
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult

/** The notes chosen by the values of their properties, asked for in plain words (3.8). */
class FindTool(actionRunner: ActionRunner) : ChatTool {
    private val foundRows = FoundRows(actionRunner = actionRunner)

    override val name = NAME

    override val description =
        "notes chosen by their properties, in plain words, naming the property the task means as the vault " +
            "lists it (\"books rated 4\", \"books with finished true\"); never another property in " +
            "its place."

    override val arguments = listOf(ToolArgument(name = QUERY))
    override val effect = ToolEffect.READS

    override suspend fun targetOf(
        call: ToolCall,
        context: ToolContext
    ): String = call.text(name = QUERY)

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult = foundRows.of(
        step = ActionStep(
            kind = ActionKind.FIND_NOTES,
            request = call.arguments[QUERY]
        ),
        context = context
    )

    companion object {
        const val NAME = "find"
        const val QUERY = "query"
    }
}
