package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.work.Told

/** A text added to a note in a turn that read pages, with none cited: only the model knows whether it is from one. */
internal object PageUncited {
    /** What [tool] says, once, instead of adding [step]; null for any other step. */
    fun heldOf(step: PlannedStep, context: ToolContext, tool: String): String? {
        val pages = context.web.numbered
        val text = step[ActionField.TEXT].orEmpty()

        val isUncited =
            step.kind == ActionKind.APPEND_TEXT &&
                pages.isNotEmpty() &&
                !context.web.isCited(text)

        if (!isUncited || !context.work.told.add(Told.PAGE_UNCITED)) return null

        return "$tool: not added yet. Which page is the text from? Call $tool again with each line taken from a page " +
            "ending in its number (${pages.joinToString()}), or with the same text when it is from none."
    }
}
