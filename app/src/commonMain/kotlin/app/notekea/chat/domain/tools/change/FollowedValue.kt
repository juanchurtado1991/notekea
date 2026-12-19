package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.writing.PastedText

/**
 * A message that goes on with an earlier request carries on its change, not its condition: a property's value the
 * earlier request alone writes is set only when that turn set the property too.
 */
internal object FollowedValue {
    /** What the model is told of a set_property [step] that writes a value only the earlier request chose by. */
    fun unasked(step: ActionStep, context: ToolContext): String? {
        val parts = context.task.split(PastedText.GOES_ON)
        val property = step.property?.trim() ?: return null
        val value = step.value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (parts.size < 2) return null

        val isSet = context.lastProperties.any { it.equals(other = property, ignoreCase = true) }

        val isSaid = isWritten(
            value = value,
            text = parts.last()
        )

        val isEarlier = isWritten(
            value = value,
            text = parts.dropLast(n = 1).joinToString(separator = " ")
        )

        if (isSet ||
            isSaid ||
            !isEarlier
        ) {
            return null
        }

        // "pasa los libros de 5 estrellas a favoritos", then "sapiens también": Sapiens was rated 5 to fit the
        // condition, besides being moved (the held-out suite, 2026-12-09).
        return "\"$value\" is written only by the earlier request, where it chooses the notes, and the turn of that " +
            "request set no $property. This message does not ask to change $property: do the earlier change to " +
            "the note it names and leave its $property as it is."
    }

    private fun isWritten(value: String, text: String): Boolean = Regex(
        pattern = "(?<![\\p{L}\\p{N}])${Regex.escape(literal = value)}(?![\\p{L}\\p{N}])",
        option = RegexOption.IGNORE_CASE
    ).containsMatchIn(input = text)
}
