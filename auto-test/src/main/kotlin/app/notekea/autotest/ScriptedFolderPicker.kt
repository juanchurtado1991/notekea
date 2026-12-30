package app.notekea.autotest

import app.notekea.vault.domain.FolderPicker

class ScriptedFolderPicker : FolderPicker {
    var nextPick: String? = null

    override suspend fun pickFolder(initialPath: String?): String? = nextPick
}
