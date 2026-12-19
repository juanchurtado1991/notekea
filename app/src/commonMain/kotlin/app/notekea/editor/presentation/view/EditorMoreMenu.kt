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

private val NEW_QUERY = PieceContent.Query(text = FormatActions.QUERY_TEXT)

/** The buttons [fit] leaves out of the bar, as items for the top of More: the links, the lists and the template. */
@Composable
private fun overflowItems(
    fit: ToolbarFit,
    actions: FormatActions,
    platformConventions: PlatformConventions,
    onIntent: (EditorIntent) -> Unit
): List<List<NotekeaMenuItem>> {
    val format = { action: FormatAction -> onIntent(EditorIntent.OnFormat(action = action)) }

    val links = listOf(
        moreItem(
            icon = NotekeaIcons.NoteLink,
            label = Res.string.format_note_link,
            shortcutHint = platformConventions.shortcutLabel(
                shortcut = platformConventions.noteLinkShortcut
            )
        ) { onIntent(EditorIntent.OnNoteLinkRequest) },
        moreItem(
            icon = NotekeaIcons.Tag,
            label = Res.string.format_tag
        ) { onIntent(EditorIntent.OnTagRequest) }
    )

    val lists = listOf(
        moreItem(
            icon = NotekeaIcons.Checklist,
            label = Res.string.format_checklist
        ) { format(actions.checklist) },
        moreItem(
            icon = NotekeaIcons.BulletList,
            label = Res.string.format_bullet_list
        ) { format(actions.bulletList) },
        moreItem(
            icon = NotekeaIcons.Template,
            label = Res.string.format_template,
            shortcutHint = platformConventions.shortcutLabel(
                shortcut = platformConventions.templateShortcut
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
        fit = fit,
        actions = actions,
        platformConventions = platformConventions,
        onIntent = onIntent
    )

    val shortcut = platformConventions.shortcutLabel(shortcut = platformConventions.webLinkShortcut)

    val format = { action: FormatAction -> onIntent(EditorIntent.OnFormat(action = action)) }

    NotekeaMenuButton(
        icon = NotekeaIcons.More,
        label = stringResource(resource = Res.string.format_more),
        sections = overflow + listOf(
            textItems(actions = actions, format = format),
            listOf(
                moreItem(
                    icon = NotekeaIcons.WebLink,
                    label = Res.string.format_web_link,
                    shortcutHint = shortcut
                ) { onIntent(EditorIntent.OnPieceAdd(content = FormatActions.NEW_WEB_LINK)) },
                moreItem(
                    icon = NotekeaIcons.NumberedList,
                    label = Res.string.format_numbered_list
                ) { format(actions.numberedList) }
            ),
            insertItems(actions = actions, format = format, onIntent = onIntent),
            listOf(addPropertyItem(choices = propertyChoices, onIntent = onIntent)),
            listOf(
                moreItem(
                    icon = NotekeaIcons.Quote,
                    label = Res.string.format_quote
                ) { format(actions.quote) },
                moreItem(
                    icon = NotekeaIcons.Divider,
                    label = Res.string.format_divider
                ) { format(FormatAction.Divider) },
                tableItem(actions = actions, format = format),
                NotekeaMenuItem(
                    label = stringResource(resource = Res.string.format_chart),
                    onClick = { onIntent(EditorIntent.OnChartInsert) },
                    icon = NotekeaIcons.Chart,
                    supportingText = stringResource(resource = Res.string.format_chart_hint)
                ),
                NotekeaMenuItem(
                    label = stringResource(resource = Res.string.format_study_card),
                    onClick = { onIntent(EditorIntent.OnCardOpen) },
                    icon = NotekeaIcons.Study,
                    supportingText = stringResource(resource = Res.string.format_study_card_hint)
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
    calloutItem(actions = actions, format = format),
    codeBlockItem(onIntent = onIntent),
    NotekeaMenuItem(
        label = stringResource(resource = Res.string.format_query),
        onClick = { onIntent(EditorIntent.OnPieceAdd(content = NEW_QUERY)) },
        icon = NotekeaIcons.Query,
        supportingText = stringResource(resource = Res.string.format_query_hint)
    ),
    NotekeaMenuItem(
        label = stringResource(resource = Res.string.format_attach),
        onClick = { onIntent(EditorIntent.OnAttachmentPick) },
        icon = NotekeaIcons.AttachFile,
        supportingText = stringResource(resource = Res.string.format_attach_hint)
    ),
    NotekeaMenuItem(
        label = stringResource(resource = Res.string.format_note_embed),
        onClick = { onIntent(EditorIntent.OnNoteEmbedRequest) },
        icon = NotekeaIcons.Note,
        supportingText = stringResource(resource = Res.string.format_note_embed_hint)
    )
)

/** The formats of words used less often than bold and italic. */
@Composable
private fun textItems(
    actions: FormatActions,
    format: (FormatAction) -> Unit
): List<NotekeaMenuItem> = listOf(
    moreItem(
        icon = NotekeaIcons.Strikethrough,
        label = Res.string.format_strikethrough
    ) { format(actions.strikethrough) },
    moreItem(
        icon = NotekeaIcons.Highlight,
        label = Res.string.format_highlight
    ) { format(actions.highlight) },
    moreItem(
        icon = NotekeaIcons.InlineCode,
        label = Res.string.format_inline_code
    ) { format(actions.inlineCode) }
)

/** Add property: the properties of "Add property" beside the menu, those the note has not offered. */
@Composable
private fun addPropertyItem(
    choices: PropertyChoices,
    onIntent: (EditorIntent) -> Unit
): NotekeaMenuItem = NotekeaMenuItem(
    label = stringResource(resource = Res.string.properties_add),
    onClick = {},
    icon = NotekeaIcons.AddRow,
    items = addPropertySections(keys = choices.keys, custom = choices.custom, onIntent = onIntent)
)

/** Callout: its types with their icons beside the menu, "Start folded" first, explained, so it is in view. */
@Composable
private fun calloutItem(actions: FormatActions, format: (FormatAction) -> Unit): NotekeaMenuItem {
    // Read when an item is clicked, never captured: the open menu may still hold the items of an earlier composition.
    val isFolded = remember { mutableStateOf(value = false) }

    val callouts = CalloutKind.entries.map { kind ->
        NotekeaMenuItem(
            label = actions.calloutTitles.getValue(kind),
            onClick = {
                format(
                    actions.callout(kind = kind, isFolded = isFolded.value)
                )
            },
            icon = calloutIcon(kind = kind)
        )
    }

    val folded = NotekeaMenuItem(
        label = stringResource(resource = Res.string.format_callout_folded),
        onClick = { isFolded.value = !isFolded.value },
        supportingText = stringResource(resource = Res.string.format_callout_folded_hint),
        isChecked = isFolded.value,
        keepsMenuOpen = true
    )

    return NotekeaMenuItem(
        label = stringResource(resource = Res.string.format_callout),
        onClick = {},
        icon = NotekeaIcons.Callout,
        supportingText = stringResource(resource = Res.string.format_callout_hint),
        items = listOf(listOf(folded), callouts)
    )
}

/** Code block: plain text, then the most used languages, which Preview colors, beside the menu. */
@Composable
private fun codeBlockItem(onIntent: (EditorIntent) -> Unit): NotekeaMenuItem {
    val add = { language: String ->
        val code = PieceContent.Code(language = language, text = "")
        onIntent(EditorIntent.OnPieceAdd(content = code))
    }

    val plain = NotekeaMenuItem(
        label = stringResource(resource = Res.string.format_code_plain),
        onClick = { add("") }
    )

    val languages = CodeLanguages.BY_NAME.map { (name, fence) ->
        NotekeaMenuItem(
            label = name,
            onClick = { add(fence) }
        )
    }

    return NotekeaMenuItem(
        label = stringResource(resource = Res.string.format_code_block),
        onClick = {},
        icon = NotekeaIcons.CodeBlock,
        items = listOf(listOf(plain), languages)
    )
}

/** Table: its size picked on a grid beside the menu. */
@Composable
private fun tableItem(
    actions: FormatActions,
    format: (FormatAction) -> Unit
): NotekeaMenuItem = NotekeaMenuItem(
    label = stringResource(resource = Res.string.format_table),
    onClick = {},
    icon = NotekeaIcons.Table,
    submenu = { onChosen ->
        fun pick(columns: Int, rows: Int) {
            onChosen()

            format(
                actions.table(columns = columns, rows = rows)
            )
        }

        NotekeaGridSizePicker(
            columns = FormatActions.TABLE_MAX_COLUMNS,
            rows = FormatActions.TABLE_MAX_ROWS,
            label = { columns, rows ->
                stringResource(Res.string.format_table_size, columns, rows)
            },
            onPick = { columns, rows -> pick(columns, rows) }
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
    label = stringResource(resource = label),
    onClick = onClick,
    icon = icon,
    shortcutHint = shortcutHint
)

@Preview
@Composable
private fun MoreMenuPreview() {
    NotekeaPreviewThemes {
        MoreMenu(
            actions = formatActions(),
            propertyChoices = PropertyChoices(),
            platformConventions = EditorPreviewData.platformConventions,
            onIntent = {},
            fit = ToolbarFit.TEXT_ONLY
        )
    }
}
