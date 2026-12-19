package app.notekea.chat.domain.tools.app

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.core.domain.Outcome

/**
 * Something the app shows at once as the turn's end (`docs/agent-loop.md`, step 6): a note or today's note opened,
 * a panel, a search, the theme. Nothing in the notes changes, so no card; a note it cannot find is told, to correct.
 */
class ShowTool(
    override val name: String,
    override val description: String,
    private val kind: ActionKind,
    private val fields: List<ActionField> = emptyList(),
    private val optional: Set<ActionField> = emptySet(),
    private val setTheme: (suspend (String) -> Boolean)? = null,
    private val checkPlan: CheckPlanUseCase = CheckPlanUseCase()
) : ChatTool {
    override val arguments = fields.map {
        ToolArgument(
            name = it.written,
            isRequired = it !in optional
        )
    }

    override val effect = ToolEffect.ENDS

    override suspend fun targetOf(call: ToolCall, context: ToolContext): String = fields
        .map { call.text(name = it.written) }
        .filter { it.isNotEmpty() }
        .joinToString()

    override suspend fun run(
        call: ToolCall,
        context: ToolContext
    ): ToolResult = ToolResult(forModel = "$name: shown.")

    /**
     * The step [call] shows, checked against the vault, or what is wrong with it for the model: in brackets, the
     * loop's own line, as a held call's is, never a result the answer is written from.
     */
    suspend fun shown(call: ToolCall, context: ToolContext): Outcome<List<ActionStep>, String> {
        val step = PlannedStep(
            kind = kind,
            fields = fields
                .associateWith { call.text(name = it.written) }
                .filterValues { it.isNotEmpty() }
        )

        val checked = checkPlan(
            steps = listOf(step),
            notes = context.notes,
            openNote = context.openNote
        )

        if (checked is Outcome.Failure) {
            return Outcome.Failure(error = "($name: not shown, ${checked.error}. Correct it and call $name again.)")
        }

        val steps = (checked as Outcome.Success).value
        val theme = step[ActionField.THEME]
        val isUnknownTheme = theme != null && setTheme?.invoke(theme) == false

        return if (isUnknownTheme) {
            Outcome.Failure(error = "($name: no theme \"$theme\". Use one of the app's themes, or ask_user.)")
        } else {
            Outcome.Success(value = steps)
        }
    }
}
