package app.notekea.tree.presentation.viewmodel

import app.notekea.core.notes.domain.RelativePath
import app.notekea.tree.presentation.model.VaultTreeState
import kotlin.math.max
import kotlin.math.min

/*
 * Several entries chosen in the tree, as any file explorer does (the developer's request of 2026-12-14): Mod+click
 * chooses one more or leaves one out, Shift+click chooses every row from the selected one; a plain click chooses one.
 */

/** [path] chosen beside the others, or left out when it was chosen; the selected entry is the one chosen last. */
internal fun reduceToggle(state: VaultTreeState, path: RelativePath): VaultTreeState {
    val chosen = state.chosen
    if (path !in chosen) return state.copy(selectedPath = path, marked = chosen)
    val left = chosen - path
    val selected = if (path == state.selectedPath) left.lastOrNull() else state.selectedPath

    return state.copy(
        selectedPath = selected,
        marked = left - setOfNotNull(selected)
    )
}

/** Every row from the selected one to [path] chosen; the selected one stays where the next Shift+click starts. */
internal fun reduceExtend(state: VaultTreeState, path: RelativePath): VaultTreeState {
    val paths = state.rows.map { it.path }
    val from = paths.indexOf(state.selectedPath)
    val to = paths.indexOf(path)
    if (from < 0 || to < 0) return state.copy(selectedPath = path, marked = emptySet())

    val range = paths.subList(
        fromIndex = min(from, to),
        toIndex = max(from, to) + 1
    )

    return state.copy(marked = range.toSet() - paths[from])
}
