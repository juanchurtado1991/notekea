package app.notekea.feature.editor.presentation.toolbar

import androidx.compose.ui.graphics.vector.ImageVector
import app.notekea.core.designsystem.theme.NotekeaIcons
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.resources.Res
import app.notekea.resources.format_bullet_list
import app.notekea.resources.format_checklist
import app.notekea.resources.format_note_link
import app.notekea.resources.format_tag
import app.notekea.resources.format_template
import org.jetbrains.compose.resources.StringResource

internal data class ToolbarTool(
    val icon: ImageVector,
    val label: StringResource,
    val intent: EditorIntent,
    val shortcutHint: String? = null,
    val format: ToolbarFormat? = null
) {
    companion object {
        fun links(conventions: PlatformConventions): List<ToolbarTool> = listOf(
            ToolbarTool(
                NotekeaIcons.NoteLink,
                Res.string.format_note_link,
                EditorIntent.OnNoteLinkRequest,
                conventions.shortcutLabel(conventions.noteLinkShortcut),
                ToolbarFormat.NOTE_LINK
            ),
            ToolbarTool(
                NotekeaIcons.Tag,
                Res.string.format_tag,
                EditorIntent.OnTagRequest,
                format = ToolbarFormat.TAG
            )
        )

        fun lists(actions: FormatActions): List<ToolbarTool> = listOf(
            ToolbarTool(
                NotekeaIcons.Checklist,
                Res.string.format_checklist,
                EditorIntent.OnFormat(actions.checklist),
                format = ToolbarFormat.CHECKLIST
            ),
            ToolbarTool(
                NotekeaIcons.BulletList,
                Res.string.format_bullet_list,
                EditorIntent.OnFormat(actions.bulletList),
                format = ToolbarFormat.BULLET_LIST
            )
        )

        fun template(conventions: PlatformConventions): ToolbarTool = ToolbarTool(
            NotekeaIcons.Template,
            Res.string.format_template,
            EditorIntent.OnTemplateRequest,
            conventions.shortcutLabel(conventions.templateShortcut)
        )
    }
}
