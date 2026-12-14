package app.notekea.core.notes.data

import app.notekea.core.notes.domain.RelativePath
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath

/**
 * [path] of the vault at [vaultPath] on disk, each of its folders and its file as the vault names them, whatever their
 * case: "journal/2026-12-14.md" is in a vault's "Journal", as on macOS and Windows, so Notekea's lowercase folders
 * (the developer's choice of 2026-12-14) find the ones vaults already have. A part the vault lacks is kept as given.
 */
internal fun FileSystem.inVault(vaultPath: String, path: RelativePath): Path {
    val root = vaultPath.toPath()
    if (path.isRoot) return root

    return path
        .value
        .split('/')
        .filter { it.isNotEmpty() }
        .fold(initial = root) { folder, name ->
            val exact = folder / name
            if (exists(exact)) exact else sameNameIn(folder = folder, name = name) ?: exact
        }
}

/** [path] as [inVault] finds it, but its own name kept as given: a case-only rename names it anew. */
internal fun FileSystem.renamedInVault(vaultPath: String, path: RelativePath): Path {
    val parent = path.parent ?: RelativePath.ROOT
    return inVault(vaultPath = vaultPath, path = parent) / path.name
}

private fun FileSystem.sameNameIn(folder: Path, name: String): Path? = try {
    listOrNull(dir = folder)?.firstOrNull { it.name.equals(other = name, ignoreCase = true) }
} catch (_: IOException) {
    null
}
