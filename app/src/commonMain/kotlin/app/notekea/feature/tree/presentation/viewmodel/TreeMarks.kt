package app.notekea.feature.tree.presentation.viewmodel

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.tree.presentation.model.VaultTreeState
import kotlin.math.max
import kotlin.math.min

internal fun reduceToggle(state: VaultTreeState, path: RelativePath): VaultTreeState {
    val chosen = state.chosen
    if (path !in chosen) return state.copy(selectedPath = path, marked = chosen)
    val left = chosen - path
    val selected = if (path == state.selectedPath) left.lastOrNull() else state.selectedPath

    return state.copy(selectedPath = selected, marked = left - setOfNotNull(selected))
}

internal fun reduceExtend(state: VaultTreeState, path: RelativePath): VaultTreeState {
    val paths = state.rows.map { it.path }
    val from = paths.indexOf(state.selectedPath)
    val to = paths.indexOf(path)
    if (from < 0 || to < 0) return state.copy(selectedPath = path, marked = emptySet())

    val range = paths.subList(min(from, to), max(from, to) + 1)

    return state.copy(marked = range.toSet() - paths[from])
}
