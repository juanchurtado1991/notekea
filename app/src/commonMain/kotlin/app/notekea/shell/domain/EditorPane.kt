package app.notekea.shell.domain

import app.notekea.core.notes.domain.RelativePath

/** One editor pane: its open [tabs] in order, and the index of the [active] one, or -1 when it has none. */
data class EditorPane(
    val tabs: List<RelativePath> = emptyList(),
    val active: Int = NONE
) {
    val activePath: RelativePath?
        get() = tabs.getOrNull(active)

    companion object {
        const val NONE = -1
    }
}
