package app.notekea.feature.chat.presentation.view

import androidx.compose.runtime.Composable
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.resources.Res
import app.notekea.resources.chat_left_of_replaced

private const val PARTS = " · "
private const val BECOMES = " → "
private const val MORE = "…"
private const val CHARS_SHOWN = 160

@Composable
internal fun replacedText(step: ActionStep): String {
    val changed = when (step.kind) {
        in LINE_CHANGES -> lineOf(step)
        ActionKind.WRITE_FROM_NOTES -> targetOf(step) + "\n" + step.text.orEmpty()
        else -> targetOf(step)
    }

    val said = (listOf(replyString(verbOf(step))) + changed.lines() + step.due.orEmpty())
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .joinToString(PARTS)

    val shown = if (said.length > CHARS_SHOWN) said.take(CHARS_SHOWN) + MORE else said
    return replyString(Res.string.chat_left_of_replaced, shown)
}

private fun lineOf(step: ActionStep): String {
    val note = step.notes.joinToString { placeOf(it.bare(), step) }
    val (before, after) = linesOf(step)
    val change = if (step.kind == ActionKind.REMOVE_LINE) before else before + BECOMES + after
    return note + "\n" + change
}
