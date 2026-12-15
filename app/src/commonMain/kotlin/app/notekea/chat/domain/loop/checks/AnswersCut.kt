package app.notekea.chat.domain.loop.checks

import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.work.AskUserTool

/**
 * A question with more answers than the person is shown, held back once: "borra todo el diario" offered its six notes
 * and then all of them, and only the first four were shown (held-out 19, batch 21d). Asked so again, it is asked cut.
 */
internal object AnswersCut {
    /** What the model is told when [call] asks with more answers than are shown, else null. */
    fun of(call: ToolCall, state: TurnState): String? {
        if (call.name != AskUserTool.NAME) return null
        val isCut = AskUserTool.writtenOf(call = call).size > AskUserTool.MAX_OPTIONS
        val isHeld = isCut && state.told.add(CUT)
        return if (isHeld) CUT else null
    }

    private const val CUT =
        "(Not asked yet: the person is shown ${AskUserTool.MAX_OPTIONS} answers at most, and this has more. Call " +
            "${AskUserTool.NAME} again with ${AskUserTool.MAX_OPTIONS} or fewer that leave none out: first one that " +
            "means all of them, said in a few words and not as a list, then the likeliest.)"
}
