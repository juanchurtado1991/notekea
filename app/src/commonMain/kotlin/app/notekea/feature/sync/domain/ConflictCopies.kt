package app.notekea.feature.sync.domain

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.fittingName

object ConflictCopies {
    private const val CONFLICT = " (conflict)"
    private const val MINE = " (mine)"

    fun copyOf(path: RelativePath): RelativePath = suffixed(path, CONFLICT)

    fun mineOf(path: RelativePath): RelativePath = suffixed(path, MINE)

    private fun suffixed(path: RelativePath, suffix: String): RelativePath {
        val (stem, extension) = partsOf(path.name)
        return path.folder.child(fittingName(stem, suffix, extension))
    }

    private fun partsOf(name: String): Pair<String, String> {
        val dot = name.lastIndexOf('.').takeIf { it > 0 } ?: name.length
        return name.substring(0, dot) to name.substring(dot)
    }
}
