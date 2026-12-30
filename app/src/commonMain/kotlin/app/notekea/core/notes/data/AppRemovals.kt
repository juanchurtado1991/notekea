package app.notekea.core.notes.data

import app.notekea.core.common.files.RelativePath
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import okio.buffer
import okio.use

/**
 * What the app itself moved or put in the trash since the vault's last commit, so a sync asks only about what went
 * without it. Kept with the vault's repository, and nowhere for a vault without one.
 */
class AppRemovals(private val fileSystem: FileSystem) {
    fun add(vaultPath: String, path: RelativePath) {
        try {
            if (!fileSystem.exists(vaultPath.toPath() / REPOSITORY)) return
            fileSystem.appendingSink(fileOf(vaultPath)).buffer().use { it.writeUtf8(path.value + NEW_LINE) }
        } catch (_: IOException) {
            // Without the record a sync asks once more than it needs.
        }
    }

    fun of(vaultPath: String): Set<RelativePath> {
        val file = fileOf(vaultPath)
        if (!fileSystem.exists(file)) return emptySet()

        return fileSystem
            .read(file) { readUtf8() }
            .split(NEW_LINE)
            .filter { it.isNotEmpty() }
            .mapTo(mutableSetOf(), ::RelativePath)
    }

    fun forget(vaultPath: String) = fileSystem.delete(fileOf(vaultPath))

    private fun fileOf(vaultPath: String): Path = vaultPath.toPath() / REPOSITORY / NAME

    private companion object {
        const val REPOSITORY = ".git"
        const val NAME = "notekea-removed"
        const val NEW_LINE = "\n"
    }
}
