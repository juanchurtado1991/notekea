package app.notekea.core.notes.data

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.nameKeyOf
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath

/**
 * [path] on disk with each part matched to the vault's names by [nameKeyOf], so Notekea's lowercase folders find
 * existing ones. A part the vault lacks is kept as given.
 */
internal fun FileSystem.inVault(vaultPath: String, path: RelativePath): Path {
    val root = vaultPath.toPath()
    if (path.isRoot) return root

    return path
        .value
        .split('/')
        .filter { it.isNotEmpty() }
        .fold(root) { folder, name ->
            val exact = folder / name
            if (exists(exact)) exact else sameNameIn(folder, name) ?: exact
        }
}

/**
 * [path] with the names the vault lists: a disk that tells no case apart says a folder exists under any, so each is
 * looked for by listing.
 */
internal fun FileSystem.placeInVault(vaultPath: String, path: RelativePath): RelativePath = path
    .value
    .split(RelativePath.SEPARATOR)
    .filter { it.isNotEmpty() }
    .fold(RelativePath.ROOT) { place, name ->
        val listed = namesIn(vaultPath.toPath() / place.value)
        place.child(if (name in listed) name else listed.firstOrNull { nameKeyOf(it) == nameKeyOf(name) } ?: name)
    }

/** [path] as [inVault] finds it, but its own name kept as given: a case-only rename names it anew. */
internal fun FileSystem.renamedInVault(vaultPath: String, path: RelativePath): Path {
    val parent = path.folder
    return inVault(vaultPath = vaultPath, path = parent) / path.name
}

private fun FileSystem.sameNameIn(folder: Path, name: String): Path? = namesIn(folder)
    .firstOrNull { nameKeyOf(it) == nameKeyOf(name) }
    ?.let { folder / it }

private fun FileSystem.namesIn(folder: Path): List<String> = try {
    listOrNull(folder).orEmpty().map { it.name }
} catch (_: IOException) {
    emptyList()
}
