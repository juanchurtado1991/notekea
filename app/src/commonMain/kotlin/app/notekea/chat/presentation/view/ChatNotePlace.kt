package app.notekea.chat.presentation.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.components.menus.NotekeaFolderLabels
import app.notekea.core.presentation.designsystem.components.menus.NotekeaFolderPicker
import app.notekea.resources.Res
import app.notekea.resources.chat_action_folder_name
import app.notekea.resources.chat_action_in
import app.notekea.resources.chat_action_inside
import app.notekea.resources.chat_action_new_folder
import app.notekea.resources.chat_action_root

internal val LocalVaultFolders = staticCompositionLocalOf { emptyList<RelativePath>() }

@Composable
internal fun ChatNotePlace(
    folder: RelativePath,
    folders: List<RelativePath>,
    onChoose: (RelativePath) -> Unit,
    modifier: Modifier = Modifier
) {
    val labels = NotekeaFolderLabels(
        replyString(Res.string.chat_action_in),
        replyString(Res.string.chat_action_root),
        replyString(Res.string.chat_action_new_folder),
        replyString(Res.string.chat_action_inside),
        replyString(Res.string.chat_action_folder_name)
    )

    NotekeaFolderPicker(
        folder.value,
        folders.map { it.value },
        labels,
        { onChoose(RelativePath(it)) },
        modifier
    )
}
