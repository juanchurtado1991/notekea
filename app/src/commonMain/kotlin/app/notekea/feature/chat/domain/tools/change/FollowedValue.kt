package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.WholeWord
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.tools.ToolContext

internal object FollowedValue {
    fun unasked(step: ActionStep, context: ToolContext): String? {
        val parts = context.task.messages.map { it.text }
        val property = step.property?.trim() ?: return null
        val value = step.value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (parts.size < 2) return null

        val isSet = context.lastProperties.any { it.equals(property, true) }

        val isSaid = WholeWord.isIn(parts.last(), value)

        val isEarlier = WholeWord.isIn(parts.dropLast(n = 1).joinToString(" "), value)

        if (isSet ||
            isSaid ||
            !isEarlier
        ) {
            return null
        }

        return "\"$value\" is written only by the earlier request, where it chooses the notes, and the turn of that " +
            "request set no $property. This message does not ask to change $property: do the earlier change to " +
            "the note it names and leave its $property as it is."
    }
}
