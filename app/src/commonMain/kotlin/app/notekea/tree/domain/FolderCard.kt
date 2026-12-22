package app.notekea.tree.domain

import app.notekea.core.notes.domain.RelativePath

data class FolderCard(
    val path: RelativePath,
    val kind: Kind
) {
    enum class Kind {
        FOLDER,
        NOTE,
        IMAGE,
        FILE
    }
}
