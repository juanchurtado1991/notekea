package app.notekea.sync.data

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Copies of the [vault]'s files in its trash, which the sync leaves out, while or after the vault goes back. */
internal class VaultAside(private val vault: File) {
    /** [name] in the vault's trash, numbered when an earlier one is there: never one written over. */
    fun freeFolder(name: String): File = generateSequence(seed = 1) {
        it + 1
    }.map { number ->
        val suffix = if (number == 1) "" else " $number"
        File(vault, "$TRASH/$name$suffix")
    }.first {
        !it.exists()
    }

    /**
     * The files at [paths] copied, as they are now, to [folder]. A path already there with other content is kept too,
     * beside it: the hand-merged note and the version committed here are both the person's.
     */
    fun keep(paths: Collection<String>, folder: File) {
        paths
            .filter { File(vault, it).isFile }
            .forEach { keep(it, folder) }
    }

    private fun keep(path: String, folder: File) {
        val file = File(vault, path)
        val wanted = File(folder, path)
        val isKept = wanted.isFile && Files.mismatch(wanted.toPath(), file.toPath()) < 0
        if (isKept) return

        copy(
            file,
            FreeFile.beside(wanted)
        )
    }

    fun copy(from: File, to: File) {
        to.parentFile.mkdirs()
        Files.copy(from.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }

    private companion object {
        // The vault's trash as the tree keeps it (`.git/info/exclude`).
        const val TRASH = ".trash"
    }
}
