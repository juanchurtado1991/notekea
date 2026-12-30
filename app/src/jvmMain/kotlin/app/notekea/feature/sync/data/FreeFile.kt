package app.notekea.feature.sync.data

import java.io.File
import java.nio.file.Files

internal object FreeFile {
    fun beside(file: File): File = names(file).first { !it.exists() }

    fun names(file: File): Sequence<File> {
        val stem = file.nameWithoutExtension

        val extension = file
            .extension
            .takeIf { it.isNotEmpty() }
            ?.let { ".$it" }
            .orEmpty()

        val numbered = generateSequence(seed = 2) { it + 1 }.map { File(file.parentFile, "$stem $it$extension") }
        return sequenceOf(file) + numbered
    }

    /** A move that fails throws, so nothing writes over the file left in place. */
    fun moveBeside(file: File, wanted: File): File {
        val free = beside(wanted)
        Files.move(file.toPath(), free.toPath())
        return free
    }
}
