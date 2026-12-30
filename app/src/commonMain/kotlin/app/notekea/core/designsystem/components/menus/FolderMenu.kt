package app.notekea.core.designsystem.components.menus

import app.notekea.core.designsystem.theme.NotekeaIcons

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
