package app.notekea.feature.chat.domain.tools.work

import app.notekea.feature.chat.domain.tools.ChatTool
import app.notekea.feature.chat.domain.tools.ToolArgument
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.ToolEffect
import app.notekea.feature.chat.domain.tools.ToolResult

class AskUserTool : ChatTool {
    override val name = NAME

    override val description =
        "when the request can be read two ways or something needed is missing: one short question to the " +
            "person, in the language of their request, and two to four answers to choose from; answers that are " +
            "notes are written as the vault names them (Home/Budget 2026). Do not guess."

    override val arguments = listOf(ToolArgument(QUESTION), ToolArgument(OPTIONS, isList = true))

    override val effect = ToolEffect.ENDS

    override suspend fun targetOf(call: ToolCall, context: ToolContext): String = call.text(QUESTION)

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val question = call.text(QUESTION)
        if (question.isEmpty()) return ToolResult("ask_user: write the question.")

        val options = optionsOf(call)

        return ToolResult(
            "asked the person: $question" +
                options
                    .takeIf { it.isNotEmpty() }
                    ?.joinToString(separator = " | ", prefix = " [")
                    ?.plus(other = "]")
                    .orEmpty()
        )
    }

    companion object {
        const val NAME = "ask_user"
        const val QUESTION = "question"
        const val OPTIONS = "options"

        // Above what the model is asked for, so extra options are not cut off.
        private const val MAX_OPTIONS = 8

        fun optionsOf(call: ToolCall): List<String> = call
            .list(name = OPTIONS)
            .distinct()
            .take(MAX_OPTIONS)
    }
}
