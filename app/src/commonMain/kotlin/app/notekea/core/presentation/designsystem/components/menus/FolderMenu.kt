package app.notekea.core.presentation.designsystem.components.menus

import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

/**
 * The menu of where something goes, the one every folder choice uses: the vault's root ([root], written `""`) and then
 * [folders], each with its icon, [folder] checked (none when null).
 */
fun folderMenuOf(
    folders: List<String>,
    root: String,
    onChoose: (String) -> Unit,
    folder: String?
): List<NotekeaMenuItem> = (listOf("") + folders.filter { it.isNotEmpty() }).map { path ->
    NotekeaMenuItem(
        label = path.ifEmpty { root },
        onClick = { onChoose(path) },
        icon = NotekeaIcons.Folder,
        isChecked = path == folder
    )
}
