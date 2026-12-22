package app.notekea.core.notes.domain

import java.io.File

/** Every note under [folder] of `smoke-data` (all of it when null), but those of a smoke test's scratch copies. */
fun smokeNotes(folder: String? = null): List<File> = File(listOfNotNull("../smoke-data", folder).joinToString("/"))
    .walkTopDown()
    .filter { it.isFile && it.name.endsWith(RelativePath.MARKDOWN_EXTENSION) }
    .filterNot { file ->
        file
            .path
            .split(File.separator)
            .any { it.startsWith("scratch") }
    }.toList()
