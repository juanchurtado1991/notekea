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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.notekea.core.common.StringPatterns
import app.notekea.core.designsystem.components.NotekeaButton
import app.notekea.core.designsystem.components.NotekeaButtonStyle
import app.notekea.core.designsystem.components.layout.NotekeaScrollArea
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.writing.NoteDraft
import app.notekea.resources.Res
import app.notekea.resources.chat_draft_less
import app.notekea.resources.chat_draft_whole

private const val PREVIEW_LINES = 4
private const val WHOLE_MAX_HEIGHT_DP = 320

private const val REMOVED = "− "
private const val ADDED = "+ "

@Composable
internal fun DraftPreview(draft: NoteDraft, lines: List<DraftLine>, isOpen: Boolean) {
    var isWhole by rememberSaveable(draft.path.value) { mutableStateOf(isOpen) }
    var isCut by remember(lines) { mutableStateOf(lines.size > PREVIEW_LINES) }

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
                DraftText(lines, Modifier.fillMaxWidth().verticalScroll(scroll))
            }
        } else {
            DraftText(lines.take(PREVIEW_LINES), maxLines = PREVIEW_LINES) {
                isCut = lines.size > PREVIEW_LINES || it.hasVisualOverflow
            }
        }

        if (!isOpen && (isWhole || isCut)) {
            NotekeaButton(
                replyString(if (isWhole) Res.string.chat_draft_less else Res.string.chat_draft_whole),
                { isWhole = !isWhole },
                style = NotekeaButtonStyle.TEXT
            )
        }
    }
}

@Composable
private fun DraftText(
    lines: List<DraftLine>,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    onLayout: (TextLayoutResult) -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme

    val text = remember(lines, colors) {
        buildAnnotatedString {
            lines.forEachIndexed { index, line ->
                if (index > 0) append(StringPatterns.NEW_LINE)

                when (line.change) {
                    DraftLine.Change.NONE -> append(line.text)
                    DraftLine.Change.REMOVED -> withStyle(SpanStyle(colors.error)) { append(REMOVED + line.text) }
                    DraftLine.Change.ADDED -> withStyle(SpanStyle(colors.primary)) { append(ADDED + line.text) }
                }
            }
        }
    }

    Text(
        text,
        modifier,
        colors.onSurfaceVariant,
        overflow = TextOverflow.Ellipsis,
        maxLines = maxLines,
        onTextLayout = onLayout,
        style = MaterialTheme.typography.bodySmall
    )
}

internal fun draftsOf(step: ActionStep): List<NoteDraft> = when (step.kind) {
    ActionKind.MAKE_CARDS -> step.notes.map { NoteDraft(it, step.text.orEmpty()) }

    // Its file is JSON, which says nothing to who reads it.
    ActionKind.CREATE_CHART -> step.content.map { it.copy(text = step.text.orEmpty()) }

    else -> step.content
}

/** A web page is long and its address is told; several drafts open would push Do it far away. */
internal fun isOpenAtFirst(step: ActionStep): Boolean = step.kind != ActionKind.CLIP_URL && draftsOf(step).size == 1

internal fun shownOf(step: ActionStep, draft: NoteDraft): List<DraftLine> = when (step.kind) {
    ActionKind.CREATE_CHART -> draft.text.lines().map { DraftLine(it) }
    ActionKind.REWRITE_NOTE -> DraftLines.of(draft.text, step.line)
    else -> DraftLines.of(draft.text)
}
