package app.notekea.tree.domain

import app.notekea.core.notes.domain.RelativePath

object TreeDrop {
    fun folderFor(dragged: RelativePath, over: TreeRow?): RelativePath? {
        val folder = when (over) {
            null -> RelativePath.ROOT
            is TreeRow.Folder -> over.path
            else -> over.path.folder
        }

        val isSame = folder == dragged.folder

        return folder.takeIf {
            !isSame && !isIntoItself(dragged, folder)
        }
    }

    fun isIntoItself(dragged: RelativePath, folder: RelativePath): Boolean = !folder.isRoot && folder.isWithin(dragged)
}
