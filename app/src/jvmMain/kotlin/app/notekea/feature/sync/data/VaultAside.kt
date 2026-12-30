package app.notekea.feature.sync.data

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

internal class VaultAside(private val vault: File) {
    fun freeFolder(name: String): File = generateSequence(seed = 1) {
        it + 1
    }.map { number ->
        val suffix = if (number == 1) "" else " $number"
        File(vault, "$TRASH/$name$suffix")
    }.first {
        !it.exists()
    }

    fun freeRepairFolder(): File = freeFolder(REPAIR)

    fun freeFile(name: String): File = FreeFile.beside(File(vault, "$TRASH/$name")).also { it.parentFile.mkdirs() }

    /** A path already there with other content is kept beside it, never overwritten. */
    fun keep(paths: Collection<String>, folder: File) {
        paths
            .filter { File(vault, it).isFile }
            .forEach { keep(it, folder) }
    }

    private fun keep(path: String, folder: File) {
        keepBeside(File(vault, path), File(folder, path))
    }

    fun keepBeside(file: File, wanted: File) {
        val place = placeOf(file, wanted)
        if (!place.exists()) copy(file, place)
    }

    /** The file itself, with whatever a program that has it open still writes in it. */
    fun moveBeside(file: File, wanted: File) {
        val place = placeOf(file, wanted)

        if (place.exists()) {
            FreeFile.isDeleted(file)
            return
        }

        place.parentFile.mkdirs()
        Files.move(file.toPath(), place.toPath())
    }

    private fun placeOf(file: File, wanted: File): File =
        FreeFile.names(wanted).first { !it.exists() || isSame(it, file) }

    fun copy(from: File, to: File) {
        to.parentFile.mkdirs()
        Files.copy(from.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }

    companion object {
        private const val TRASH = ".trash"
        private const val REPAIR = "Sync repair"

        fun isSame(one: File, other: File): Boolean =
            one.isFile && other.isFile && Files.mismatch(one.toPath(), other.toPath()) < 0
    }
}
