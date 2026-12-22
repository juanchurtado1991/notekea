package app.notekea.core.presentation.designsystem.components.menus

import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

/**
 * The folder menu every folder choice uses: the vault's root (written `""`) then [folders], with [folder] checked (none
 * when null).
 */
fun folderMenuOf(
    folders: List<String>,
    root: String,
    onChoose: (String) -> Unit,
    folder: String?
): List<NotekeaMenuItem> = (listOf("") + folders.filter { it.isNotEmpty() }).map { path ->
    NotekeaMenuItem(
        path.ifEmpty { root },
        { onChoose(path) },
        NotekeaIcons.Folder,
        isChecked = path == folder
    )
}
