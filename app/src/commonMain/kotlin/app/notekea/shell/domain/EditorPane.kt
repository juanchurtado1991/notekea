package app.notekea.shell.domain

import app.notekea.core.common.files.RelativePath

data class EditorPane(val tabs: List<RelativePath> = emptyList(), val active: Int = NONE) {
    val activePath: RelativePath?
        get() = tabs.getOrNull(active)

    companion object {
        const val NONE = -1
    }
}
