package app.notekea.editor.presentation.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.domain.markdown.CalloutKind
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.components.NotekeaGridSizePicker
import app.notekea.core.presentation.designsystem.components.markdown.calloutIcon
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuButton
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.editor.domain.CodeLanguages
import app.notekea.editor.domain.FormatAction
import app.notekea.editor.domain.PieceContent
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorPreviewData
import app.notekea.editor.presentation.model.PropertyChoices
import app.notekea.editor.presentation.properties.addPropertySections
import app.notekea.editor.presentation.toolbar.FormatActions
import app.notekea.editor.presentation.toolbar.ToolbarFit
import app.notekea.editor.presentation.toolbar.formatActions
import app.notekea.editor.presentation.toolbar.shortcutLabel
import app.notekea.resources.Res
import app.notekea.resources.format_attach
import app.notekea.resources.format_attach_hint
import app.notekea.resources.format_bullet_list
import app.notekea.resources.format_callout
import app.notekea.resources.format_callout_folded
import app.notekea.resources.format_callout_folded_hint
import app.notekea.resources.format_callout_hint
import app.notekea.resources.format_chart
import app.notekea.resources.format_chart_hint
import app.notekea.resources.format_checklist
import app.notekea.resources.format_code_block
import app.notekea.resources.format_code_plain
import app.notekea.resources.format_divider
import app.notekea.resources.format_highlight
import app.notekea.resources.format_inline_code
import app.notekea.resources.format_more
import app.notekea.resources.format_note_embed
import app.notekea.resources.format_note_embed_hint
import app.notekea.resources.format_note_link
import app.notekea.resources.format_numbered_list
import app.notekea.resources.format_query
import app.notekea.resources.format_query_hint
import app.notekea.resources.format_quote
import app.notekea.resources.format_strikethrough
import app.notekea.resources.format_study_card
import app.notekea.resources.format_study_card_hint
import app.notekea.resources.format_table
import app.notekea.resources.format_table_size
import app.notekea.resources.format_tag
import app.notekea.resources.format_template
import app.notekea.resources.format_web_link
import app.notekea.resources.properties_add
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val NEW_QUERY = PieceContent.Query(FormatActions.QUERY_TEXT)

/** The buttons [fit] leaves out of the bar, as items for the top of More: the links, the lists and the template. */
@Composable
private fun overflowItems(
    fit: ToolbarFit,
    actions: FormatActions,
    platformConventions: PlatformConventions,
    onIntent: (EditorIntent) -> Unit
): List<List<NotekeaMenuItem>> {
    val format = { action: FormatAction -> onIntent(EditorIntent.OnFormat(action)) }

    val links = listOf(
        moreItem(
            NotekeaIcons.NoteLink,
            Res.string.format_note_link,
            platformConventions.shortcutLabel(
                platformConventions.noteLinkShortcut
            )
        ) { onIntent(EditorIntent.OnNoteLinkRequest) },
        moreItem(
            NotekeaIcons.Tag,
            Res.string.format_tag
        ) { onIntent(EditorIntent.OnTagRequest) }
    )

    val lists = listOf(
        moreItem(
            NotekeaIcons.Checklist,
            Res.string.format_checklist
        ) { format(actions.checklist) },
        moreItem(
            NotekeaIcons.BulletList,
            Res.string.format_bullet_list
        ) { format(actions.bulletList) },
        moreItem(
            NotekeaIcons.Template,
            Res.string.format_template,
            platformConventions.shortcutLabel(
                platformConventions.templateShortcut
            )
        ) { onIntent(EditorIntent.OnTemplateRequest) }
    )

    return listOfNotNull(links.takeUnless { fit.showsLinks }, lists.takeUnless { fit.showsLists })
}

/**
 * The buttons that do not fit ([fit]) first, then the buttons used less often: Strikethrough, Highlight and Inline
 * code; Web link and Numbered list; Callout and Code block (types beside the menu), Query, Image or file, Embed a note;
 * Add property; Quote, Divider, Table, Chart and Study card.
 */
@Composable
internal fun MoreMenu(
    actions: FormatActions,
    propertyChoices: PropertyChoices,
    platformConventions: PlatformConventions,
    onIntent: (EditorIntent) -> Unit,
    fit: ToolbarFit
) {
    val overflow = overflowItems(
        fit,
        actions,
        platformConventions,
        onIntent
    )

    val shortcut = platformConventions.shortcutLabel(platformConventions.webLinkShortcut)

    val format = { action: FormatAction -> onIntent(EditorIntent.OnFormat(action)) }

    NotekeaMenuButton(
        NotekeaIcons.More,
        stringResource(Res.string.format_more),
        overflow + listOf(
            textItems(actions, format),
            listOf(
                moreItem(
                    NotekeaIcons.WebLink,
                    Res.string.format_web_link,
                    shortcut
                ) { onIntent(EditorIntent.OnPieceAdd(FormatActions.NEW_WEB_LINK)) },
                moreItem(
                    NotekeaIcons.NumberedList,
                    Res.string.format_numbered_list
                ) { format(actions.numberedList) }
            ),
            insertItems(actions, format, onIntent),
            listOf(addPropertyItem(propertyChoices, onIntent)),
            listOf(
                moreItem(
                    NotekeaIcons.Quote,
                    Res.string.format_quote
                ) { format(actions.quote) },
                moreItem(
                    NotekeaIcons.Divider,
                    Res.string.format_divider
                ) { format(FormatAction.Divider) },
                tableItem(actions, format),
                NotekeaMenuItem(
                    stringResource(Res.string.format_chart),
                    { onIntent(EditorIntent.OnChartInsert) },
                    NotekeaIcons.Chart,
                    supportingText = stringResource(Res.string.format_chart_hint)
                ),
                NotekeaMenuItem(
                    stringResource(Res.string.format_study_card),
                    { onIntent(EditorIntent.OnCardOpen) },
                    NotekeaIcons.Study,
                    supportingText = stringResource(Res.string.format_study_card_hint)
                )
            )
        ),
        takesFocus = false
    )
}

/** What is put in the note whole: a callout, code, a query, a file and another note. */
@Composable
private fun insertItems(
    actions: FormatActions,
    format: (FormatAction) -> Unit,
    onIntent: (EditorIntent) -> Unit
): List<NotekeaMenuItem> = listOf(
    calloutItem(actions, format),
    codeBlockItem(onIntent),
    NotekeaMenuItem(
        stringResource(Res.string.format_query),
        { onIntent(EditorIntent.OnPieceAdd(NEW_QUERY)) },
        NotekeaIcons.Query,
        supportingText = stringResource(Res.string.format_query_hint)
    ),
    NotekeaMenuItem(
        stringResource(Res.string.format_attach),
        { onIntent(EditorIntent.OnAttachmentPick) },
        NotekeaIcons.AttachFile,
        supportingText = stringResource(Res.string.format_attach_hint)
    ),
    NotekeaMenuItem(
        stringResource(Res.string.format_note_embed),
        { onIntent(EditorIntent.OnNoteEmbedRequest) },
        NotekeaIcons.Note,
        supportingText = stringResource(Res.string.format_note_embed_hint)
    )
)

/** The formats of words used less often than bold and italic. */
@Composable
private fun textItems(
    actions: FormatActions,
    format: (FormatAction) -> Unit
): List<NotekeaMenuItem> = listOf(
    moreItem(
        NotekeaIcons.Strikethrough,
        Res.string.format_strikethrough
    ) { format(actions.strikethrough) },
    moreItem(
        NotekeaIcons.Highlight,
        Res.string.format_highlight
    ) { format(actions.highlight) },
    moreItem(
        NotekeaIcons.InlineCode,
        Res.string.format_inline_code
    ) { format(actions.inlineCode) }
)

/** Add property: the properties of "Add property" beside the menu, those the note has not offered. */
@Composable
private fun addPropertyItem(
    choices: PropertyChoices,
    onIntent: (EditorIntent) -> Unit
): NotekeaMenuItem = NotekeaMenuItem(
    stringResource(Res.string.properties_add),
    {},
    NotekeaIcons.AddRow,
    items = addPropertySections(choices.keys, choices.custom, onIntent)
)

/** Callout: its types with their icons beside the menu, "Start folded" first, explained, so it is in view. */
@Composable
private fun calloutItem(actions: FormatActions, format: (FormatAction) -> Unit): NotekeaMenuItem {
    // Read when an item is clicked, never captured: the open menu may still hold the items of an earlier composition.
    val isFolded = remember { mutableStateOf(false) }

    val callouts = CalloutKind.entries.map { kind ->
        NotekeaMenuItem(
            actions.calloutTitles.getValue(kind),
            {
                format(
                    actions.callout(kind, isFolded.value)
                )
            },
            calloutIcon(kind)
        )
    }

    val folded = NotekeaMenuItem(
        stringResource(Res.string.format_callout_folded),
        { isFolded.value = !isFolded.value },
        supportingText = stringResource(Res.string.format_callout_folded_hint),
        isChecked = isFolded.value,
        keepsMenuOpen = true
    )

    return NotekeaMenuItem(
        stringResource(Res.string.format_callout),
        {},
        NotekeaIcons.Callout,
        supportingText = stringResource(Res.string.format_callout_hint),
        items = listOf(listOf(folded), callouts)
    )
}

/** Code block: plain text, then the most used languages, which Preview colors, beside the menu. */
@Composable
private fun codeBlockItem(onIntent: (EditorIntent) -> Unit): NotekeaMenuItem {
    val add = { language: String ->
        val code = PieceContent.Code(language, "")
        onIntent(EditorIntent.OnPieceAdd(code))
    }

    val plain = NotekeaMenuItem(
        stringResource(Res.string.format_code_plain),
        { add("") }
    )

    val languages = CodeLanguages.BY_NAME.map { (name, fence) ->
        NotekeaMenuItem(
            name,
            { add(fence) }
        )
    }

    return NotekeaMenuItem(
        stringResource(Res.string.format_code_block),
        {},
        NotekeaIcons.CodeBlock,
        items = listOf(listOf(plain), languages)
    )
}

/** Table: its size picked on a grid beside the menu. */
@Composable
private fun tableItem(
    actions: FormatActions,
    format: (FormatAction) -> Unit
): NotekeaMenuItem = NotekeaMenuItem(
    stringResource(Res.string.format_table),
    {},
    NotekeaIcons.Table,
    submenu = { onChosen ->
        fun pick(columns: Int, rows: Int) {
            onChosen()

            format(
                actions.table(columns, rows)
            )
        }

        NotekeaGridSizePicker(
            FormatActions.TABLE_MAX_COLUMNS,
            FormatActions.TABLE_MAX_ROWS,
            { columns, rows ->
                stringResource(Res.string.format_table_size, columns, rows)
            },
            { columns, rows -> pick(columns, rows) }
        )
    }
)

@Composable
private fun moreItem(
    icon: ImageVector,
    label: StringResource,
    shortcutHint: String? = null,
    onClick: () -> Unit
): NotekeaMenuItem = NotekeaMenuItem(
    stringResource(label),
    onClick,
    icon,
    shortcutHint
)

@Preview
@Composable
private fun MoreMenuPreview() {
    NotekeaPreviewThemes {
        MoreMenu(
            formatActions(),
            PropertyChoices(),
            EditorPreviewData.platformConventions,
            {},
            ToolbarFit.TEXT_ONLY
        )
    }
}
