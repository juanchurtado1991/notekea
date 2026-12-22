package app.notekea.sync.domain

import app.notekea.core.notes.domain.RelativePath

/**
 * The names of a conflict's copies: our version of `Ideas/Plan.md` waits as `Ideas/Plan (conflict).md`, and "Keep
 * both" keeps it as `Ideas/Plan (mine).md`.
 */
object ConflictCopies {
    private const val CONFLICT = " (conflict)"
    private const val MINE = " (mine)"

    fun copyOf(path: RelativePath): RelativePath = suffixed(path, CONFLICT)

    fun mineOf(path: RelativePath): RelativePath = suffixed(path, MINE)

    /** The note [copy] is the conflict copy of, or null when it is not one. */
    fun noteOf(copy: RelativePath): RelativePath? {
        val (stem, extension) = partsOf(copy.name)
        if (!stem.endsWith(CONFLICT)) return null
        return copy.folder.child(stem.removeSuffix(CONFLICT) + extension)
    }

    private fun suffixed(path: RelativePath, suffix: String): RelativePath {
        val (stem, extension) = partsOf(path.name)
        return path.folder.child(stem + suffix + extension)
    }

    // A name and its extension with the dot; a name that only starts with a dot has none.
    private fun partsOf(name: String): Pair<String, String> {
        val dot = name.lastIndexOf('.').takeIf { it > 0 } ?: name.length
        return name.substring(0, dot) to name.substring(dot)
    }
}
