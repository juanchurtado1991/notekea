package app.notekea.feature.tree.domain.tree

import app.notekea.core.common.files.RelativePath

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
