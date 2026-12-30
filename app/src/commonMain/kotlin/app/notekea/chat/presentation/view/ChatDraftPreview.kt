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
import androidx.compose.ui.unit.dp
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.core.domain.markdown.InlineMarks
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.CardLine
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.components.layout.NotekeaScrollArea
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val PREVIEW_LINES = 4
private const val WHOLE_MAX_HEIGHT_DP = 320
private val SHOWN_WHOLE = setOf(ActionKind.REWRITE_NOTE, ActionKind.MAKE_CARDS)
private val EMPHASIS = InlineMarks.BOLD_MARK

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
                NotekeaMutedText(shown, Modifier.fillMaxWidth().verticalScroll(scroll))
            }
        } else {
            NotekeaMutedText(shown, maxLines = PREVIEW_LINES)
        }
    }
}

internal fun draftsOf(step: ActionStep): List<NoteDraft> = if (step.kind == ActionKind.MAKE_CARDS) {
    step.notes.map { NoteDraft(it, step.text.orEmpty()) }
} else {
    step.content
}

internal fun isShownWhole(step: ActionStep): Boolean = step.kind in SHOWN_WHOLE || step.template != null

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
