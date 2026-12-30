package app.notekea.feature.tree.domain.bookmarks

import app.notekea.core.common.files.RelativePath

data class Bookmarks(val paths: List<RelativePath> = emptyList()) {
    operator fun contains(path: RelativePath): Boolean = path in paths

    fun toggled(path: RelativePath): Bookmarks = if (path in paths) {
        without(path)
    } else {
        Bookmarks(paths + path)
    }

    fun without(path: RelativePath): Bookmarks = Bookmarks(paths - path)

    fun moved(from: Int, to: Int): Bookmarks {
        val isInvalidMove =
            from !in paths.indices ||
                to !in paths.indices ||
                from == to

        if (isInvalidMove) return this

        val reordered = paths.toMutableList().apply {
            add(to, removeAt(from))
        }

        return Bookmarks(reordered)
    }

    fun renamed(from: RelativePath, to: RelativePath): Bookmarks = Bookmarks(
        paths.map { it.rebased(from, to) }.distinct()
    )

    fun deleted(path: RelativePath): Bookmarks = Bookmarks(
        paths.filterNot {
            it.isWithin(path) && !path.isRoot
        }
    )
}
