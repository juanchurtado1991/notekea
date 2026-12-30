package app.notekea.feature.chat.presentation.view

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
import app.notekea.core.common.markdown.InlineMarks
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.designsystem.components.NotekeaMutedText
import app.notekea.core.designsystem.components.layout.NotekeaScrollArea
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.notes.domain.cards.CardLine
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.writing.NoteDraft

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
