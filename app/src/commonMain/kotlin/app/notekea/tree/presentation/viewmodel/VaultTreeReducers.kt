package app.notekea.tree.presentation.viewmodel

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultTree
import app.notekea.core.notes.domain.links.LinkUpdateResult
import app.notekea.tree.domain.FollowedLink
import app.notekea.tree.domain.TrashLocation
import app.notekea.tree.domain.TreeRow
import app.notekea.tree.presentation.model.RenameDraft
import app.notekea.tree.presentation.model.TreeNotice
import app.notekea.tree.presentation.model.VaultTreeIntent
import app.notekea.tree.presentation.model.VaultTreeState

// Pure state transitions of the vault sidebar, unit tested directly (`ARCHITECTURE.md` §4). Rows are not computed
// here: the ViewModel flattens the tree again after any change to the tree, the expanded folders or the sort.

/** The folder new entries go to: the selected folder, the folder of the selected note, or the top of the vault. */
internal fun targetFolder(state: VaultTreeState): RelativePath {
    val selected = state.selectedPath ?: return RelativePath.ROOT
    return if (selected in state.tree.folders) selected else selected.folder
}

internal fun reduceTreeLoaded(state: VaultTreeState, tree: VaultTree): VaultTreeState {
    // An entry being named is kept even when missing: a tree read just before it was created may arrive first, and
    // its row would leave with the field, which takes the name as typed so far when it loses the keyboard.
    val current = state.renaming?.let { tree.withEntryOf(state.tree, it.path) } ?: tree

    // A selected note is kept too: it may be open in the editor, which shows that it is gone and offers Restore or
    // Close, so its unsaved text is never dropped behind the user's back.
    val selected = state.selectedPath?.takeIf {
        it.isMarkdown ||
            it in current.folders ||
            it in current.notes ||
            it in current.attachments
    }

    // Entries chosen that are gone (deleted or moved by another app) are no longer acted on.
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

/** The tree with what [shown] has at [path], when it has nothing there. */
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

    // A selection hidden inside the folder being collapsed moves up to the folder, so it stays visible.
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

    return state.copy(
        selectedPath = state.rows[next].path,
        marked = emptySet()
    )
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

/** Shows [path] selected, with every folder above it expanded so it is visible. */
internal fun reduceReveal(state: VaultTreeState, path: RelativePath): VaultTreeState =
    withExpanded(state) { it + path.ancestors }.copy(selectedPath = path, marked = emptySet())

/** The name is typed in the sidebar, so it opens there with [path] in sight, wherever the rename was asked. */
internal fun reduceRenameStart(
    state: VaultTreeState,
    path: RelativePath
): VaultTreeState = withSidebarShown(withExpanded(state) { it + path.ancestors }).copy(
    selectedPath = path,
    renaming = RenameDraft(path, path.nameWithoutExtension),
    actionError = null
)

/** What was open, selected or chosen inside [from] stays so at its new path; a name being typed there is dropped. */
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
    // The sidebar's banner says why.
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
            state.tree.withNote(
                placeholderNote(followed.path)
            )
        } else {
            state.tree
        }

        reduceReveal(
            state.copy(tree = tree),
            followed.path
        )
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

/** What is inside [path] left the vault: its rows and open folders go, and a selection there moves to a row beside. */
internal fun reduceGone(state: VaultTreeState, path: RelativePath): VaultTreeState {
    val isSelected = state.selectedPath?.isWithin(path) == true

    return withExpanded(state) { folders -> folders.filterNot { it.isWithin(path) }.toSet() }.copy(
        tree = state.tree.without(path),
        selectedPath = if (isSelected) neighborOf(state.rows, path) else state.selectedPath
    )
}

internal fun reduceLinksUpdated(
    state: VaultTreeState,
    result: LinkUpdateResult
): VaultTreeState = state.copy(
    notice = TreeNotice.LinksUpdated(
        result.updated.map { it.nameWithoutExtension }.sorted(),
        result.skipped.size
    )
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

/** The row a selection moves to when [path] goes away: the next one outside it, else the one before it. */
private fun neighborOf(rows: List<TreeRow>, path: RelativePath): RelativePath? {
    val index = rows.indexOfFirst { it.path == path }

    if (index < 0) return null

    val after = rows.drop(n = index + 1).firstOrNull {
        !it.path.isWithin(path)
    }

    return (after ?: rows.getOrNull(index - 1))?.path
}

/** A note just created, shown at once; the watcher replaces it with the real file within moments. */
private fun placeholderNote(path: RelativePath): NoteEntry = NoteEntry(
    NoteFile(path, null, null),
    NoteMetadata.NONE
)
