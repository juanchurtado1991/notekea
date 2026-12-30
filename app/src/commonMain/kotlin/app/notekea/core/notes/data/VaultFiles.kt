package app.notekea.core.notes.data

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath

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

/** A case-insensitive disk says a folder exists under any case, so names are found by listing. */
internal fun FileSystem.placeInVault(vaultPath: String, path: RelativePath): RelativePath = path
    .value
    .split(RelativePath.SEPARATOR)
    .filter { it.isNotEmpty() }
    .fold(RelativePath.ROOT) { place, name ->
        val listed = namesIn(vaultPath.toPath() / place.value)
        place.child(if (name in listed) name else listed.firstOrNull { nameKeyOf(it) == nameKeyOf(name) } ?: name)
    }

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
