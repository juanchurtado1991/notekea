package app.notekea.feature.sync.domain

import app.notekea.core.common.files.RelativePath

object ConflictCopies {
    private const val CONFLICT = " (conflict)"
    private const val MINE = " (mine)"

    fun copyOf(path: RelativePath): RelativePath = suffixed(path, CONFLICT)

    fun mineOf(path: RelativePath): RelativePath = suffixed(path, MINE)

    fun noteOf(copy: RelativePath): RelativePath? {
        val (stem, extension) = partsOf(copy.name)
        if (!stem.endsWith(CONFLICT)) return null
        return copy.folder.child(stem.removeSuffix(CONFLICT) + extension)
    }

    private fun suffixed(path: RelativePath, suffix: String): RelativePath {
        val (stem, extension) = partsOf(path.name)
        return path.folder.child(stem + suffix + extension)
    }

    private fun partsOf(name: String): Pair<String, String> {
        val dot = name.lastIndexOf('.').takeIf { it > 0 } ?: name.length
        return name.substring(0, dot) to name.substring(dot)
    }
}
