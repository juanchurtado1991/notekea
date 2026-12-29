package app.notekea.sync.data

import app.notekea.core.notes.domain.RelativePath
import app.notekea.sync.domain.ConflictCopies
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
        keepBeside(
            File(vault, path),
            File(folder, path)
        )
    }

    /** [file] moved to the vault's trash, beside an earlier one of its name. */
    fun discard(file: File) {
        val place = File(File(vault, TRASH), file.relativeTo(vault).path)
        place.parentFile.mkdirs()
        FreeFile.moveBeside(file, place)
    }

    /** [file] copied to [wanted], or beside it when another is there; nothing when one of them holds the same. */
    fun keepBeside(file: File, wanted: File) {
        val place = FreeFile.names(wanted).first { !it.exists() || isSame(it, file) }
        if (!place.exists()) copy(file, place)
    }

    fun isSame(one: File, other: File): Boolean =
        one.isFile && other.isFile && Files.mismatch(one.toPath(), other.toPath()) < 0

    fun copy(from: File, to: File) {
        to.parentFile.mkdirs()
        Files.copy(from.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }

    /** The name of the conflict copy of [file], free: an earlier copy, or a note of that name, is set aside. */
    fun freeCopyOf(file: File): File {
        val note = RelativePath(file.relativeTo(vault).invariantSeparatorsPath)
        val copy = File(vault, ConflictCopies.copyOf(note).value)
        if (copy.exists()) FreeFile.moveBeside(copy, File(vault, ConflictCopies.mineOf(note).value))
        return copy
    }

    companion object {
        // The vault's trash as the tree keeps it (`.git/info/exclude`).
        const val TRASH = ".trash"
    }
}
