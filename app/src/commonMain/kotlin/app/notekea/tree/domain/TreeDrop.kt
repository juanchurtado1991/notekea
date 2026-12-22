package app.notekea.tree.domain

import app.notekea.core.notes.domain.RelativePath

/**
 * Where an entry dragged in the tree would go when let go over a row: into that folder, or beside that note (its
 * folder), or to the vault's root over the empty part. Null where a drop would change nothing or cannot be: where it
 * already is, and a folder into itself.
 */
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

    /** Whether [folder] is [dragged] or inside it: nothing moves there. */
    fun isIntoItself(dragged: RelativePath, folder: RelativePath): Boolean = !folder.isRoot && folder.isWithin(dragged)
}
