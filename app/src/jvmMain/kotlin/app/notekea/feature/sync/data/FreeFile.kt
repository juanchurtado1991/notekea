package app.notekea.feature.sync.data

import app.notekea.core.common.files.fittingName
import java.io.File
import java.io.IOException
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.Path

internal object FreeFile {
    fun beside(file: File): File = names(file).first { !it.exists() }

    fun names(file: File): Sequence<File> {
        val stem = file.nameWithoutExtension

        val extension = file
            .extension
            .takeIf { it.isNotEmpty() }
            ?.let { ".$it" }
            .orEmpty()

        val numbered = generateSequence(seed = 2) { it + 1 }
            .map { File(file.parentFile, fittingName(stem, " $it", extension)) }

        return sequenceOf(file) + numbered
    }

    /** A move that fails throws, so nothing writes over the file left in place. */
    fun moveBeside(file: File, wanted: File): File {
        while (true) {
            val free = beside(wanted)

            try {
                enter(file, free)
                return free
            } catch (_: FileAlreadyExistsException) {
                // Another program took the name since it was seen free.
            }
        }
    }

    /**
     * Throws [FileAlreadyExistsException] when something is at [place]. A plain move looks first and writes over what
     * another program saves there in between; a second name for the file is refused by the disk itself. [file] is one
     * no other program saves, as it has both names for an instant and what is saved under the first is deleted with it.
     */
    fun enter(file: File, place: File) {
        val from = file.toPath()
        val to = place.toPath()
        val isNamed =
            Files.isRegularFile(from) && !Files.isSymbolicLink(from) && isLinked(from, to)

        if (!isNamed) {
            Files.move(from, to)
            return
        }

        try {
            Files.delete(from)
        } catch (exception: IOException) {
            Files.delete(to)
            throw exception
        }
    }

    // A disk without them, or one that refuses them, is left to the plain move.
    private fun isLinked(from: Path, to: Path): Boolean = try {
        Files.createLink(to, from)
        true
    } catch (exception: FileAlreadyExistsException) {
        throw exception
    } catch (_: IOException) {
        false
    } catch (_: UnsupportedOperationException) {
        false
    }
}
