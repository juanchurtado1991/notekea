package app.notekea.core.data

import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/**
 * A folder the build bundles into the app's resources at [root], with an `index.txt` of its files, since a jar cannot
 * list a folder.
 */
class BundledFolder(
    private val root: String
) {
    /** Copies every file as it is, over one already there. */
    @Throws(IOException::class)
    fun copyTo(target: Path) {
        index().forEach { relative ->
            val file = target.resolve(relative)
            Files.createDirectories(file.parent)

            resource(relative).use {
                Files.copy(it, file, StandardCopyOption.REPLACE_EXISTING)
            }
        }
    }

    private fun index(): List<String> = resource(INDEX)
        .bufferedReader()
        .use { it.readLines() }
        .filter(String::isNotBlank)

    private fun resource(path: String): InputStream = BundledFolder::class.java.getResourceAsStream(root + path)
        ?: throw IOException("$root lacks $path")

    private companion object {
        const val INDEX = "index.txt"
    }
}
