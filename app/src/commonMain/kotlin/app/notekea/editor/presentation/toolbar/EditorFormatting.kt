package app.notekea.editor.presentation.toolbar

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.platform.domain.Shortcut
import app.notekea.core.presentation.designsystem.components.layout.NotekeaToolbarGroups
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuButton
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.platform.label
import app.notekea.editor.domain.FormatAction
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorPreviewData
import app.notekea.editor.presentation.model.PropertyChoices
import app.notekea.editor.presentation.view.MoreMenu
import app.notekea.resources.Res
import app.notekea.resources.editor_toolbar_label
import app.notekea.resources.format_bold
import app.notekea.resources.format_bullet_list
import app.notekea.resources.format_checklist
import app.notekea.resources.format_heading
import app.notekea.resources.format_heading_4
import app.notekea.resources.format_heading_5
import app.notekea.resources.format_heading_6
import app.notekea.resources.format_heading_large
import app.notekea.resources.format_heading_medium
import app.notekea.resources.format_heading_small
import app.notekea.resources.format_italic
import app.notekea.resources.format_note_link
import app.notekea.resources.format_tag
import app.notekea.resources.format_template
import org.jetbrains.compose.resources.stringResource

/**
 * The formatting buttons, in groups: Heading, Bold, Italic · Link to a note, Tag · Checklist, Bulleted
 * list · Insert template · More, which holds the rest (Web link, Numbered list, Callout, Code block, Image or file,
 * Quote, Divider, Table), so the bar stays short and calm. The groups [fit] leaves out open from the top of More.
 */
@Composable
internal fun FormattingGroups(
    fit: ToolbarFit,
    active: Set<ToolbarFormat>,
    propertyChoices: PropertyChoices,
    platformConventions: PlatformConventions,
    onIntent: (EditorIntent) -> Unit
) {
    val format = { action: FormatAction -> onIntent(EditorIntent.OnFormat(action)) }

    val actions = formatActions()
    val label = stringResource(Res.string.editor_toolbar_label)

    val text: @Composable RowScope.() -> Unit = {
        TextGroup(
            actions,
            active,
            platformConventions,
            format
        )
    }

    val links: @Composable RowScope.() -> Unit = {
        LinkGroup(active, platformConventions, onIntent)
    }

    val lists: @Composable RowScope.() -> Unit = {
        ListGroup(actions, active, format)
    }

    val template: @Composable RowScope.() -> Unit = {
        TemplateButton(platformConventions, onIntent)
    }

    val more: @Composable RowScope.() -> Unit = {
        MoreMenu(
            actions,
            propertyChoices,
            platformConventions,
            onIntent,
            fit
        )
    }

    NotekeaToolbarGroups(
        modifier = Modifier.semantics { contentDescription = label },
        groups = listOfNotNull(
            text,
            links.takeIf { fit.showsLinks },
            lists.takeIf { fit.showsLists },
            template.takeIf { fit.showsLists },
            more
        )
    )
}

/** Link to a note (chosen in the quick switcher) and Tag (chosen in the tag picker). */
@Composable
private fun LinkGroup(
    active: Set<ToolbarFormat>,
    platformConventions: PlatformConventions,
    onIntent: (EditorIntent) -> Unit
) {
    ToolbarButton(
        NotekeaIcons.NoteLink,
        Res.string.format_note_link,
        { onIntent(EditorIntent.OnNoteLinkRequest) },
        platformConventions.shortcutLabel(
            platformConventions.noteLinkShortcut
        ),
        ToolbarFormat.NOTE_LINK in active
    )

    ToolbarButton(
        NotekeaIcons.Tag,
        Res.string.format_tag,
        { onIntent(EditorIntent.OnTagRequest) },
        isMarked = ToolbarFormat.TAG in active
    )
}

/** Checklist and Bulleted list, the lists used most. */
@Composable
private fun ListGroup(
    actions: FormatActions,
    active: Set<ToolbarFormat>,
    format: (FormatAction) -> Unit
) {
    ToolbarButton(
        NotekeaIcons.Checklist,
        Res.string.format_checklist,
        { format(actions.checklist) },
        isMarked = ToolbarFormat.CHECKLIST in active
    )

    ToolbarButton(
        NotekeaIcons.BulletList,
        Res.string.format_bullet_list,
        { format(actions.bulletList) },
        isMarked = ToolbarFormat.BULLET_LIST in active
    )
}

/** Insert template, which opens the template picker. */
@Composable
private fun TemplateButton(
    platformConventions: PlatformConventions,
    onIntent: (EditorIntent) -> Unit
) {
    ToolbarButton(
        NotekeaIcons.Template,
        Res.string.format_template,
        { onIntent(EditorIntent.OnTemplateRequest) },
        platformConventions.shortcutLabel(
            platformConventions.templateShortcut
        )
    )
}

/** [shortcut] written the way this system writes it. */
internal fun PlatformConventions.shortcutLabel(shortcut: Shortcut): String = shortcut.label(
    operatingSystem
)

/** Heading (a menu of six sizes), Bold and Italic. */
@Composable
private fun TextGroup(
    actions: FormatActions,
    active: Set<ToolbarFormat>,
    platformConventions: PlatformConventions,
    format: (FormatAction) -> Unit
) {
    val sizes = listOf(
        Res.string.format_heading_large,
        Res.string.format_heading_medium,
        Res.string.format_heading_small,
        Res.string.format_heading_4,
        Res.string.format_heading_5,
        Res.string.format_heading_6
    )

    NotekeaMenuButton(
        takesFocus = false,
        isMarked = ToolbarFormat.HEADING in active,
        isColoredOnHover = true,
        icon = NotekeaIcons.Heading,
        label = stringResource(Res.string.format_heading),
        sections = listOf(
            actions
                .headings
                .zip(sizes)
                .map { (heading, size) ->
                    NotekeaMenuItem(
                        stringResource(size),
                        { format(heading) }
                    )
                }
        )
    )

    ToolbarButton(
        NotekeaIcons.Bold,
        Res.string.format_bold,
        { format(actions.bold) },
        platformConventions.shortcutLabel(
            platformConventions.boldShortcut
        ),
        ToolbarFormat.BOLD in active
    )

    ToolbarButton(
        NotekeaIcons.Italic,
        Res.string.format_italic,
        { format(actions.italic) },
        platformConventions.shortcutLabel(
            platformConventions.italicShortcut
        ),
        ToolbarFormat.ITALIC in active
    )
}

@Preview
@Composable
private fun FormattingGroupsPreview() {
    NotekeaPreviewThemes {
        FormattingGroups(
            ToolbarFit.ALL,
            setOf(ToolbarFormat.BOLD),
            PropertyChoices(),
            EditorPreviewData.platformConventions,
            {
            }
        )
    }
}
