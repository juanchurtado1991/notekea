package app.notekea.feature.tree.domain.tree

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NaturalNameComparator
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.NoteFile
import app.notekea.core.notes.domain.files.VaultTree
import kotlin.time.Instant

class FlattenTreeUseCase(private val naturalNameComparator: NaturalNameComparator) {
    operator fun invoke(
        tree: VaultTree,
        expandedFolders: Set<RelativePath>,
        sort: TreeSort,
        folder: RelativePath = RelativePath.ROOT
    ): List<TreeRow> {
        val index = TreeIndex(
            tree.folders.groupBy { it.folder },
            tree.notes.values.groupBy { it.file.path.folder },
            tree.attachments.values.groupBy { it.path.folder },
            fileCountsOf(tree)
        )

        return buildList {
            addChildren(
                index,
                folder,
                0,
                expandedFolders,
                sort
            )
        }
    }

    private fun MutableList<TreeRow>.addChildren(
        index: TreeIndex,
        folder: RelativePath,
        depth: Int,
        expandedFolders: Set<RelativePath>,
        sort: TreeSort
    ) {
        subfoldersByName(index = index, folder = folder).forEach { child ->
            val isExpanded = child in expandedFolders

            add(
                TreeRow.Folder(
                    child,
                    depth,
                    index.fileCounts[child] ?: 0,
                    isExpanded
                )
            )

            if (isExpanded) {
                addChildren(
                    index,
                    child,
                    depth + 1,
                    expandedFolders,
                    sort
                )
            }
        }

        val notes = index.notesByParent[folder].orEmpty().map { note ->
            TreeRow.Note(note.file.path, depth, note.file.modifiedAt)
        }

        val files = index.attachmentsByParent[folder].orEmpty().map { file ->
            TreeRow.File(file.path, depth, file.modifiedAt)
        }

        addAll((notes + files).sortedWith(entryOrder(sort)))
    }

    private fun fileCountsOf(tree: VaultTree): Map<RelativePath, Int> {
        val counts = mutableMapOf<RelativePath, Int>()

        val count = { path: RelativePath ->
            path.ancestors.forEach { counts[it] = (counts[it] ?: 0) + 1 }
        }

        // Each key set on its own: joining them would copy every path of the vault first.
        tree.notes.keys.forEach(count)

        tree.attachments.keys.forEach(count)

        return counts
    }

    private fun entryOrder(sort: TreeSort): Comparator<TreeRow> {
        val byName = compareBy(naturalNameComparator) { row: TreeRow -> row.shownName }

        return when (sort) {
            TreeSort.NAME -> {
                byName
            }

            TreeSort.MODIFIED -> {
                compareByDescending<TreeRow, Long?>(nullsFirst()) { modifiedAt(it)?.toEpochMilliseconds() }
                    .then(byName)
            }
        }
    }

    private fun modifiedAt(row: TreeRow): Instant? = when (row) {
        is TreeRow.Note -> row.modifiedAt
        is TreeRow.File -> row.modifiedAt
        is TreeRow.Folder -> null
    }

    private fun subfoldersByName(index: TreeIndex, folder: RelativePath): List<RelativePath> = index
        .foldersByParent[folder]
        .orEmpty()
        .sortedWith(compareBy(naturalNameComparator) { it.name })

    private class TreeIndex(
        val foldersByParent: Map<RelativePath, List<RelativePath>>,
        val notesByParent: Map<RelativePath, List<NoteEntry>>,
        val attachmentsByParent: Map<RelativePath, List<NoteFile>>,
        val fileCounts: Map<RelativePath, Int>
    )
}
