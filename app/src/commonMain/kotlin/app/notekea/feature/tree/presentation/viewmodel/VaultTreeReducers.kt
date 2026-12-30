package app.notekea.feature.tree.presentation.viewmodel

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.NoteFile
import app.notekea.core.notes.domain.files.VaultTree
import app.notekea.core.notes.domain.links.LinkUpdateResult
import app.notekea.feature.tree.domain.files.FollowedLink
import app.notekea.feature.tree.domain.files.TrashLocation
import app.notekea.feature.tree.domain.tree.TreeRow
import app.notekea.feature.tree.presentation.model.RenameDraft
import app.notekea.feature.tree.presentation.model.TreeNotice
import app.notekea.feature.tree.presentation.model.VaultTreeIntent
import app.notekea.feature.tree.presentation.model.VaultTreeState

// Rows are not computed here: the ViewModel flattens the tree after tree, expansion or sort changes.

internal fun targetFolder(state: VaultTreeState): RelativePath {
    val selected = state.selectedPath ?: return RelativePath.ROOT
    return if (selected in state.tree.folders) selected else selected.folder
}

internal fun reduceTreeLoaded(state: VaultTreeState, tree: VaultTree): VaultTreeState {
    // An entry being named is kept even if missing: an older tree read may arrive and drop its field.
    val current = state.renaming?.let { tree.withEntryOf(state.tree, it.path) } ?: tree

    // A selected note is kept even if gone, so the editor's unsaved text is never dropped silently.
    val selected = state.selectedPath?.takeIf {
        it.isMarkdown ||
            it in current.folders ||
            it in current.notes ||
            it in current.attachments
    }

    val marked = state.marked.filterTo(mutableSetOf()) {
        it in current.folders ||
            it in current.notes ||
            it in current.attachments
    }

    return state.copy(
        isLoading = false,
        tree = current,
        selectedPath = selected,
        marked = marked,
        loadError = null
    )
}

private fun VaultTree.withEntryOf(shown: VaultTree, path: RelativePath): VaultTree {
    if (path in this) return this
    val note = shown.notes[path]
    val file = shown.attachments[path]

    return when {
        note != null -> withNote(note)
        file != null -> withAttachment(file)
        path in shown.folders -> withFolder(path)
        else -> this
    }
}

internal fun reduceLoadFailed(
    state: VaultTreeState,
    error: NotesError
): VaultTreeState = state.copy(isLoading = false, loadError = error)

internal fun reduceToggleFolder(state: VaultTreeState, folder: RelativePath): VaultTreeState {
    val isExpanded = folder in state.preferences.expandedFolders

    val isSelectionHidden = isExpanded &&
        state.selectedPath?.let { it != folder && it.isWithin(folder) } == true

    return withExpanded(state) { if (isExpanded) it - folder else it + folder }.copy(
        selectedPath = if (isSelectionHidden) folder else state.selectedPath
    )
}

internal fun reduceRowClick(state: VaultTreeState, path: RelativePath): VaultTreeState {
    val selected = state.copy(selectedPath = path, marked = emptySet())

    return if (path in state.tree.folders) {
        reduceToggleFolder(selected, path)
    } else {
        selected
    }
}

internal fun reduceSelectionMove(state: VaultTreeState, step: Int): VaultTreeState {
    if (state.rows.isEmpty()) return state

    val current = state.rows.indexOfFirst { it.path == state.selectedPath }

    val next = if (current < 0) {
        0
    } else {
        (current + step).coerceIn(0, state.rows.lastIndex)
    }

    return state.copy(selectedPath = state.rows[next].path, marked = emptySet())
}

internal fun reduceExpandSelected(state: VaultTreeState): VaultTreeState {
    val folder = state.rows.firstOrNull {
        it.path == state.selectedPath
    } as? TreeRow.Folder ?: return state

    if (!folder.isExpanded) return withExpanded(state) { it + folder.path }

    val firstChild = state
        .rows
        .getOrNull(state.rows.indexOf(folder) + 1)
        ?.takeIf { it.depth > folder.depth }

    return firstChild?.let { state.copy(selectedPath = it.path, marked = emptySet()) } ?: state
}

internal fun reduceCollapseSelected(state: VaultTreeState): VaultTreeState {
    val row = state.rows.firstOrNull { it.path == state.selectedPath } ?: return state

    if (row is TreeRow.Folder && row.isExpanded) {
        return withExpanded(state) { it - row.path }
    }

    val parent = row.path.parent?.takeUnless { it.isRoot } ?: return state

    return state.copy(selectedPath = parent, marked = emptySet())
}

internal fun reduceReveal(state: VaultTreeState, path: RelativePath): VaultTreeState =
    withExpanded(state) { it + path.ancestors }.copy(selectedPath = path, marked = emptySet())

internal fun reduceRenameStart(
    state: VaultTreeState,
    path: RelativePath
): VaultTreeState = withSidebarShown(withExpanded(state) { it + path.ancestors }).copy(
    selectedPath = path,
    renaming = RenameDraft(path, path.nameWithoutExtension),
    actionError = null
)

internal fun reduceRenamed(
    state: VaultTreeState,
    from: RelativePath,
    to: RelativePath
): VaultTreeState = withExpanded(state) { folders -> folders.map { it.rebased(from, to) }.toSet() }.copy(
    tree = state.tree.renamed(from, to),
    selectedPath = state.selectedPath?.rebased(from, to),
    marked = state.marked.map { it.rebased(from, to) }.toSet(),
    renaming = state.renaming?.takeUnless { it.path.isWithin(from) }
)

internal fun reduceCreated(
    state: VaultTreeState,
    outcome: Outcome<RelativePath, NotesError>,
    isFolder: Boolean
): VaultTreeState = when (outcome) {
    is Outcome.Failure -> {
        withSidebarShown(state).copy(actionError = outcome.error)
    }

    is Outcome.Success -> {
        val path = outcome.value

        val tree = if (isFolder) {
            state.tree.withFolder(path)
        } else {
            state.tree.withNote(placeholderNote(path))
        }

        reduceRenameStart(state.copy(tree = tree, marked = emptySet()), path)
    }
}

internal fun reduceFollowedLink(
    state: VaultTreeState,
    outcome: Outcome<FollowedLink, NotesError>
): VaultTreeState = when (outcome) {
    is Outcome.Failure -> {
        when (val error = outcome.error) {
            is NotesError.DayUnclear -> state.copy(unclearToday = error)
            else -> state.copy(actionError = error)
        }
    }

    is Outcome.Success -> {
        val followed = outcome.value

        val tree = if (followed.isNew) {
            state.tree.withNote(placeholderNote(followed.path))
        } else {
            state.tree
        }

        reduceReveal(state.copy(tree = tree), followed.path)
    }
}

internal fun reduceDeleted(
    state: VaultTreeState,
    path: RelativePath,
    outcome: Outcome<TrashLocation, NotesError>
): VaultTreeState = when (outcome) {
    is Outcome.Failure -> {
        state.copy(actionError = outcome.error)
    }

    is Outcome.Success -> {
        val notice = TreeNotice.MovedToVaultTrash(name = path.nameWithoutExtension).takeIf {
            outcome.value == TrashLocation.VAULT_TRASH_FOLDER
        }

        reduceGone(state, path).copy(notice = notice)
    }
}

internal fun reduceGone(state: VaultTreeState, path: RelativePath): VaultTreeState {
    val isSelected = state.selectedPath?.isWithin(path) == true

    return withExpanded(state) { folders -> folders.filterNot { it.isWithin(path) }.toSet() }.copy(
        tree = state.tree.without(path),
        selectedPath = if (isSelected) neighborOf(state.rows, path) else state.selectedPath
    )
}

internal fun reduceLinksUpdated(state: VaultTreeState, result: LinkUpdateResult): VaultTreeState = state.copy(
    notice = TreeNotice.LinksUpdated(result.updated.map { it.nameWithoutExtension }.sorted(), result.skipped.size)
)

internal fun unsavedNotice(intent: VaultTreeIntent.OnUnsavedKept): TreeNotice = TreeNotice.UnsavedKept(
    intent.note.nameWithoutExtension,
    intent.copy?.nameWithoutExtension
)

internal fun withSidebarShown(state: VaultTreeState): VaultTreeState = state.withPreferences {
    it.copy(isSidebarCollapsed = false)
}

private fun withExpanded(
    state: VaultTreeState,
    change: (Set<RelativePath>) -> Set<RelativePath>
): VaultTreeState = state.withPreferences { it.copy(change(it.expandedFolders)) }

private fun neighborOf(rows: List<TreeRow>, path: RelativePath): RelativePath? {
    val index = rows.indexOfFirst { it.path == path }

    if (index < 0) return null

    val after = rows.drop(n = index + 1).firstOrNull {
        !it.path.isWithin(path)
    }

    return (after ?: rows.getOrNull(index - 1))?.path
}

private fun placeholderNote(path: RelativePath): NoteEntry = NoteEntry(NoteFile(path, null, null), NoteMetadata.NONE)
