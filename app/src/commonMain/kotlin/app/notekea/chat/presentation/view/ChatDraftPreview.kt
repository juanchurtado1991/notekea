package app.notekea.chat.presentation.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.core.domain.markdown.InlineMarks
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val PREVIEW_LINES = 4
private val EMPHASIS = InlineMarks.BOLD_MARK

// The start of the text a step of the action card ([ChatActionCard]) will write: the note's name over its first lines.
@Composable
internal fun DraftPreview(draft: NoteDraft, shown: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small
            )
            .padding(all = NotekeaDimensions.SpacingS)
    ) {
        Text(
            text = draft.path.bare(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = shown,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = PREVIEW_LINES,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// What a draft shows of what it writes: a note's first lines as they read, a chart's steps and arrows as the chat
// wrote them (its file is JSON).
internal fun shownOf(step: ActionStep, draft: NoteDraft): String {
    if (step.kind == ActionKind.CREATE_CHART) {
        return step
            .text
            .orEmpty()
            .lines()
            .take(n = PREVIEW_LINES)
            .joinToString("\n")
    }

    // A note written again replaces all of it: the person sees all of it, its first line too, before Do it.
    val isWhole = step.kind == ActionKind.REWRITE_NOTE

    return draft
        .text
        .lines()
        .filter { it.isNotBlank() }
        .drop(n = if (isWhole) 0 else 1)
        .take(n = if (isWhole) Int.MAX_VALUE else PREVIEW_LINES)
        .joinToString(separator = "\n") { readable(line = it) }
}

/**
 * [line] of Markdown as it reads: without its indent and its heading, quote and callout marks (a list's marker stays),
 * links as they show ([MarkdownPatterns.withLinksShown]), bold as words.
 */
private fun readable(line: String): String {
    val marks = LineMarks.of(line = line)

    val words = if (marks.isHeading) {
        marks.headingTitle
    } else {
        line.substring(startIndex = marks.blockStart)
    }

    return MarkdownPatterns
        .withLinksShown(text = words)
        .replace(EMPHASIS, "")
}

@Preview
@Composable
private fun DraftPreviewPreview() {
    NotekeaPreviewThemes {
        DraftPreview(
            draft = NoteDraft(path = RelativePath(value = "Recipes/Arepas.md"), text = ""),
            shown = "Arepas\nMix the flour, the water and the salt."
        )
    }
}
