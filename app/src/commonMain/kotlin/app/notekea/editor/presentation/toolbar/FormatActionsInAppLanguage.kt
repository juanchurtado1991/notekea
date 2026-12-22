package app.notekea.editor.presentation.toolbar

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.domain.markdown.CalloutKind
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.editor.domain.FormatAction
import app.notekea.editor.domain.LineStyle
import app.notekea.resources.Res
import app.notekea.resources.format_bold_placeholder
import app.notekea.resources.format_callout_abstract
import app.notekea.resources.format_callout_bug
import app.notekea.resources.format_callout_danger
import app.notekea.resources.format_callout_example
import app.notekea.resources.format_callout_failure
import app.notekea.resources.format_callout_info
import app.notekea.resources.format_callout_note
import app.notekea.resources.format_callout_placeholder
import app.notekea.resources.format_callout_question
import app.notekea.resources.format_callout_quote
import app.notekea.resources.format_callout_success
import app.notekea.resources.format_callout_tip
import app.notekea.resources.format_callout_todo
import app.notekea.resources.format_callout_warning
import app.notekea.resources.format_checklist_placeholder
import app.notekea.resources.format_code_placeholder
import app.notekea.resources.format_heading_placeholder
import app.notekea.resources.format_highlight_placeholder
import app.notekea.resources.format_italic_placeholder
import app.notekea.resources.format_list_placeholder
import app.notekea.resources.format_quote_placeholder
import app.notekea.resources.format_strikethrough_placeholder
import app.notekea.resources.format_table_cell
import app.notekea.resources.format_table_column
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun formatActions(): FormatActions {
    val headingPlaceholder = stringResource(Res.string.format_heading_placeholder)
    val listPlaceholder = stringResource(Res.string.format_list_placeholder)

    return FormatActions(
        FormatAction.Wrap(
            MarkdownSyntax.BOLD,
            stringResource(Res.string.format_bold_placeholder)
        ),
        FormatAction.Wrap(
            MarkdownSyntax.ITALIC,
            stringResource(Res.string.format_italic_placeholder)
        ),
        FormatAction.Wrap(
            MarkdownSyntax.STRIKETHROUGH,
            stringResource(Res.string.format_strikethrough_placeholder)
        ),
        FormatAction.Wrap(
            MarkdownSyntax.HIGHLIGHT,
            stringResource(Res.string.format_highlight_placeholder)
        ),
        FormatAction.Wrap(
            MarkdownSyntax.INLINE_CODE,
            stringResource(Res.string.format_code_placeholder)
        ),
        (1..6).map {
            FormatAction.Line(LineStyle.Heading(it), headingPlaceholder)
        },
        FormatAction.Line(LineStyle.Bullet, listPlaceholder),
        FormatAction.Line(LineStyle.Numbered, listPlaceholder),
        FormatAction.Line(
            LineStyle.Checklist,
            stringResource(Res.string.format_checklist_placeholder)
        ),
        FormatAction.Line(
            LineStyle.Quote,
            stringResource(Res.string.format_quote_placeholder)
        ),
        (1..FormatActions.TABLE_MAX_COLUMNS).map {
            stringResource(Res.string.format_table_column, it)
        },
        stringResource(Res.string.format_table_cell),
        stringResource(Res.string.format_callout_placeholder),
        CalloutKind.entries.associateWith {
            stringResource(calloutTitle(it))
        }
    )
}

private fun calloutTitle(kind: CalloutKind): StringResource = when (kind) {
    CalloutKind.NOTE -> Res.string.format_callout_note
    CalloutKind.ABSTRACT -> Res.string.format_callout_abstract
    CalloutKind.INFO -> Res.string.format_callout_info
    CalloutKind.TODO -> Res.string.format_callout_todo
    CalloutKind.TIP -> Res.string.format_callout_tip
    CalloutKind.SUCCESS -> Res.string.format_callout_success
    CalloutKind.QUESTION -> Res.string.format_callout_question
    CalloutKind.WARNING -> Res.string.format_callout_warning
    CalloutKind.FAILURE -> Res.string.format_callout_failure
    CalloutKind.DANGER -> Res.string.format_callout_danger
    CalloutKind.BUG -> Res.string.format_callout_bug
    CalloutKind.EXAMPLE -> Res.string.format_callout_example
    CalloutKind.QUOTE -> Res.string.format_callout_quote
}

@Preview
@Composable
private fun formatActionsPreview() {
    NotekeaPreviewThemes {
        Text(
            formatActions().calloutTitles.values.joinToString()
        )
    }
}
