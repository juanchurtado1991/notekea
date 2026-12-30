package app.notekea.feature.chat.presentation.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.frame.NoteEntries
import app.notekea.feature.chat.domain.writing.LineEdit

private const val REMOVED = "−"
private const val ADDED = "+"

internal val LINE_CHANGES = setOf(ActionKind.CHANGE_LINE, ActionKind.REMOVE_LINE)

internal fun placeOf(note: String, step: ActionStep): String = under(note, step.section)

internal fun placesOf(step: ActionStep): String = step.notes.joinToString { note ->
    val places = step.places[note].orEmpty()
    places.ifEmpty { listOf(null) }.joinToString { under(note.bare(), it) }
}

private fun under(note: String, section: String?): String =
    listOfNotNull(note, section?.ifEmpty { null }).joinToString(NoteEntries.UNDER)

internal fun linesOf(step: ActionStep): Pair<String, String> {
    val line = step.line.orEmpty()
    return line.trim() to LineEdit.written(line, step.text.orEmpty()).trim()
}

@Composable
internal fun ChatLineChange(step: ActionStep) {
    val note = step.notes.firstOrNull() ?: return
    val (before, after) = linesOf(step)
    val change = LineDiff.of(before, after)

    Column(
        Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small
            ).padding(NotekeaDimensions.SpacingS)
    ) {
        Text(
            placeOf(note.bare(), step),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )

        ChangedLine(REMOVED, before, change.old, false)

        if (step.kind != ActionKind.REMOVE_LINE) {
            ChangedLine(ADDED, after, change.new, true)
        }
    }
}

@Composable
private fun ChangedLine(mark: String, text: String, changed: IntRange, isNew: Boolean) {
    val colors = MaterialTheme.colorScheme
    val strong = if (isNew) colors.primary else colors.error
    val plain = if (isNew) colors.onSurface else colors.onSurfaceVariant

    Row(horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)) {
        Text(
            mark,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = strong
        )

        Text(
            marked(
                text,
                changed,
                strong,
                !isNew
            ),
            style = MaterialTheme.typography.bodySmall,
            color = plain
        )
    }
}

private fun marked(
    text: String,
    changed: IntRange,
    color: Color,
    isStruck: Boolean
) = buildAnnotatedString {
    append(text.substring(0, changed.first))

    withStyle(
        SpanStyle(
            color,
            fontWeight = FontWeight.SemiBold,
            textDecoration = TextDecoration.LineThrough.takeIf { isStruck }
        )
    ) {
        append(text.substring(changed.first, changed.last + 1))
    }

    append(text.substring(changed.last + 1))
}
