package app.notekea.chat.presentation.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.components.menus.NotekeaFolderLabels
import app.notekea.core.presentation.designsystem.components.menus.NotekeaFolderPicker
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.resources.Res
import app.notekea.resources.chat_action_folder_name
import app.notekea.resources.chat_action_in
import app.notekea.resources.chat_action_inside
import app.notekea.resources.chat_action_new_folder
import app.notekea.resources.chat_action_root

/** The folders a note the chat creates can go to, for the cards of the answers below. */
internal val LocalVaultFolders = staticCompositionLocalOf { emptyList<RelativePath>() }

/**
 * Where a card's new note will be created: "Save in" and the folder ([NotekeaFolderPicker]), or a new folder named and
 * placed there, seen and changed ([onChoose]) before Do it.
 */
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

@Preview
@Composable
private fun ChatNotePlacePreview() {
    NotekeaPreviewThemes {
        ChatNotePlace(
            RelativePath("Projects"),
            listOf(RelativePath.ROOT, RelativePath("Projects")),
            {}
        )
    }
}
