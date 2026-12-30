package app.notekea.core.notes.domain

import app.notekea.core.common.files.RelativePath
import java.io.File

fun smokeNotes(folder: String? = null): List<File> = File(listOfNotNull("../smoke-data", folder).joinToString("/"))
    .walkTopDown()
    .filter { it.isFile && it.name.endsWith(RelativePath.MARKDOWN_EXTENSION) }
    .filterNot { file ->
        file
            .path
            .split(File.separator)
            .any { it.startsWith("scratch") }
    }.toList()
