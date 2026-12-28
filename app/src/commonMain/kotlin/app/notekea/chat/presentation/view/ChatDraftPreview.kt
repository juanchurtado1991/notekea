package app.notekea.chat.presentation.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.core.domain.markdown.InlineMarks
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.CardLine
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.components.layout.NotekeaScrollArea
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val PREVIEW_LINES = 4
private const val WHOLE_MAX_HEIGHT_DP = 320
private val SHOWN_WHOLE = setOf(ActionKind.REWRITE_NOTE, ActionKind.MAKE_CARDS)
private val EMPHASIS = InlineMarks.BOLD_MARK

// The text a step of the action card ([ChatActionCard]) will write under the note's name: its first lines, or, with
// [isWhole], all of it, scrolled in a box so the card's buttons stay near.
@Composable
internal fun DraftPreview(draft: NoteDraft, shown: String, isWhole: Boolean = false) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small
            ).padding(NotekeaDimensions.SpacingS)
    ) {
        Text(
            draft.path.bare(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )

        if (isWhole) {
            val scroll = rememberScrollState()

            NotekeaScrollArea(scroll, Modifier.heightIn(max = WHOLE_MAX_HEIGHT_DP.dp)) {
                NotekeaMutedText(
                    shown,
                    Modifier.fillMaxWidth().verticalScroll(scroll)
                )
            }
        } else {
            NotekeaMutedText(
                shown,
                maxLines = PREVIEW_LINES
            )
        }
    }
}

// What a step writes that no one has seen: the notes' texts, and the study cards added to one.
internal fun draftsOf(step: ActionStep): List<NoteDraft> = if (step.kind == ActionKind.MAKE_CARDS) {
    step.notes.map { NoteDraft(it, step.text.orEmpty()) }
} else {
    step.content
}

// A note written again replaces all of it, a template and study cards bring all of theirs: the person sees all of it,
// its first line too, before Do it.
internal fun isShownWhole(step: ActionStep): Boolean = step.kind in SHOWN_WHOLE || step.template != null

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

    val isWhole = isShownWhole(step)

    return draft
        .text
        .lines()
        .filter { it.isNotBlank() }
        .drop(n = if (isWhole) 0 else 1)
        .take(n = if (isWhole) Int.MAX_VALUE else PREVIEW_LINES)
        .joinToString("\n") { readable(it) }
}

/**
 * [line] of Markdown as it reads: without its indent and its heading, quote and callout marks (a list's marker stays),
 * links as they show ([MarkdownPatterns.withLinksShown]), bold as words, a study card without its source's comment.
 */
private fun readable(line: String): String {
    val marks = LineMarks.of(line)

    val words = if (marks.isHeading) {
        marks.headingTitle
    } else {
        line.substring(marks.blockStart)
    }

    return MarkdownPatterns
        .withLinksShown(text = words)
        .replace(EMPHASIS, "")
        .replace(CardLine.SOURCE, "")
        .trimEnd()
}

@Preview
@Composable
private fun DraftPreviewPreview() {
    NotekeaPreviewThemes {
        DraftPreview(
            NoteDraft(RelativePath("Recipes/Arepas.md"), ""),
            "Arepas\nMix the flour, the water and the salt."
        )
    }
}
