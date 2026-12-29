package app.notekea.chat.presentation.view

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
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.frame.NoteEntries
import app.notekea.chat.domain.writing.LineEdit
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val REMOVED = "−"
private const val ADDED = "+"

/** The changes the card shows as a line before and after. */
internal val LINE_CHANGES = setOf(ActionKind.CHANGE_LINE, ActionKind.REMOVE_LINE)

/** [note] with the headings of the line [step] changes, when the note writes that line in several parts. */
internal fun placeOf(note: String, step: ActionStep): String = under(note, step.section)

/** The notes [step] adds its text to, each with the headings the text goes under. */
internal fun placesOf(step: ActionStep): String = step.notes.joinToString { note ->
    val places = step.places[note].orEmpty()
    places.ifEmpty { listOf(null) }.joinToString { under(note.bare(), it) }
}

private fun under(note: String, section: String?): String =
    listOfNotNull(note, section?.ifEmpty { null }).joinToString(NoteEntries.UNDER)

/** The line [step] changes as the note writes it, and as Do it writes it, its marks too: "- [ ]" may be the change. */
internal fun linesOf(step: ActionStep): Pair<String, String> {
    val line = step.line.orEmpty()
    return line.trim() to LineEdit.written(line, step.text.orEmpty()).trim()
}

/**
 * A changed line on the card: the line as it is (−) and as it will be (+), each as the note writes it, the changed part
 * struck in one and marked in the other; a removed line is shown alone, struck through.
 */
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
    append(
        text.substring(0, changed.first)
    )

    withStyle(
        SpanStyle(
            color,
            fontWeight = FontWeight.SemiBold,
            textDecoration = TextDecoration.LineThrough.takeIf { isStruck }
        )
    ) {
        append(
            text.substring(
                changed.first,
                changed.last + 1
            )
        )
    }

    append(text.substring(changed.last + 1))
}

@Preview
@Composable
private fun ChatLineChangePreview() {
    NotekeaPreviewThemes {
        ChatLineChange(
            ActionStep(
                ActionKind.CHANGE_LINE,
                listOf(RelativePath("Journal/2026-11-20.md")),
                line = "- 10:00 Interview with Ana",
                text = "- 16:00 Interview with Ana"
            )
        )
    }
}
