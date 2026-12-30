package app.notekea.feature.vault.domain

class FakeFolderPicker : FolderPicker {
    val initialPaths = mutableListOf<String?>()
    var nextPick: String? = null
    var failure: Throwable? = null

    override suspend fun pickFolder(initialPath: String?): String? {
        initialPaths += initialPath

        failure?.let {
            throw it
        }

        return nextPick
    }
}
